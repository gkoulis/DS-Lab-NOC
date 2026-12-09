package gr.hua.dit.noc.core.impl;

import gr.hua.dit.noc.config.RouteeProperties;
import gr.hua.dit.noc.core.SmsService;
import gr.hua.dit.noc.core.model.SendSmsRequest;
import gr.hua.dit.noc.core.model.SendSmsResult;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

/**
 * AMD Routee implementation of {@link SmsService}.
 *
 * @author Dimitris Gkoulis
 */
@Service
public class RouteeSmsService implements SmsService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RouteeSmsService.class);

    private final RouteeTokenProvider tokens;
    private static final String SMS_URL = "https://connect.routee.net/sms";

    private final RestTemplate restTemplate;
    private final RouteeProperties routeeProperties;

    public RouteeSmsService(final RestTemplate restTemplate, final RouteeProperties routeeProperties, final RouteeTokenProvider tokens) {
        this.tokens = tokens;
        if (restTemplate == null) {
            throw new NullPointerException();
        }
        if (routeeProperties == null) {
            throw new NullPointerException();
        }

        this.restTemplate = restTemplate;
        this.routeeProperties = routeeProperties;
    }

    @Override
    public boolean isConfigured() {
        return this.routeeProperties.isConfigured();
    }

    @Override
    public SendSmsResult send(SendSmsRequest request) {
        var headers = new HttpHeaders();
        try {
            headers.setBearerAuth(this.tokens.current());
            headers.setContentType(MediaType.APPLICATION_JSON);
            var body = Map.of("body", request.content(), "to", request.e164(), "from", this.routeeProperties.getSender());
            var response = this.restTemplate.postForEntity(SMS_URL, new HttpEntity<>(body, headers), Void.class);
            LOGGER.info("Routee submission status {}", response.getStatusCode());
            return new SendSmsResult(response.getStatusCode().is2xxSuccessful());
        } catch (RestClientException failure) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "SMS provider unavailable", failure);
        }
    }
}
