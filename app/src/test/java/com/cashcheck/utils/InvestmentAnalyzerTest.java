package com.cashcheck.utils;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.*;

public class InvestmentAnalyzerTest {

    @Test
    public void testDanger_negativeCashflow() {
        InvestmentAnalyzer.AnalysisInput input = new InvestmentAnalyzer.AnalysisInput(
                5_000_000L,  // income
                6_000_000L,  // expense (higher than income)
                0L,          // debt
                3_000_000L,  // emergency fund
                1_000_000L   // invest cost
        );

        InvestmentAnalyzer.AnalysisResult result = InvestmentAnalyzer.analyze(input);

        assertEquals(InvestmentAnalyzer.Verdict.DANGER, result.verdict);
        assertTrue(result.freeCashflowIdr < 0);
    }

    @Test
    public void testDanger_noEmergencyFund() {
        InvestmentAnalyzer.AnalysisInput input = new InvestmentAnalyzer.AnalysisInput(
                10_000_000L,
                5_000_000L,
                0L,
                0L,           // no emergency fund
                1_000_000L
        );

        InvestmentAnalyzer.AnalysisResult result = InvestmentAnalyzer.analyze(input);

        assertEquals(InvestmentAnalyzer.Verdict.DANGER, result.verdict);
    }

    @Test
    public void testDanger_ratioAbove50Percent() {
        InvestmentAnalyzer.AnalysisInput input = new InvestmentAnalyzer.AnalysisInput(
                10_000_000L,
                5_000_000L,
                0L,
                15_000_000L,  // adequate emergency (3x expense)
                3_000_000L    // 60% of 5M free cashflow
        );

        InvestmentAnalyzer.AnalysisResult result = InvestmentAnalyzer.analyze(input);

        assertEquals(InvestmentAnalyzer.Verdict.DANGER, result.verdict);
        assertTrue(result.ratioPercent.compareTo(new BigDecimal("50")) > 0);
    }

    @Test
    public void testCaution_ratio30To50Percent() {
        InvestmentAnalyzer.AnalysisInput input = new InvestmentAnalyzer.AnalysisInput(
                10_000_000L,
                5_000_000L,
                0L,
                15_000_000L,  // adequate emergency
                2_000_000L    // 40% of 5M free cashflow
        );

        InvestmentAnalyzer.AnalysisResult result = InvestmentAnalyzer.analyze(input);

        assertEquals(InvestmentAnalyzer.Verdict.CAUTION, result.verdict);
        assertTrue(result.ratioPercent.compareTo(new BigDecimal("30")) > 0);
        assertTrue(result.ratioPercent.compareTo(new BigDecimal("50")) <= 0);
    }

    @Test
    public void testCaution_inadequateEmergencyFund() {
        InvestmentAnalyzer.AnalysisInput input = new InvestmentAnalyzer.AnalysisInput(
                10_000_000L,
                5_000_000L,
                0L,
                10_000_000L,  // only 2x expense, need 3x
                1_000_000L    // 20% ratio is fine
        );

        InvestmentAnalyzer.AnalysisResult result = InvestmentAnalyzer.analyze(input);

        assertEquals(InvestmentAnalyzer.Verdict.CAUTION, result.verdict);
        assertFalse(result.hasAdequateEmergencyFund);
    }

    @Test
    public void testSafe_allConditionsMet() {
        InvestmentAnalyzer.AnalysisInput input = new InvestmentAnalyzer.AnalysisInput(
                10_000_000L,
                5_000_000L,
                0L,
                15_000_000L,  // adequate (3x expense)
                1_000_000L    // 20% of 5M free cashflow
        );

        InvestmentAnalyzer.AnalysisResult result = InvestmentAnalyzer.analyze(input);

        assertEquals(InvestmentAnalyzer.Verdict.SAFE, result.verdict);
        assertTrue(result.hasAdequateEmergencyFund);
        assertEquals(5_000_000L, result.freeCashflowIdr);
        assertTrue(result.ratioPercent.compareTo(new BigDecimal("30")) <= 0);
    }

    @Test
    public void testSafe_exactlyAt30Percent() {
        InvestmentAnalyzer.AnalysisInput input = new InvestmentAnalyzer.AnalysisInput(
                10_000_000L,
                5_000_000L,
                0L,
                15_000_000L,
                1_500_000L    // exactly 30% of 5M
        );

        InvestmentAnalyzer.AnalysisResult result = InvestmentAnalyzer.analyze(input);

        assertEquals(InvestmentAnalyzer.Verdict.SAFE, result.verdict);
        assertEquals(0, result.ratioPercent.compareTo(new BigDecimal("30.00")));
    }

    @Test
    public void testMaxSafeInvestCalculation() {
        InvestmentAnalyzer.AnalysisInput input = new InvestmentAnalyzer.AnalysisInput(
                10_000_000L,
                5_000_000L,
                0L,
                15_000_000L,
                500_000L
        );

        InvestmentAnalyzer.AnalysisResult result = InvestmentAnalyzer.analyze(input);

        // Max safe = 30% of 5M free cashflow = 1.5M
        assertEquals(1_500_000L, result.maxSafeInvestIdr);
    }

    @Test
    public void testIdealEmergencyFundCalculation() {
        InvestmentAnalyzer.AnalysisInput input = new InvestmentAnalyzer.AnalysisInput(
                10_000_000L,
                4_000_000L,
                0L,
                12_000_000L,
                1_000_000L
        );

        InvestmentAnalyzer.AnalysisResult result = InvestmentAnalyzer.analyze(input);

        // Ideal = 3x expense = 12M
        assertEquals(12_000_000L, result.idealEmergencyFundIdr);
        assertTrue(result.hasAdequateEmergencyFund);
    }

    @Test
    public void testWithDebt() {
        InvestmentAnalyzer.AnalysisInput input = new InvestmentAnalyzer.AnalysisInput(
                10_000_000L,
                4_000_000L,
                2_000_000L,   // 2M debt payment
                12_000_000L,
                1_000_000L
        );

        InvestmentAnalyzer.AnalysisResult result = InvestmentAnalyzer.analyze(input);

        // Free cashflow = 10M - 4M - 2M = 4M
        assertEquals(4_000_000L, result.freeCashflowIdr);
    }
}
