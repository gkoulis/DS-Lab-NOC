package gr.hua.dit.noc.core.impl;

import gr.hua.dit.noc.core.SmsService;
import gr.hua.dit.noc.core.model.SendSmsRequest;
import gr.hua.dit.noc.core.model.SendSmsResult;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SmsSubmissionService {

    private final JdbcClient database;
    private final SmsService provider;

    public SmsSubmissionService(JdbcClient database, SmsService provider) {
        this.database = database;
        this.provider = provider;
    }

    public SendSmsResult submit(String caller, String key, SendSmsRequest request) {
        if (!this.provider.isConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "SMS provider is not configured");
        }

        if (key == null) {
            return this.provider.send(request);
        }
        if (key.isBlank() || key.length() > 128) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Idempotency-Key");
        }

        String fingerprint = this.fingerprint(request);
        // Commit the reservation before contacting the provider. A timeout may mean it already accepted the SMS.
        try {
            this.database.sql("INSERT INTO sms_submission (client_id, request_key, payload_hash) VALUES (?, ?, ?)")
                .params(caller, key, fingerprint)
                .update();
        } catch (DuplicateKeyException duplicate) {
            return this.previousSubmission(caller, key, fingerprint);
        }

        SendSmsResult result = this.provider.send(request);
        if (result.sent()) {
            this.database.sql("UPDATE sms_submission SET accepted = TRUE WHERE client_id = ? AND request_key = ?")
                .params(caller, key)
                .update();
        }
        return result;
    }

    private SendSmsResult previousSubmission(String caller, String key, String fingerprint) {
        Submission existing = this.database.sql(
                "SELECT payload_hash, accepted FROM sms_submission WHERE client_id = ? AND request_key = ?")
            .params(caller, key)
            .query((row, index) -> new Submission(row.getString("payload_hash"), row.getBoolean("accepted")))
            .single();

        if (!existing.fingerprint().equals(fingerprint)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Key used for a different message");
        }
        if (!existing.accepted()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "SMS submission is unconfirmed");
        }
        return new SendSmsResult(true);
    }

    private String fingerprint(SendSmsRequest request) {
        // E.164 numbers contain no line breaks, so the first newline uniquely separates the fields.
        String payload = request.e164() + "\n" + request.content();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException("SHA-256 unavailable", unavailable);
        }
    }

    private record Submission(String fingerprint, boolean accepted) {
    }
}
