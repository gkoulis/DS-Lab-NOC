package gr.hua.dit.noc.core.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * DTO for requesting SMS send.
 *
 * @author Dimitris Gkoulis
 * @see gr.hua.dit.noc.core.SmsService
 * @see gr.hua.dit.noc.core.impl.RouteeSmsService
 */
public record SendSmsRequest(
    @NotBlank @Pattern(regexp = "[+][1-9][0-9]{6,14}") String e164,
    @NotBlank @Size(max = 1000) String content
) {}
