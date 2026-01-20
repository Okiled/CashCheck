package com.cashcheck.utils;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Utility class for formatting currency values
 */
public class CurrencyFormatter {

    private static final DecimalFormat IDR_FORMAT;
    private static final DecimalFormat CRYPTO_FORMAT;
    private static final DecimalFormat PERCENTAGE_FORMAT;

    static {
        // Indonesian Rupiah format: Rp 1.234.567
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("id", "ID"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');

        IDR_FORMAT = new DecimalFormat("#,##0", symbols);
        CRYPTO_FORMAT = new DecimalFormat("#,##0.########", symbols);
        PERCENTAGE_FORMAT = new DecimalFormat("#,##0.##", symbols);
    }

    /**
     * Format value as Indonesian Rupiah
     * Example: 1500000 -> "Rp 1.500.000"
     */
    public static String formatRupiah(double value) {
        return "Rp " + IDR_FORMAT.format(value);
    }

    /**
     * Format value as Indonesian Rupiah without "Rp" prefix
     * Example: 1500000 -> "1.500.000"
     */
    public static String formatNumber(double value) {
        return IDR_FORMAT.format(value);
    }

    /**
     * Format crypto amount (up to 8 decimal places)
     * Example: 0.00034521 -> "0,00034521"
     */
    public static String formatCrypto(double value) {
        return CRYPTO_FORMAT.format(value);
    }

    /**
     * Format percentage value
     * Example: 35.5 -> "35,5%"
     */
    public static String formatPercentage(double value) {
        return PERCENTAGE_FORMAT.format(value) + "%";
    }

    /**
     * Parse formatted rupiah string back to double
     * Example: "1.500.000" -> 1500000.0
     */
    public static double parseRupiah(String formatted) {
        try {
            // Remove "Rp " prefix and spaces
            String cleaned = formatted.replace("Rp", "")
                    .replace(" ", "")
                    .replace(".", "")
                    .replace(",", ".");
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Format large numbers with suffix (K, M, B)
     * Example: 1500000 -> "1,5 Jt"
     */
    public static String formatCompact(double value) {
        if (value >= 1_000_000_000_000L) {
            return String.format(new Locale("id", "ID"), "%.1f T", value / 1_000_000_000_000L);
        } else if (value >= 1_000_000_000) {
            return String.format(new Locale("id", "ID"), "%.1f M", value / 1_000_000_000);
        } else if (value >= 1_000_000) {
            return String.format(new Locale("id", "ID"), "%.1f Jt", value / 1_000_000);
        } else if (value >= 1_000) {
            return String.format(new Locale("id", "ID"), "%.1f Rb", value / 1_000);
        }
        return formatNumber(value);
    }

    /**
     * Format rupiah with compact notation
     * Example: 1500000 -> "Rp 1,5 Jt"
     */
    public static String formatRupiahCompact(double value) {
        return "Rp " + formatCompact(value);
    }
}
