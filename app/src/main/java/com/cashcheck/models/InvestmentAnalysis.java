package com.cashcheck.models;

import java.io.Serializable;

/**
 * Model for investment analysis result
 */
public class InvestmentAnalysis implements Serializable {

    public enum Verdict {
        SAFE,       // invest_ratio <= 30% + adequate emergency fund
        CAUTION,    // invest_ratio 30-50% OR inadequate emergency fund
        DANGER      // invest_ratio > 50% OR no emergency fund OR negative cashflow
    }

    private CashflowData cashflowData;
    private Asset selectedAsset;
    private double purchaseQuantity;
    private double totalInvestmentCost;
    private double investmentRatio;
    private Verdict verdict;
    private double maxSafeInvestment;

    public InvestmentAnalysis() {
    }

    /**
     * Perform investment analysis
     *
     * @param cashflowData User's cashflow data
     * @param asset Selected asset to invest in
     * @param quantity Amount to purchase
     */
    public InvestmentAnalysis(CashflowData cashflowData, Asset asset, double quantity) {
        this.cashflowData = cashflowData;
        this.selectedAsset = asset;
        this.purchaseQuantity = quantity;

        analyze();
    }

    /**
     * Calculate and determine verdict
     */
    private void analyze() {
        // Calculate total investment cost
        this.totalInvestmentCost = selectedAsset.calculateCost(purchaseQuantity);

        // Best-method: base "ability to buy" on current balance (stored in emergencyFund)
        double currentBalance = cashflowData.getEmergencyFund();
        double monthlyNet = cashflowData.getFreeCashflow();

        // Safe cap is the tighter of:
        // - 20% of current balance
        // - 30% of positive monthly net cashflow
        double byBalance = Math.max(0, currentBalance) * 0.20;
        double byCashflow = Math.max(0, monthlyNet) * 0.30;
        this.maxSafeInvestment = Math.min(byBalance, byCashflow);

        // Calculate investment ratio
        if (currentBalance <= 0) {
            this.investmentRatio = 100;
        } else {
            this.investmentRatio = (totalInvestmentCost / currentBalance) * 100;
        }

        // Determine verdict
        determineVerdict();
    }

    /**
     * Determine verdict based on analysis
     *
     * Verdict Logic:
     * - SAFE (green): invest_ratio <= 30% + has adequate emergency fund
     * - CAUTION (yellow): invest_ratio 30-50% OR inadequate emergency fund
     * - DANGER (red): invest_ratio > 50% OR no emergency fund OR negative cashflow
     */
    private void determineVerdict() {
        double currentBalance = cashflowData.getEmergencyFund();
        double monthlyNet = cashflowData.getFreeCashflow();
        boolean hasEmergencyFund = currentBalance > 0;
        boolean hasAdequateEmergencyFund = cashflowData.hasAdequateEmergencyFund();

        // DANGER conditions
        if (!hasEmergencyFund) {
            // No emergency fund at all
            this.verdict = Verdict.DANGER;
            return;
        }

        if (investmentRatio > 50) {
            // Investment is more than 50% of free cashflow
            this.verdict = Verdict.DANGER;
            return;
        }

        // CAUTION conditions
        if (monthlyNet <= 0) {
            // You may have savings, but cashflow is negative/zero -> caution
            this.verdict = Verdict.CAUTION;
            return;
        }

        if (totalInvestmentCost > maxSafeInvestment) {
            this.verdict = Verdict.CAUTION;
            return;
        }

        if (investmentRatio > 30 || !hasAdequateEmergencyFund) {
            this.verdict = Verdict.CAUTION;
            return;
        }

        // SAFE - all conditions met
        this.verdict = Verdict.SAFE;
    }

    // Getters
    public CashflowData getCashflowData() {
        return cashflowData;
    }

    public Asset getSelectedAsset() {
        return selectedAsset;
    }

    public double getPurchaseQuantity() {
        return purchaseQuantity;
    }

    public double getTotalInvestmentCost() {
        return totalInvestmentCost;
    }

    public double getInvestmentRatio() {
        return investmentRatio;
    }

    public Verdict getVerdict() {
        return verdict;
    }

    public double getMaxSafeInvestment() {
        return maxSafeInvestment;
    }

    /**
     * Get recommendation message based on verdict
     */
    public String getRecommendationMessage() {
        double currentBalance = cashflowData.getEmergencyFund();
        double monthlyNet = cashflowData.getFreeCashflow();
        double emergencyFundGap = cashflowData.getIdealEmergencyFund() - currentBalance;

        switch (verdict) {
            case SAFE:
                return String.format(
                    "Mantap! Kamu bisa investasi Rp %,.0f dengan aman. " +
                    "Uang saat ini cukup dan cashflow bulan ini positif (rasio %.1f%% dari saldo).",
                    totalInvestmentCost, investmentRatio
                );

            case CAUTION:
                if (!cashflowData.hasAdequateEmergencyFund()) {
                    return String.format(
                        "Uang saat ini belum cukup untuk dana darurat ideal (kurang Rp %,.0f). " +
                        "Pertimbangkan untuk sisihkan dulu sebelum investasi. " +
                        "Maksimal investasi aman saat ini: Rp %,.0f.",
                        emergencyFundGap, maxSafeInvestment
                    );
                } else {
                    return String.format(
                        "Rasio investasi %.1f%% cukup tinggi atau cashflow kamu belum stabil (bulan ini: Rp %,.0f). " +
                        "Sebaiknya investasi maksimal Rp %,.0f.",
                        investmentRatio, monthlyNet,
                        investmentRatio, maxSafeInvestment
                    );
                }

            case DANGER:
                if (currentBalance <= 0) {
                    return "Saldo kamu 0/negatif. Isi uang saat ini atau perbaiki transaksi dulu sebelum investasi.";
                }

                return String.format(
                        "Investasi Rp %,.0f terlalu besar (%.1f%% dari saldo). Maksimal yang aman: Rp %,.0f.",
                        totalInvestmentCost, investmentRatio, maxSafeInvestment
                );

            default:
                return "Analisis selesai.";
        }
    }
}
