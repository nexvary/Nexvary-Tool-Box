package com.nexvary.smartcleaner;

import java.text.DateFormat;
import java.util.Date;

public final class FormatUtils {
    private FormatUtils() {}
    public static String bytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double value = bytes;
        String[] units = {"KB", "MB", "GB", "TB"};
        int i = -1;
        do { value /= 1024.0; i++; } while (value >= 1024 && i < units.length - 1);
        return String.format(java.util.Locale.getDefault(), "%.1f %s", value, units[i]);
    }
    public static String date(long secondsOrMillis) {
        long millis = secondsOrMillis < 10_000_000_000L ? secondsOrMillis * 1000L : secondsOrMillis;
        return DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(millis));
    }
}
