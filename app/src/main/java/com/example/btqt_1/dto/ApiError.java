package com.example.btqt_1.dto;

import com.google.gson.annotations.SerializedName;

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