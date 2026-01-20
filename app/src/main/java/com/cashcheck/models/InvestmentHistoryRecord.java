package com.cashcheck.models;

import java.io.Serializable;

/**
 * Model for investment history record saved to Firebase
 * Schema version 1
 */
public class InvestmentHistoryRecord implements Serializable {

    public static final int SCHEMA_VERSION = 1;

    private String id;
    private String assetPair;
    private String baseSymbol;
    private String displayName;

    // Investment amount in USDT (string for precision)
    private String investAmountUsdt;
    private String priceUsdt;
    private String usdIdrRate;
    private long approxIdr;

    // Input snapshot (all in IDR as long)
    private long incomeIdr;
    private long expenseIdr;
    private long debtIdr;
    private long emergencyFundIdr;
    private long freeCashflowIdr;

    // Output
    private String verdict;
    private String ratioPercent;
    private String recommendation;

    private long createdAt;
    private int schemaVersion = SCHEMA_VERSION;

    public InvestmentHistoryRecord() {}

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getAssetPair() { return assetPair; }
    public void setAssetPair(String assetPair) { this.assetPair = assetPair; }

    public String getBaseSymbol() { return baseSymbol; }
    public void setBaseSymbol(String baseSymbol) { this.baseSymbol = baseSymbol; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getInvestAmountUsdt() { return investAmountUsdt; }
    public void setInvestAmountUsdt(String investAmountUsdt) { this.investAmountUsdt = investAmountUsdt; }

    public String getPriceUsdt() { return priceUsdt; }
    public void setPriceUsdt(String priceUsdt) { this.priceUsdt = priceUsdt; }

    public String getUsdIdrRate() { return usdIdrRate; }
    public void setUsdIdrRate(String usdIdrRate) { this.usdIdrRate = usdIdrRate; }

    public long getApproxIdr() { return approxIdr; }
    public void setApproxIdr(long approxIdr) { this.approxIdr = approxIdr; }

    public long getIncomeIdr() { return incomeIdr; }
    public void setIncomeIdr(long incomeIdr) { this.incomeIdr = incomeIdr; }

    public long getExpenseIdr() { return expenseIdr; }
    public void setExpenseIdr(long expenseIdr) { this.expenseIdr = expenseIdr; }

    public long getDebtIdr() { return debtIdr; }
    public void setDebtIdr(long debtIdr) { this.debtIdr = debtIdr; }

    public long getEmergencyFundIdr() { return emergencyFundIdr; }
    public void setEmergencyFundIdr(long emergencyFundIdr) { this.emergencyFundIdr = emergencyFundIdr; }

    public long getFreeCashflowIdr() { return freeCashflowIdr; }
    public void setFreeCashflowIdr(long freeCashflowIdr) { this.freeCashflowIdr = freeCashflowIdr; }

    public String getVerdict() { return verdict; }
    public void setVerdict(String verdict) { this.verdict = verdict; }

    public String getRatioPercent() { return ratioPercent; }
    public void setRatioPercent(String ratioPercent) { this.ratioPercent = ratioPercent; }

    public String getRecommendation() { return recommendation; }
    public void setRecommendation(String recommendation) { this.recommendation = recommendation; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public int getSchemaVersion() { return schemaVersion; }
    public void setSchemaVersion(int schemaVersion) { this.schemaVersion = schemaVersion; }
}
