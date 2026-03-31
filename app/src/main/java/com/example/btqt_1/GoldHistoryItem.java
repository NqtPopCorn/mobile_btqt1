package com.example.btqt_1;

/**
 * Model đại diện cho giá vàng cơ sở của một ngày.
 * Giá được lưu theo đơn vị VND / ounce.
 */
public class GoldHistoryItem {
    private final String date;
    private final double basePriceVndPerOunce;
    private final String source;

    public GoldHistoryItem(String date, double basePriceVndPerOunce, String source) {
        this.date = date;
        this.basePriceVndPerOunce = basePriceVndPerOunce;
        this.source = source;
    }

    public String getDate() {
        return date;
    }

    public double getBasePriceVndPerOunce() {
        return basePriceVndPerOunce;
    }

    public String getSource() {
        return source;
    }
}
