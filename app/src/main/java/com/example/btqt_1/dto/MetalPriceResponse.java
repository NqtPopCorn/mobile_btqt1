package com.example.btqt_1.dto;

import com.google.gson.annotations.SerializedName;

import java.util.Map;

/**
 * DTO ánh xạ JSON từ endpoint latest của MetalPriceAPI.
 */
public class MetalPriceResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("timestamp")
    private long timestamp;

    @SerializedName("base")
    private String base;

    @SerializedName("rates")
    private Map<String, Double> rates;

    @SerializedName("error")
    private ApiError error;

    public boolean isSuccess() {
        return success;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getBase() {
        return base;
    }

    public Map<String, Double> getRates() {
        return rates;
    }

    public ApiError getError() {
        return error;
    }
}
