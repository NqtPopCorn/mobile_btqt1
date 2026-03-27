package com.example.btqt_1.model;
import com.example.btqt_1.dto.MetalPriceResponse;
import com.example.btqt_1.dto.TimeframeResponse;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Query;

public class MetalPriceApiDotComClient {

  private static final String BASE_URL = "https://api.metalpriceapi.com/";
  private static Retrofit retrofit = null;

  public static Retrofit getClient() {
    if (retrofit == null) {
      // Thêm Logging Interceptor để xem log API trên Logcat (Rất hữu ích khi fix lỗi)
      HttpLoggingInterceptor interceptor = new HttpLoggingInterceptor();
      interceptor.setLevel(HttpLoggingInterceptor.Level.BODY);
      OkHttpClient client = new OkHttpClient.Builder()
              .addInterceptor(interceptor)
              .build();

      retrofit = new Retrofit.Builder()
              .baseUrl(BASE_URL)
              .client(client)
              .addConverterFactory(GsonConverterFactory.create())
              .build();
    }
    return retrofit;
  }

  public static interface MetalPriceApiDotComService {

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
}
