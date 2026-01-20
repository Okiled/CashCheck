package com.cashcheck.api;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface BinanceApi {

    @GET("api/v3/ticker/24hr")
    Call<List<BinanceTicker>> get24hrTickers();

    @GET("api/v3/ticker/24hr")
    Call<BinanceTicker> get24hrTicker(@Query("symbol") String symbol);

    class BinanceTicker {
        public String symbol;
        public String lastPrice;
        public String priceChangePercent;
        public String highPrice;
        public String lowPrice;
        public String volume;

        public double getLastPriceDouble() {
            try {
                return Double.parseDouble(lastPrice);
            } catch (Exception e) {
                return 0;
            }
        }

        public double getPriceChangePercentDouble() {
            try {
                return Double.parseDouble(priceChangePercent);
            } catch (Exception e) {
                return 0;
            }
        }
    }
}
