package com.cashcheck.utils;

import com.cashcheck.models.Asset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MockDataProvider {

    public static Map<String, Double> getMockCryptoPrices() {
        Map<String, Double> prices = new HashMap<>();
        prices.put("BTC", 1550000000.0);
        prices.put("ETH", 60000000.0);
        prices.put("BNB", 11000000.0);
        prices.put("SOL", 3500000.0);
        prices.put("XRP", 37000.0);
        prices.put("ADA", 17000.0);
        prices.put("DOGE", 6500.0);
        prices.put("DOT", 130000.0);
        return prices;
    }

    public static Map<String, Double> getMockPriceChanges() {
        Map<String, Double> changes = new HashMap<>();
        changes.put("BTC", -2.35);
        changes.put("ETH", 1.82);
        changes.put("BNB", -0.45);
        changes.put("SOL", 5.67);
        changes.put("XRP", -1.23);
        changes.put("ADA", 3.45);
        changes.put("DOGE", -4.56);
        changes.put("DOT", 2.10);
        return changes;
    }

    public static List<Asset> getMockCryptoAssets() {
        List<Asset> assets = new ArrayList<>();
        Map<String, Double> prices = getMockCryptoPrices();
        Map<String, Double> changes = getMockPriceChanges();

        assets.add(createCryptoAsset("BTCUSDT", "BTC", "Bitcoin", prices.get("BTC"), changes.get("BTC")));
        assets.add(createCryptoAsset("ETHUSDT", "ETH", "Ethereum", prices.get("ETH"), changes.get("ETH")));
        assets.add(createCryptoAsset("BNBUSDT", "BNB", "BNB", prices.get("BNB"), changes.get("BNB")));
        assets.add(createCryptoAsset("SOLUSDT", "SOL", "Solana", prices.get("SOL"), changes.get("SOL")));
        assets.add(createCryptoAsset("XRPUSDT", "XRP", "XRP", prices.get("XRP"), changes.get("XRP")));
        assets.add(createCryptoAsset("ADAUSDT", "ADA", "Cardano", prices.get("ADA"), changes.get("ADA")));
        assets.add(createCryptoAsset("DOGEUSDT", "DOGE", "Dogecoin", prices.get("DOGE"), changes.get("DOGE")));
        assets.add(createCryptoAsset("DOTUSDT", "DOT", "Polkadot", prices.get("DOT"), changes.get("DOT")));

        return assets;
    }

    private static Asset createCryptoAsset(String id, String symbol, String name, double price, double change) {
        Asset asset = new Asset(id, symbol, name, Asset.AssetType.CRYPTO, price);
        asset.setPriceChange(change);
        return asset;
    }

    public static Map<String, String> getCryptoNames() {
        Map<String, String> names = new HashMap<>();
        names.put("BTC", "Bitcoin");
        names.put("ETH", "Ethereum");
        names.put("BNB", "BNB");
        names.put("SOL", "Solana");
        names.put("XRP", "XRP");
        names.put("ADA", "Cardano");
        names.put("DOGE", "Dogecoin");
        names.put("DOT", "Polkadot");
        return names;
    }
}
