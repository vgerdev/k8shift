package com.zappapps.k8shift.commons.util;

import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;

/**
 * Human-readable age helpers for resource timestamps.
 */
public final class TimeUtil {

    private TimeUtil() {
    }

    /**
     * Converts an RFC3339 / ISO-8601 timestamp to a short age string (e.g. {@code 5m}, {@code 2h}).
     */
    public static String toAge(String isoTimestamp) {
        if (isoTimestamp == null || isoTimestamp.isBlank()) {
            return "-";
        }
        try {
            Instant created = Instant.parse(isoTimestamp);
            return formatDuration(Duration.between(created, Instant.now()));
        } catch (DateTimeParseException ex) {
            return isoTimestamp;
        }
    }

    public static String formatDuration(Duration duration) {
        if (duration == null || duration.isNegative()) {
            return "-";
        }
        long seconds = duration.getSeconds();
        if (seconds < 60) {
            return seconds + "s";
        }
        long minutes = seconds / 60;
        if (minutes < 60) {
            return minutes + "m";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + "h";
        }
        long days = hours / 24;
        if (days < 365) {
            return days + "d";
        }
        return (days / 365) + "y";
    }
}
