package com.example.btqt_1;

/** Model đại diện cho 1 bản ghi lịch sử tra cứu. */
public class ConversionHistoryItem {
    private final long id;
    private final String createdAt;
    private final String goldType;
    private final String unit;
    private final double amount;
    private final double resultVnd;

    public ConversionHistoryItem(long id, String createdAt, String goldType, String unit, double amount, double resultVnd) {
        this.id = id;
        this.createdAt = createdAt;
        this.goldType = goldType;
        this.unit = unit;
        this.amount = amount;
        this.resultVnd = resultVnd;
    }

    public long getId() {
        return id;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getGoldType() {
        return goldType;
    }

    public String getUnit() {
        return unit;
    }

    public double getAmount() {
        return amount;
    }

    public double getResultVnd() {
        return resultVnd;
    }
}
