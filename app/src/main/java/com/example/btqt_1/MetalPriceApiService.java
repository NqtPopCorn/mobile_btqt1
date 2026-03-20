package com.example.btqt_1;

import com.example.btqt_1.model.MetalPriceResponse;
import com.example.btqt_1.model.TimeframeResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface MetalPriceApiService {

  // Endpoint lấy giá mới nhất
  @GET("v1/latest")
  Call<MetalPriceResponse> getLatestPrices(
          @Query("api_key") String apiKey,
          @Query("base") String baseCurrency,   // Thường là USD
          @Query("currencies") String currencies // Ví dụ: "XAU,VND"
  );

  @GET("v1/timeframe")
  Call<TimeframeResponse> getTimeframePrices(
          @Query("api_key") String apiKey,
          @Query("start_date") String startDate,
          @Query("end_date") String endDate,
          @Query("base") String baseCurrency,
          @Query("currencies") String currencies
  );
}