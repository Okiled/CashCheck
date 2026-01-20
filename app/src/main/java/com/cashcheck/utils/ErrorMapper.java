package com.cashcheck.utils;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import retrofit2.HttpException;

/**
 * Maps exceptions and HTTP errors to user-friendly Indonesian messages.
 */
public class ErrorMapper {

    public static final String ERROR_NO_INTERNET = "Tidak ada internet.";
    public static final String ERROR_TIMEOUT = "Koneksi lambat. Coba lagi.";
    public static final String ERROR_RATE_LIMITED = "Terlalu banyak request. Coba lagi sebentar.";
    public static final String ERROR_SERVER = "Server sedang bermasalah. Coba lagi nanti.";
    public static final String ERROR_NOT_FOUND = "Data tidak ditemukan.";
    public static final String ERROR_UNAUTHORIZED = "Sesi berakhir. Silakan login ulang.";
    public static final String ERROR_UNKNOWN = "Terjadi kendala. Coba lagi.";

    /**
     * Map throwable to user-friendly message.
     */
    public static String mapError(Throwable t) {
        if (t == null) {
            return ERROR_UNKNOWN;
        }

        // Network errors
        if (t instanceof UnknownHostException) {
            return ERROR_NO_INTERNET;
        }
        if (t instanceof SocketTimeoutException) {
            return ERROR_TIMEOUT;
        }
        if (t instanceof IOException) {
            String msg = t.getMessage();
            if (msg != null && msg.toLowerCase().contains("timeout")) {
                return ERROR_TIMEOUT;
            }
            return ERROR_NO_INTERNET;
        }

        // HTTP errors
        if (t instanceof HttpException) {
            return mapHttpCode(((HttpException) t).code());
        }

        // Generic
        return ERROR_UNKNOWN;
    }

    /**
     * Map HTTP status code to user-friendly message.
     */
    public static String mapHttpCode(int code) {
        switch (code) {
            case 401:
            case 403:
                return ERROR_UNAUTHORIZED;
            case 404:
                return ERROR_NOT_FOUND;
            case 418: // Binance WAF block
            case 429:
                return ERROR_RATE_LIMITED;
            case 500:
            case 502:
            case 503:
            case 504:
                return ERROR_SERVER;
            default:
                if (code >= 400 && code < 500) {
                    return ERROR_UNKNOWN;
                }
                if (code >= 500) {
                    return ERROR_SERVER;
                }
                return ERROR_UNKNOWN;
        }
    }

    /**
     * Map Firebase error message to user-friendly.
     */
    public static String mapFirebaseError(String error) {
        if (error == null) return ERROR_UNKNOWN;

        String lower = error.toLowerCase();

        if (lower.contains("network") || lower.contains("internet") || lower.contains("connection")) {
            return ERROR_NO_INTERNET;
        }
        if (lower.contains("timeout")) {
            return ERROR_TIMEOUT;
        }
        if (lower.contains("permission") || lower.contains("denied")) {
            return ERROR_UNAUTHORIZED;
        }

        return ERROR_UNKNOWN;
    }

    /**
     * Check if error is retryable.
     */
    public static boolean isRetryable(Throwable t) {
        if (t instanceof SocketTimeoutException) return true;
        if (t instanceof IOException) return true;
        if (t instanceof HttpException) {
            int code = ((HttpException) t).code();
            return code == 429 || code == 503 || code == 504;
        }
        return false;
    }
}
