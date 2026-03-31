package com.example.btqt_1.model;

import androidx.annotation.NonNull;

import com.example.btqt_1.dto.MetalPriceResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Tầng model chịu trách nhiệm gọi API latest price và trả dữ liệu về MainActivity.
 *
 * Hiện tại class này chỉ giữ phần dùng thật trong project:
 * - fetchLatestGoldPrice(...)
 *
 * Phần historical/timeframe cũ đã bỏ vì app đã chuyển sang đọc biểu đồ từ SQLite local
 * để tiết kiệm quota free plan.
 */
public class MetalPriceApiModel {

    private final MetalPriceApiDotComClient.MetalPriceApiDotComService apiService;

    public MetalPriceApiModel() {
        apiService = MetalPriceApiDotComClient
                .getClient()
                .create(MetalPriceApiDotComClient.MetalPriceApiDotComService.class);
    }

    /** Callback trả về giá vàng latest quy đổi sang VND / ounce. */
    public interface LatestPriceCallback {
        void onSuccess(double goldToVnd);
        void onError(Throwable t);
    }

    /**
     * Gọi endpoint latest của MetalPriceAPI.
     *
     * base = VND, currencies = XAU nghĩa là API trả về rate của XAU theo base VND.
     * Ở đây app lấy nghịch đảo 1 / rate để ra giá vàng theo VND / ounce.
     */
    public void fetchLatestGoldPrice(String apiKey, LatestPriceCallback callback) {
        apiService.getLatestPrices(apiKey, "VND", "XAU")
                .enqueue(new Callback<MetalPriceResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<MetalPriceResponse> call,
                                           @NonNull Response<MetalPriceResponse> response) {

                        if (response.body() != null) {
                            MetalPriceResponse body = response.body();

                            if (body.isSuccess()
                                    && body.getRates() != null
                                    && body.getRates().containsKey("XAU")) {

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
}
