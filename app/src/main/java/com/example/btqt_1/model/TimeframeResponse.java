package com.example.btqt_1.model;

import com.google.gson.annotations.SerializedName;
import java.util.Map;

public class TimeframeResponse {

  @SerializedName("success")
  private boolean success;

  // Map chứa Ngày (String) -> Map chứa (Loại tiền -> Tỷ giá)
  @SerializedName("rates")
  private Map<String, Map<String, Double>> rates;

  public boolean isSuccess() {
    return success;
  }

  public Map<String, Map<String, Double>> getRates() {
    return rates;
  }
}
