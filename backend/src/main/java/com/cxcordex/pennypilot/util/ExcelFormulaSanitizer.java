package com.cxcordex.pennypilot.util;

public final class ExcelFormulaSanitizer {

    private ExcelFormulaSanitizer() {
    }

    /**
     * Neutralizes spreadsheet formula injection (CWE-1236) by prefixing untrusted text
     * starting with formula trigger characters with a leading apostrophe.
     */
    public static String sanitizeText(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        char first = trimmed.charAt(0);
        if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
            return "'" + trimmed;
        }
        return trimmed;
    }
}
