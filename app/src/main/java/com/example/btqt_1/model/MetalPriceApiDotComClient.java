package com.example.btqt_1.model;

import com.example.btqt_1.dto.MetalPriceResponse;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * Tạo Retrofit client để gọi MetalPriceAPI.
 */
public class MetalPriceApiDotComClient {

    private static final String BASE_URL = "https://api.metalpriceapi.com/";
    private static Retrofit retrofit = null;

    /**
     * Tạo singleton Retrofit.
     * Có gắn HttpLoggingInterceptor để dễ xem request / response trong Logcat khi debug.
     */
    public static Retrofit getClient() {
        if (retrofit == null) {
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

    /** Interface mô tả các endpoint mà app đang dùng thật. */
    public interface MetalPriceApiDotComService {

        /** Endpoint lấy giá mới nhất. */
        @GET("v1/latest")
        Call<MetalPriceResponse> getLatestPrices(
                @Query("api_key") String apiKey,
                @Query("base") String baseCurrency,
                @Query("currencies") String currencies
        );
    }
}
