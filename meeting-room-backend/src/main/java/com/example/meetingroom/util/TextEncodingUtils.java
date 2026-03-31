package com.example.meetingroom.util;

import java.nio.charset.StandardCharsets;

public final class TextEncodingUtils {

    private TextEncodingUtils() {
    }

    public static String repairUtf8Mojibake(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        if (!looksLikeMojibake(value)) {
            return value;
        }

        String repaired = new String(value.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
        return repaired.contains("\uFFFD") ? value : repaired;
    }

    private static boolean looksLikeMojibake(String value) {
        return value.contains("å")
                || value.contains("ä")
                || value.contains("æ")
                || value.contains("ç")
                || value.contains("é")
                || value.contains("Ã")
                || value.contains("Â");
    }
}
