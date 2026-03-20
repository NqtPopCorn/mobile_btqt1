package com.example.btqt_1.model;
import com.google.gson.annotations.SerializedName;
import java.util.Map;

public class MetalPriceResponse {

  @SerializedName("success")
  private boolean success;

  @SerializedName("timestamp")
  private long timestamp;

  @SerializedName("base")
  private String base;

  // Sử dụng Map để lấy linh hoạt các loại tiền tệ/vàng (VD: XAU, VND, EUR)
  @SerializedName("rates")
  private Map<String, Double> rates;

  // --- Getters ---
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
}
