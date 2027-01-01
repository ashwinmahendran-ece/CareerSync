package com.placement.tracker.util;

import java.util.regex.Pattern;

/**
 * Central input sanitizer to strip null bytes, script blocks, event handlers,
 * dangerous URI schemes, and HTML tags from user-supplied text inputs.
 */
public final class InputSanitizer {

    private static final Pattern SCRIPT_BLOCK = Pattern.compile(
            "<\\s*script[^>]*>.*?<\\s*/\\s*script\\s*>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern STYLE_OR_IFRAME = Pattern.compile(
            "<\\s*(iframe|object|embed|style)[^>]*>.*?<\\s*/\\s*\\1\\s*>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern EVENT_HANDLER = Pattern.compile("on\\w+\\s*=", Pattern.CASE_INSENSITIVE);
    private static final Pattern DANGEROUS_URI = Pattern.compile("(javascript|vbscript|data:text/html)\\s*:", Pattern.CASE_INSENSITIVE);
    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]");

    private InputSanitizer() {}

    public static String sanitize(String input) {
        if (input == null) {
            return null;
        }
        String cleaned = CONTROL_CHARS.matcher(input).replaceAll("");
        cleaned = SCRIPT_BLOCK.matcher(cleaned).replaceAll("");
        cleaned = STYLE_OR_IFRAME.matcher(cleaned).replaceAll("");
        cleaned = EVENT_HANDLER.matcher(cleaned).replaceAll("");
        cleaned = DANGEROUS_URI.matcher(cleaned).replaceAll("");
        cleaned = HTML_TAG.matcher(cleaned).replaceAll("");
        return cleaned.trim();
    }

    public static String sanitizeUrl(String url) {
        String cleaned = sanitize(url);
        if (cleaned == null || cleaned.isEmpty()) {
            return cleaned;
        }
        String lower = cleaned.toLowerCase();
        if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("/")) {
            return cleaned;
        }
        return "";
    }
}
