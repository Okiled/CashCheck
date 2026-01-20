package com.cashcheck.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.cashcheck.api.ApiClient;
import com.cashcheck.models.CashflowData;
import com.cashcheck.models.FxLatestResponse;
import com.google.gson.Gson;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PreferencesManager {

    private static final String PREF_NAME = "CashCheckPrefs";
    private static final String KEY_CASHFLOW_DATA = "cashflow_data";
    private static final String KEY_LAST_CRYPTO_PRICES = "last_crypto_prices";
    private static final String KEY_FIRST_LAUNCH = "first_launch";
    private static final String KEY_FX_USD_IDR_RATE = "fx_usd_idr_rate";
    private static final String KEY_FX_USD_IDR_DATE = "fx_usd_idr_date";
    private static final String KEY_FX_USD_IDR_FETCHED_AT = "fx_usd_idr_fetched_at";

    private static final long FX_CACHE_TTL_MS = 12 * 60 * 60 * 1000; // 12 hours

    private SharedPreferences sharedPreferences;
    private SharedPreferences.Editor editor;
    private Gson gson;

    private static PreferencesManager instance;

    public interface FxRateCallback {
        void onResult(Double rate, String date, String source);
    }

    private PreferencesManager(Context context) {
        sharedPreferences = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = sharedPreferences.edit();
        gson = new Gson();
    }

    public static synchronized PreferencesManager getInstance(Context context) {
        if (instance == null) {
            instance = new PreferencesManager(context);
        }
        return instance;
    }

    public void saveCashflowData(CashflowData data) {
        String json = gson.toJson(data);
        editor.putString(KEY_CASHFLOW_DATA, json);
        editor.apply();
    }

    public CashflowData getCashflowData() {
        String json = sharedPreferences.getString(KEY_CASHFLOW_DATA, null);
        if (json != null) {
            return gson.fromJson(json, CashflowData.class);
        }
        return null;
    }

    public void clearCashflowData() {
        editor.remove(KEY_CASHFLOW_DATA);
        editor.apply();
    }

    public void saveCryptoPrices(String pricesJson) {
        editor.putString(KEY_LAST_CRYPTO_PRICES, pricesJson);
        editor.apply();
    }

    public String getCryptoPrices() {
        return sharedPreferences.getString(KEY_LAST_CRYPTO_PRICES, null);
    }

    public boolean isFirstLaunch() {
        return sharedPreferences.getBoolean(KEY_FIRST_LAUNCH, true);
    }

    public void setFirstLaunch(boolean isFirst) {
        editor.putBoolean(KEY_FIRST_LAUNCH, isFirst);
        editor.apply();
    }

    public void saveFxRate(double rate, String date) {
        editor.putLong(KEY_FX_USD_IDR_RATE, Double.doubleToRawLongBits(rate));
        editor.putString(KEY_FX_USD_IDR_DATE, date);
        editor.putLong(KEY_FX_USD_IDR_FETCHED_AT, System.currentTimeMillis());
        editor.apply();
    }

    public Double getCachedFxRate() {
        if (!sharedPreferences.contains(KEY_FX_USD_IDR_RATE)) {
            return null;
        }
        long bits = sharedPreferences.getLong(KEY_FX_USD_IDR_RATE, 0);
        return Double.longBitsToDouble(bits);
    }

    public String getCachedFxDate() {
        return sharedPreferences.getString(KEY_FX_USD_IDR_DATE, null);
    }

    public boolean isFxCacheValid() {
        long fetchedAt = sharedPreferences.getLong(KEY_FX_USD_IDR_FETCHED_AT, 0);
        if (fetchedAt == 0) return false;
        return (System.currentTimeMillis() - fetchedAt) < FX_CACHE_TTL_MS;
    }

    public void getUsdToIdrRate(FxRateCallback callback) {
        if (isFxCacheValid()) {
            Double rate = getCachedFxRate();
            String date = getCachedFxDate();
            if (rate != null) {
                callback.onResult(rate, date, "cache");
                return;
            }
        }

        ApiClient.getFxRateApi().getLatest("USD", "IDR").enqueue(new Callback<FxLatestResponse>() {
            @Override
            public void onResponse(Call<FxLatestResponse> call, Response<FxLatestResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Double rate = response.body().getRate("IDR");
                    String date = response.body().getDate();
                    if (rate != null) {
                        saveFxRate(rate, date);
                        callback.onResult(rate, date, "network");
                        return;
                    }
                }
                returnStaleOrNull(callback);
            }

            @Override
            public void onFailure(Call<FxLatestResponse> call, Throwable t) {
                returnStaleOrNull(callback);
            }
        });
    }

    private void returnStaleOrNull(FxRateCallback callback) {
        Double cachedRate = getCachedFxRate();
        if (cachedRate != null) {
            callback.onResult(cachedRate, getCachedFxDate(), "stale");
        } else {
            callback.onResult(null, null, null);
        }
    }

    public void clearAll() {
        editor.clear();
        editor.apply();
    }
}
