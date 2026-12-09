package com.creatorhub.service;

import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

public final class Checks {
    private Checks() {
    }

    public static void check(boolean condition, String message) {
        if (!condition) {
            throw new ApiException(HttpStatus.BAD_REQUEST, message);
        }
    }

    public static <T> T found(Optional<T> row, String label) {
        return row.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, label + " could not be found."));
    }

    public static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    /** Parses a number from a form field. Returns null when it is not a usable number. */
    public static BigDecimal number(String value) {
        String text = clean(value);
        if (text.isEmpty() || text.length() > 20) {
            return null;
        }
        try {
            BigDecimal parsed = new BigDecimal(text);
            // Rejects huge exponents such as 1e999999999
            return parsed.abs().compareTo(new BigDecimal("1000000000")) > 0 || parsed.scale() > 10 ? null : parsed;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
