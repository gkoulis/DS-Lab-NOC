package gr.hua.dit.noc.web.rest;

import gr.hua.dit.noc.config.NocSecurity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ClientTokenResource {

    private static final long TTL_SECONDS = 300;
    private final JwtEncoder encoder;
    private final byte[] secret;

    public ClientTokenResource(JwtEncoder encoder, @Value("${noc.client-secret}") String secret) {
        if (secret.isBlank() || secret.length() < 32) {
            throw new IllegalArgumentException("NOC_CLIENT_SECRET requires at least 32 characters");
        }
        this.encoder = encoder;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public record Credentials(@NotBlank String clientId, @NotBlank @Size(max = 512) String clientSecret) {}
    public record AccessToken(String accessToken, String tokenType, long expiresIn) {}

    @PostMapping("/api/v1/auth/client-tokens")
    public ResponseEntity<AccessToken> issue(@Valid @RequestBody Credentials credentials) {
        if (!"officehours".equals(credentials.clientId()) ||
            !MessageDigest.isEqual(this.secret, credentials.clientSecret().getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder()
            .issuer(NocSecurity.ISSUER)
            .audience(List.of(NocSecurity.AUDIENCE))
            .subject(credentials.clientId())
            .issuedAt(now)
            .expiresAt(now.plusSeconds(TTL_SECONDS))
            .claim("scope", "directory.read sms.send")
            .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = this.encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(new AccessToken(token, "Bearer", TTL_SECONDS));
    }
}
