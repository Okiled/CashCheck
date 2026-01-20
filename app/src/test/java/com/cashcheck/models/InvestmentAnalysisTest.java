package com.cashcheck.models;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class InvestmentAnalysisTest {

    @Test
    public void danger_whenCurrentBalanceZero() {
        CashflowData month = new CashflowData(5_000_000, 4_000_000, 0, 0);
        month.setEmergencyFund(0); // current balance

        Asset asset = new Asset("BTCUSDT", "BTC", "Bitcoin", Asset.AssetType.CRYPTO, 1_000_000);
        InvestmentAnalysis analysis = new InvestmentAnalysis(month, asset, 1);

        assertEquals(InvestmentAnalysis.Verdict.DANGER, analysis.getVerdict());
        assertTrue(analysis.getInvestmentRatio() >= 100);
    }

    @Test
    public void caution_whenMonthlyCashflowNonPositiveEvenIfBalancePositive() {
        // monthlyNet = income - expense - debt = -1jt
        CashflowData month = new CashflowData(2_000_000, 3_000_000, 0, 0);
        month.setEmergencyFund(50_000_000); // current balance

        Asset asset = new Asset("BTCUSDT", "BTC", "Bitcoin", Asset.AssetType.CRYPTO, 10_000_000);
        InvestmentAnalysis analysis = new InvestmentAnalysis(month, asset, 1);

        assertEquals(InvestmentAnalysis.Verdict.CAUTION, analysis.getVerdict());
    }

    @Test
    public void maxSafeInvestment_isMinOfBalanceAndMonthlyCashflowCaps() {
        // monthlyNet = 10jt
        CashflowData month = new CashflowData(20_000_000, 10_000_000, 0, 0);
        month.setEmergencyFund(50_000_000); // current balance

        // 20% balance = 10jt
        // 30% monthlyNet = 3jt
        // => max safe = 3jt
        Asset asset = new Asset("BTCUSDT", "BTC", "Bitcoin", Asset.AssetType.CRYPTO, 1_000_000);
        InvestmentAnalysis analysis = new InvestmentAnalysis(month, asset, 1);

        assertEquals(3_000_000d, analysis.getMaxSafeInvestment(), 0.0001);
    }
}
