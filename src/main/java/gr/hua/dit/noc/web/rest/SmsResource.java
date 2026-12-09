package gr.hua.dit.noc.web.rest;

import gr.hua.dit.noc.core.impl.SmsSubmissionService;
import gr.hua.dit.noc.core.model.SendSmsRequest;
import gr.hua.dit.noc.core.model.SendSmsResult;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@SecurityRequirement(name = "bearer")
public class SmsResource {

    private final SmsSubmissionService submissions;

    public SmsResource(SmsSubmissionService submissions) {
        this.submissions = submissions;
    }

    @PostMapping(value = "/api/v1/sms", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SendSmsResult sendSms(
        Principal caller,
        @RequestHeader(value = "Idempotency-Key", required = false) String key,
        @Valid @RequestBody SendSmsRequest request
    ) {
        return this.submissions.submit(caller.getName(), key, request);
    }
}
