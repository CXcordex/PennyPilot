package com.cxcordex.pennypilot.service;

import com.cxcordex.pennypilot.exception.EmailDeliveryException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class SmtpEmailProvider implements EmailDeliveryProvider {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${app.email.from:noreply@pennypilot.local}")
    private String mailFrom;

    @Override
    public boolean isConfigured() {
        return StringUtils.hasText(mailUsername);
    }

    @Override
    public String providerName() {
        return "smtp";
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
                    "Local SMTP email delivery is not configured. Configure MAIL_USERNAME and MAIL_PASSWORD or switch EMAIL_PROVIDER.");
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    attachmentBytes != null && attachmentBytes.length > 0,
                    StandardCharsets.UTF_8.name()
            );
            helper.setFrom(StringUtils.hasText(mailFrom) ? mailFrom : mailUsername);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);

            if (attachmentBytes != null && attachmentBytes.length > 0 && StringUtils.hasText(attachmentFilename)) {
                helper.addAttachment(attachmentFilename, new ByteArrayResource(attachmentBytes));
            }

            mailSender.send(message);
        } catch (MessagingException | RuntimeException ex) {
            log.error("SMTP email delivery failed for recipient {}: {}", toEmail, ex.getMessage());
            throw new EmailDeliveryException("Failed to send email via SMTP. Check your mail server settings.");
        }
    }
}
