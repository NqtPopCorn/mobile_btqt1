package com.example.btqt_1.model;

import androidx.annotation.NonNull;

import com.example.btqt_1.dto.MetalPriceResponse;
import com.example.btqt_1.dto.TimeframeResponse;

import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MetalPriceApiModel {

  private final MetalPriceApiDotComClient.MetalPriceApiDotComService apiService;
//  private MetalPriceResponse lastedPriceResponse;

  public MetalPriceApiModel() {
    apiService = MetalPriceApiDotComClient
            .getClient()
            .create(MetalPriceApiDotComClient.MetalPriceApiDotComService.class);
  }

  // =============================
  // Callback interface
  // =============================

  public interface LatestPriceCallback {
    void onSuccess(double goldToVnd);
    void onError(Throwable t);
  }

  public interface HistoricalCallback {
    void onSuccess(Map<String, Map<String, Double>> data);
    void onError(Throwable t);
  }

  // =============================
  // API: Latest price
  // =============================

  public void fetchLatestGoldPrice(String apiKey, LatestPriceCallback callback) {
    apiService.getLatestPrices(apiKey, "VND", "XAU")
            .enqueue(new Callback<MetalPriceResponse>() {
              @Override
              public void onResponse(@NonNull Call<MetalPriceResponse> call,
                                     @NonNull Response<MetalPriceResponse> response) {
//                lastedPriceResponse = response.body();
                if (response.isSuccessful() && response.body() != null) {
                  Map<String, Double> rates = response.body().getRates();

                  if (rates.containsKey("XAU")) {
                    double xauRate = rates.get("XAU");

                    // Giá 1 ounce vàng theo VND
                    double goldToVnd = 1 / xauRate;

                    callback.onSuccess(goldToVnd);
                    return;
                  }
                }
                callback.onError(new Exception("Invalid response"));
              }

              @Override
              public void onFailure(@NonNull Call<MetalPriceResponse> call,
                                    @NonNull Throwable t) {
                callback.onError(t);
              }
            });
  }

  // =============================
  // API: Historical data
  // =============================

  public void fetchHistorical(String apiKey,
                              String startDate,
                              String endDate,
                              HistoricalCallback callback) {

    apiService.getTimeframePrices(apiKey, startDate, endDate, "VND", "XAU")
            .enqueue(new Callback<TimeframeResponse>() {
              @Override
              public void onResponse(Call<TimeframeResponse> call,
                                     Response<TimeframeResponse> response) {

                if (response.isSuccessful() && response.body() != null) {
                  Map<String, Map<String, Double>> rates = response.body().getRates();

                  if (rates != null) {
                    callback.onSuccess(rates);
                    return;
                  }
                }
                callback.onError(new Exception("Invalid response"));
              }

              @Override
              public void onFailure(Call<TimeframeResponse> call, Throwable t) {
                callback.onError(t);
              }
            });
  }
}