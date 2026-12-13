package com.cxcordex.pennypilot.service;

import com.cxcordex.pennypilot.exception.EmailDeliveryException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class BrevoEmailProvider implements EmailDeliveryProvider {

    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";

    private final RestClient restClient;
    private final String apiKey;
    private final String senderEmail;
    private final String senderName;

    public BrevoEmailProvider(
            RestClient.Builder restClientBuilder,
            @Value("${app.email.brevo.api-key:}") String apiKey,
            @Value("${app.email.brevo.sender-email:}") String senderEmail,
            @Value("${app.email.brevo.sender-name:PennyPilot}") String senderName
    ) {
        this.restClient = restClientBuilder.build();
        this.apiKey = apiKey;
        this.senderEmail = senderEmail;
        this.senderName = senderName;
    }

    @Override
    public boolean isConfigured() {
        return StringUtils.hasText(apiKey) && StringUtils.hasText(senderEmail);
    }

    @Override
    public String providerName() {
        return "brevo";
    }

    @Override
    public void sendEmail(
            String toEmail,
            String toName,
            String subject,
            String htmlBody,
            byte[] attachmentBytes,
            String attachmentFilename
    ) {
        if (!isConfigured()) {
            throw new EmailDeliveryException(
                    "Brevo email delivery is not configured. Set BREVO_API_KEY and BREVO_SENDER_EMAIL.");
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sender", Map.of("name", senderName, "email", senderEmail));
        payload.put("to", List.of(Map.of("email", toEmail, "name", StringUtils.hasText(toName) ? toName : toEmail)));
        payload.put("subject", subject);
        payload.put("htmlContent", htmlBody);

        if (attachmentBytes != null && attachmentBytes.length > 0 && StringUtils.hasText(attachmentFilename)) {
            payload.put("attachment", List.of(Map.of(
                    "name", attachmentFilename,
                    "content", Base64.getEncoder().encodeToString(attachmentBytes)
            )));
        }

        try {
            restClient.post()
                    .uri(BREVO_API_URL)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("api-key", apiKey)
                    .header("accept", MediaType.APPLICATION_JSON_VALUE)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            log.error("Brevo HTTPS API delivery failed: {}", ex.getMessage());
            throw new EmailDeliveryException("Email service temporarily unavailable. Please try again later.");
        }
    }
}
