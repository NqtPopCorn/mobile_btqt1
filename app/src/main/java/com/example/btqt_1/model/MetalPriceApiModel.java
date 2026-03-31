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

                        if (response.body() != null) {
                            MetalPriceResponse body = response.body();

                            if (body.isSuccess() && body.getRates() != null && body.getRates().containsKey("XAU")) {
                                double xauRate = body.getRates().get("XAU");
                                double goldToVnd = 1 / xauRate;
                                callback.onSuccess(goldToVnd);
                                return;
                            }

                            if (body.getError() != null) {
                                callback.onError(new Exception(
                                        "API " + body.getError().getCode() + ": " + body.getError().getInfo()
                                ));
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
                        try {
                            if (response.body() != null) {
                                TimeframeResponse body = response.body();

                                if (body.isSuccess() && body.getRates() != null && !body.getRates().isEmpty()) {
                                    callback.onSuccess(body.getRates());
                                    return;
                                }

                                if (body.getError() != null) {
                                    callback.onError(new Exception(
                                            "API " + body.getError().getCode() + ": " + body.getError().getInfo()
                                    ));
                                    return;
                                }
                            }

                            String rawError = "";
                            if (response.errorBody() != null) {
                                rawError = response.errorBody().string();
                            }

                            callback.onError(new Exception("HTTP " + response.code() + " | " + rawError));
                        } catch (Exception e) {
                            callback.onError(e);
                        }
                    }

                    @Override
                    public void onFailure(Call<TimeframeResponse> call, Throwable t) {
                        callback.onError(t);
                    }
                });
    }
}