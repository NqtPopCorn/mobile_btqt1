package com.example.btqt_1.dto;

import com.google.gson.annotations.SerializedName;

/**
 * DTO ánh xạ phần error trả về từ API khi request thất bại.
 */
public class ApiError {

    @SerializedName("code")
    private int code;

    @SerializedName("info")
    private String info;

    public int getCode() {
        return code;
    }

    public String getInfo() {
        return info;
    }
}
