package com.example.btqt_1;

/** Model đại diện cho 1 dòng trong bảng giá trực tuyến. */
public class GoldPriceItem {
    private final String name;
    private final double buyPrice;
    private final double sellPrice;
    private final String unit;

    public GoldPriceItem(String name, double buyPrice, double sellPrice, String unit) {
        this.name = name;
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
        this.unit = unit;
    }

    public String getName() {
        return name;
    }

    public double getBuyPrice() {
        return buyPrice;
    }

    public double getSellPrice() {
        return sellPrice;
    }

    public String getUnit() {
        return unit;
    }
}
