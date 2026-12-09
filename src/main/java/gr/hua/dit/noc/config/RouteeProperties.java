package gr.hua.dit.noc.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

/**
 * Routee Properties. (see application.yaml)
 *
 * @author Dimitris Gkoulis
 */
@Validated
@Configuration
@ConfigurationProperties(prefix = "routee")
public class RouteeProperties {

    private String appId;
    private String appSecret;
    @NotBlank
    private String sender;

    @AssertTrue(message = "Supply both Routee credentials together")
    public boolean isCredentialPairValid() {
        return StringUtils.hasText(this.appId) == StringUtils.hasText(this.appSecret);
    }

    public boolean isConfigured() {
        return StringUtils.hasText(this.appId) && StringUtils.hasText(this.appSecret);
    }

    public String getAppId() {
        return this.appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public String getAppSecret() {
        return this.appSecret;
    }

    public void setAppSecret(String appSecret) {
        this.appSecret = appSecret;
    }

    public String getSender() {
        return this.sender;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }
}
