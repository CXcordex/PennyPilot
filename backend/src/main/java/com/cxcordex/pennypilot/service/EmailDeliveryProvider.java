package com.cxcordex.pennypilot.service;

public interface EmailDeliveryProvider {

    boolean isConfigured();

    String providerName();

    void sendEmail(String toEmail, String toName, String subject, String htmlBody, byte[] attachmentBytes, String attachmentFilename);
}
