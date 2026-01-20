package com.cashcheck.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Industrial-grade money parser for IDR (long) and decimal currencies (BigDecimal).
 * RULE: IDR stored as long (no decimals), USDT/USD as BigDecimal/String.
 */
public class MoneyParser {

    private static final DecimalFormatSymbols ID_SYMBOLS;
    private static final DecimalFormat IDR_FORMATTER;

    static {
        ID_SYMBOLS = new DecimalFormatSymbols(new Locale("id", "ID"));
        ID_SYMBOLS.setGroupingSeparator('.');
        ID_SYMBOLS.setDecimalSeparator(',');

        IDR_FORMATTER = new DecimalFormat("#,###", ID_SYMBOLS);
    }

    /**
     * Parse user input string to IDR long value.
     * Handles: "Rp", spaces, dots, commas, empty strings.
     * Examples:
     *   "5.000.000" -> 5000000
     *   "Rp 1.234.567" -> 1234567
     *   "1234567" -> 1234567
     *   "" -> 0
     *   null -> 0
     */
    public static long parseIdr(String input) {
        if (input == null || input.trim().isEmpty()) {
            return 0L;
        }

        // Remove Rp, spaces, and other non-numeric except digits
        String cleaned = input
                .replace("Rp", "")
                .replace("rp", "")
                .replace(" ", "")
                .replace(".", "")  // Remove thousand separator
                .replace(",", ""); // Remove any comma

        if (cleaned.isEmpty()) {
            return 0L;
        }

        try {
            return Long.parseLong(cleaned);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    /**
     * Format long IDR value to display string.
     * Example: 5000000 -> "Rp 5.000.000"
     */
    public static String formatIdr(long value) {
        return "Rp " + IDR_FORMATTER.format(value);
    }

    /**
     * Format long IDR value without prefix.
     * Example: 5000000 -> "5.000.000"
     */
    public static String formatIdrNoPrefix(long value) {
        return IDR_FORMATTER.format(value);
    }

    /**
     * Format IDR compact for large values.
     * Example: 50000000 -> "Rp 50 Jt"
     */
    public static String formatIdrCompact(long value) {
        if (value >= 1_000_000_000_000L) {
            return String.format(new Locale("id"), "Rp %.1f T", value / 1_000_000_000_000.0);
        } else if (value >= 1_000_000_000L) {
            return String.format(new Locale("id"), "Rp %.1f M", value / 1_000_000_000.0);
        } else if (value >= 1_000_000L) {
            return String.format(new Locale("id"), "Rp %.1f Jt", value / 1_000_000.0);
        } else if (value >= 1_000L) {
            return String.format(new Locale("id"), "Rp %.1f Rb", value / 1_000.0);
        }
        return formatIdr(value);
    }

    /**
     * Parse decimal string to BigDecimal safely.
     * For USDT/USD prices.
     */
    public static BigDecimal parseDecimal(String input) {
        if (input == null || input.trim().isEmpty()) {
            return BigDecimal.ZERO;
        }

        String cleaned = input.trim()
                .replace("$", "")
                .replace(" ", "")
                .replace(",", ""); // US format comma

        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    /**
     * Format BigDecimal to USDT display.
     * Example: 92133.09 -> "$ 92,133.09"
     */
    public static String formatUsdt(BigDecimal value) {
        if (value == null) return "$ 0";

        DecimalFormat df;
        if (value.compareTo(new BigDecimal("1000")) >= 0) {
            df = new DecimalFormat("$ #,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        } else if (value.compareTo(BigDecimal.ONE) >= 0) {
            df = new DecimalFormat("$ #,##0.0000", DecimalFormatSymbols.getInstance(Locale.US));
        } else {
            df = new DecimalFormat("$ #,##0.000000", DecimalFormatSymbols.getInstance(Locale.US));
        }
        return df.format(value);
    }

    /**
     * Calculate percentage with BigDecimal precision.
     * Returns result as String "XX.XX"
     */
    public static String calculatePercentage(BigDecimal numerator, BigDecimal denominator) {
        if (denominator == null || denominator.compareTo(BigDecimal.ZERO) == 0) {
            return "0.00";
        }
        BigDecimal result = numerator
                .multiply(new BigDecimal("100"))
                .divide(denominator, 2, RoundingMode.HALF_UP);
        return result.toPlainString();
    }

    /**
     * Validate if amount is valid for transaction.
     * @return null if valid, error message if invalid
     */
    public static String validateAmount(long amount) {
        if (amount <= 0) {
            return "Jumlah harus lebih dari 0";
        }
        if (amount > 999_999_999_999L) {
            return "Maksimal Rp 999 Miliar";
        }
        return null; // valid
    }
}
