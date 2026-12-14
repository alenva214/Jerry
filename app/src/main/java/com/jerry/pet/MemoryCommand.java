package com.jerry.pet;

import java.util.Locale;

final class MemoryCommand {
    static final int LIMIT = 300;
    static final int CAPACITY = 30;
    static final String ADD = "remember that ";
    static boolean reads(String raw) {
        if (raw == null) return false;
        String key = raw.trim().toLowerCase(Locale.ROOT).replaceFirst("[?!.]+$", "").trim();
        return key.equals("show memory") || key.equals("read memory")
                || key.equals("what do you remember") || key.equals("show saved facts");
    }
    static boolean saves(String raw) {
        if (raw == null) return false;
        String key = raw.trim().toLowerCase(Locale.ROOT);
        return key.equals(ADD.trim()) || key.startsWith(ADD);
    }
    static String fact(String raw) {
        if (!saves(raw)) return null;
        String value = raw.trim().substring(ADD.length() - 1).trim();
        return clean(value);
    }
    static String clean(String raw) {
        if (raw == null) return null;
        String value = raw.replaceAll("[\\p{Cc}\\p{Cf}]+", " ").trim();
        return value.isEmpty() || value.length() > LIMIT ? null : value;
    }
}
