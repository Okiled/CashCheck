package com.cashcheck.api;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    private static final String BINANCE_BASE_URL = "https://api.binance.com/";
    private static final String FRANKFURTER_BASE_URL = "https://api.frankfurter.dev/v1/";

    private static Retrofit binanceRetrofit = null;
    private static BinanceApi binanceApi = null;

    private static Retrofit fxRetrofit = null;
    private static FxRateApi fxRateApi = null;

    private static OkHttpClient getOkHttpClient() {
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS);

        // Add logging interceptor
        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
        loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BASIC);
        builder.addInterceptor(loggingInterceptor);

        return builder.build();
    }

    public static Retrofit getBinanceClient() {
        if (binanceRetrofit == null) {
            binanceRetrofit = new Retrofit.Builder()
                    .baseUrl(BINANCE_BASE_URL)
                    .client(getOkHttpClient())
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return binanceRetrofit;
    }

    public static BinanceApi getBinanceApi() {
        if (binanceApi == null) {
            binanceApi = getBinanceClient().create(BinanceApi.class);
        }
        return binanceApi;
    }

    public static Retrofit getFxClient() {
        if (fxRetrofit == null) {
            fxRetrofit = new Retrofit.Builder()
                    .baseUrl(FRANKFURTER_BASE_URL)
                    .client(getOkHttpClient())
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return fxRetrofit;
    }

    public static FxRateApi getFxRateApi() {
        if (fxRateApi == null) {
            fxRateApi = getFxClient().create(FxRateApi.class);
        }
        return fxRateApi;
    }

    public static final String[] CRYPTO_SYMBOLS = {
            "BTCUSDT",
            "ETHUSDT",
            "BNBUSDT",
            "SOLUSDT",
            "XRPUSDT",
            "ADAUSDT",
            "DOGEUSDT",
            "DOTUSDT"
    };
}
