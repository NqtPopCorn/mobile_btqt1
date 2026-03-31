package com.example.btqt_1.dto;

import com.google.gson.annotations.SerializedName;
import java.util.Map;

public class TimeframeResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("rates")
    private Map<String, Map<String, Double>> rates;

    @SerializedName("error")
    private ApiError error;

    public boolean isSuccess() {
        return success;
    }

    public Map<String, Map<String, Double>> getRates() {
        return rates;
    }

    public ApiError getError() {
        return error;
    }
}