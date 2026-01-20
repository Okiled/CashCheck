package com.cashcheck.api;

import com.cashcheck.models.FxLatestResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface FxRateApi {
    @GET("latest")
    Call<FxLatestResponse> getLatest(
            @Query("base") String base,
            @Query("symbols") String symbols
    );
}
