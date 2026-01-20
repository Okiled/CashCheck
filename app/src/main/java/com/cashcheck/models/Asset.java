package com.cashcheck.models;

public class Asset {
    private String id;
    private String symbol;
    private String name;
    private AssetType type;
    private double price;
    private double priceChange;
    private boolean isSelected;

    public enum AssetType {
        CRYPTO
    }

    public Asset() {
    }

    public Asset(String id, String symbol, String name, AssetType type, double price) {
        this.id = id;
        this.symbol = symbol;
        this.name = name;
        this.type = type;
        this.price = price;
        this.priceChange = 0;
        this.isSelected = false;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public AssetType getType() {
        return type;
    }

    public void setType(AssetType type) {
        this.type = type;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public double getPriceChange() {
        return priceChange;
    }

    public void setPriceChange(double priceChange) {
        this.priceChange = priceChange;
    }

    public boolean isSelected() {
        return isSelected;
    }

    public void setSelected(boolean selected) {
        isSelected = selected;
    }

    public String getUnitLabel() {
        return symbol;
    }

    public double calculateCost(double quantity) {
        return price * quantity;
    }
}
