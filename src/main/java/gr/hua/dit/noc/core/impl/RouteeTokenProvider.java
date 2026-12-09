package gr.hua.dit.noc.core.impl;

import com.fasterxml.jackson.annotation.JsonProperty;
import gr.hua.dit.noc.config.RouteeProperties;
import java.time.Instant;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class RouteeTokenProvider {

    private final RestTemplate client;
    private final RouteeProperties properties;
    private String token;
    private Instant renewAt = Instant.MIN;

    public RouteeTokenProvider(RestTemplate client, RouteeProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    public synchronized String current() {
        Instant now = Instant.now();
        if (now.isBefore(this.renewAt)) {
            return this.token;
        }
        var headers = new HttpHeaders();
        headers.setBasicAuth(this.properties.getAppId(), this.properties.getAppSecret());
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        var request = new HttpEntity<>("grant_type=client_credentials", headers);
        var result = this.client.postForObject("https://auth.routee.net/oauth/token", request, Token.class);
        if (result == null || result.value() == null || result.value().isBlank()) {
            throw new IllegalStateException("Routee authentication failed");
        }
        this.token = result.value();
        this.renewAt = now.plusSeconds(Math.max(0, result.seconds() - 15));
        return this.token;
    }

    record Token(@JsonProperty("access_token") String value, @JsonProperty("expires_in") long seconds) {}
}
