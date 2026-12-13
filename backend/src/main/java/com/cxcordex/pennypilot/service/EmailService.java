package com.cxcordex.pennypilot.service;

import com.cxcordex.pennypilot.exception.EmailDeliveryException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class EmailService {

    private final Map<String, EmailDeliveryProvider> providers;
    private final String configuredProvider;
    private final String frontendUrl;

    public EmailService(
            List<EmailDeliveryProvider> providerList,
            @Value("${app.email.provider:none}") String configuredProvider,
            @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl
    ) {
        this.providers = providerList.stream()
                .collect(Collectors.toMap(p -> p.providerName().toLowerCase(), Function.identity()));
        this.configuredProvider = configuredProvider != null ? configuredProvider.trim().toLowerCase() : "none";
        this.frontendUrl = frontendUrl;
    }

    public boolean isEmailDeliveryEnabled() {
        if ("none".equals(configuredProvider) || configuredProvider.isEmpty()) {
            return false;
        }
        EmailDeliveryProvider provider = providers.get(configuredProvider);
        return provider != null && provider.isConfigured();
    }

    public void sendReportEmail(
            String recipientEmail,
            String recipientName,
            String reportTitle,
            String summaryHtml,
            byte[] xlsxBytes,
            String filename
    ) {
        EmailDeliveryProvider provider = resolveActiveProvider();
        String subject = "PennyPilot Report: " + reportTitle;
        String html = buildReportEmailTemplate(recipientName, reportTitle, summaryHtml);
        provider.sendEmail(recipientEmail, recipientName, subject, html, xlsxBytes, filename);
    }

    public boolean trySendVerificationEmail(String recipientEmail, String recipientName, String token) {
        if (!isEmailDeliveryEnabled()) {
            log.info("Email provider '{}' is not active/configured; skipping outbound verification email for {}",
                    configuredProvider, recipientEmail);
            return false;
        }

        EmailDeliveryProvider provider = resolveActiveProvider();
        String verifyUrl = frontendUrl.replaceAll("/+$", "") + "/verify-email?token=" + token;
        String subject = "Verify your PennyPilot email address";
        String html = buildVerificationTemplate(recipientName, verifyUrl, token);
        provider.sendEmail(recipientEmail, recipientName, subject, html, null, null);
        return true;
    }

    private EmailDeliveryProvider resolveActiveProvider() {
        if ("none".equals(configuredProvider) || configuredProvider.isEmpty()) {
            throw new EmailDeliveryException(
                    "Email delivery is disabled in this environment (EMAIL_PROVIDER=none). Configure SMTP or Brevo to send emails.");
        }
        EmailDeliveryProvider provider = providers.get(configuredProvider);
        if (provider == null) {
            throw new EmailDeliveryException("Unsupported EMAIL_PROVIDER: " + configuredProvider);
        }
        if (!provider.isConfigured()) {
            throw new EmailDeliveryException(
                    "Email provider '" + configuredProvider + "' is missing required credentials.");
        }
        return provider;
    }

    private String buildReportEmailTemplate(String name, String reportTitle, String summaryHtml) {
        String safeName = escapeHtml(name);
        String safeTitle = escapeHtml(reportTitle);
        return """
                <!DOCTYPE html>
                <html>
                <body style="font-family: 'Segoe UI', Arial, sans-serif; background:#f8fafc; color:#0f172a; margin:0; padding:24px;">
                  <div style="max-width:600px; margin:0 auto; background:#ffffff; border-radius:12px; border:1px solid #e2e8f0; overflow:hidden;">
                    <div style="background:#0f172a; padding:20px 24px; color:#ffffff;">
                      <h1 style="margin:0; font-size:20px; color:#10b981;">PennyPilot</h1>
                      <p style="margin:4px 0 0; font-size:12px; color:#cbd5e1;">Navigate your finances with confidence.</p>
                    </div>
                    <div style="padding:24px;">
                      <p style="margin-top:0;">Hello <strong>%s</strong>,</p>
                      <p>Your requested <strong>%s</strong> is attached as an Excel (<code>.xlsx</code>) workbook.</p>
                      <div style="background:#f1f5f9; border-left:4px solid #10b981; padding:12px 16px; border-radius:6px; margin:16px 0;">
                        %s
                      </div>
                      <p style="font-size:13px; color:#475569; margin-bottom:0;">
                        This report was sent exclusively to your verified PennyPilot account email.
                      </p>
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(safeName, safeTitle, summaryHtml);
    }

    private String buildVerificationTemplate(String name, String verifyUrl, String token) {
        String safeName = escapeHtml(name);
        return """
                <!DOCTYPE html>
                <html>
                <body style="font-family: 'Segoe UI', Arial, sans-serif; background:#f8fafc; color:#0f172a; margin:0; padding:24px;">
                  <div style="max-width:600px; margin:0 auto; background:#ffffff; border-radius:12px; border:1px solid #e2e8f0; overflow:hidden;">
                    <div style="background:#0f172a; padding:20px 24px; color:#ffffff;">
                      <h1 style="margin:0; font-size:20px; color:#10b981;">PennyPilot</h1>
                      <p style="margin:4px 0 0; font-size:12px; color:#cbd5e1;">Verify your email address</p>
                    </div>
                    <div style="padding:24px;">
                      <p style="margin-top:0;">Welcome to PennyPilot, <strong>%s</strong>!</p>
                      <p>Please verify your email address to enable email report delivery:</p>
                      <p style="margin:20px 0;">
                        <a href="%s" style="background:#10b981; color:#ffffff; text-decoration:none; padding:12px 20px; border-radius:8px; font-weight:600; display:inline-block;">
                          Verify Email Address
                        </a>
                      </p>
                      <p style="font-size:12px; color:#64748b;">Or use verification token: <code>%s</code></p>
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(safeName, escapeHtml(verifyUrl), escapeHtml(token));
    }

    private String escapeHtml(String input) {
        if (input == null) {
            return "";
        }
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
