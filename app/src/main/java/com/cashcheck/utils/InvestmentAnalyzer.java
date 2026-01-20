package com.cashcheck.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Pure logic for investment analysis.
 * No Android dependencies - testable.
 * All money calculations use BigDecimal for precision.
 */
public class InvestmentAnalyzer {

    public enum Verdict {
        SAFE,       // ratio <= 30% AND adequate emergency fund
        CAUTION,    // 30% < ratio <= 50% OR inadequate emergency fund
        DANGER      // ratio > 50% OR no emergency fund OR negative cashflow
    }

    public static class AnalysisInput {
        public final long incomeIdr;
        public final long expenseIdr;
        public final long debtIdr;
        public final long emergencyFundIdr;
        public final long investCostIdr;

        public AnalysisInput(long incomeIdr, long expenseIdr, long debtIdr,
                             long emergencyFundIdr, long investCostIdr) {
            this.incomeIdr = incomeIdr;
            this.expenseIdr = expenseIdr;
            this.debtIdr = debtIdr;
            this.emergencyFundIdr = emergencyFundIdr;
            this.investCostIdr = investCostIdr;
        }
    }

    public static class AnalysisResult {
        public final Verdict verdict;
        public final long freeCashflowIdr;
        public final BigDecimal ratioPercent;
        public final long idealEmergencyFundIdr;
        public final boolean hasAdequateEmergencyFund;
        public final long maxSafeInvestIdr;
        public final String recommendation;

        public AnalysisResult(Verdict verdict, long freeCashflowIdr, BigDecimal ratioPercent,
                              long idealEmergencyFundIdr, boolean hasAdequateEmergencyFund,
                              long maxSafeInvestIdr, String recommendation) {
            this.verdict = verdict;
            this.freeCashflowIdr = freeCashflowIdr;
            this.ratioPercent = ratioPercent;
            this.idealEmergencyFundIdr = idealEmergencyFundIdr;
            this.hasAdequateEmergencyFund = hasAdequateEmergencyFund;
            this.maxSafeInvestIdr = maxSafeInvestIdr;
            this.recommendation = recommendation;
        }
    }

    /**
     * Perform investment analysis.
     */
    public static AnalysisResult analyze(AnalysisInput input) {
        // Calculate free cashflow
        long freeCashflow = input.incomeIdr - input.expenseIdr - input.debtIdr;

        // Calculate ideal emergency fund (3 months of expenses)
        long idealEmergencyFund = input.expenseIdr * 3;

        // Check emergency fund adequacy
        boolean hasAdequateEmergencyFund = input.emergencyFundIdr >= idealEmergencyFund;

        // Calculate investment ratio (avoid divide by zero)
        BigDecimal ratioPercent;
        if (freeCashflow <= 0) {
            ratioPercent = new BigDecimal("100.00");
        } else {
            BigDecimal investCost = BigDecimal.valueOf(input.investCostIdr);
            BigDecimal freeCashflowBD = BigDecimal.valueOf(freeCashflow);
            ratioPercent = investCost
                    .multiply(new BigDecimal("100"))
                    .divide(freeCashflowBD, 2, RoundingMode.HALF_UP);
        }

        // Calculate max safe investment (30% of free cashflow)
        long maxSafeInvest = freeCashflow > 0 ? (long) (freeCashflow * 0.30) : 0;

        // Determine verdict
        Verdict verdict = determineVerdict(freeCashflow, input.emergencyFundIdr,
                hasAdequateEmergencyFund, ratioPercent);

        // Generate recommendation
        String recommendation = generateRecommendation(verdict, freeCashflow,
                input.investCostIdr, ratioPercent, hasAdequateEmergencyFund,
                idealEmergencyFund, input.emergencyFundIdr, maxSafeInvest);

        return new AnalysisResult(verdict, freeCashflow, ratioPercent,
                idealEmergencyFund, hasAdequateEmergencyFund, maxSafeInvest, recommendation);
    }

    private static Verdict determineVerdict(long freeCashflow, long emergencyFund,
                                            boolean hasAdequateEmergencyFund, BigDecimal ratioPercent) {
        // DANGER conditions
        if (freeCashflow <= 0) {
            return Verdict.DANGER;
        }
        if (emergencyFund <= 0) {
            return Verdict.DANGER;
        }
        if (ratioPercent.compareTo(new BigDecimal("50")) > 0) {
            return Verdict.DANGER;
        }

        // CAUTION conditions
        if (ratioPercent.compareTo(new BigDecimal("30")) > 0) {
            return Verdict.CAUTION;
        }
        if (!hasAdequateEmergencyFund) {
            return Verdict.CAUTION;
        }

        // SAFE - all conditions met
        return Verdict.SAFE;
    }

    private static String generateRecommendation(Verdict verdict, long freeCashflow,
                                                  long investCost, BigDecimal ratioPercent,
                                                  boolean hasAdequateEmergencyFund,
                                                  long idealEmergencyFund, long currentEmergencyFund,
                                                  long maxSafeInvest) {
        switch (verdict) {
            case SAFE:
                return String.format(
                        "Mantap! Kamu bisa investasi %s dengan aman. " +
                                "Dana darurat sudah terpenuhi dan rasio investasi wajar (%s%%).",
                        MoneyParser.formatIdr(investCost),
                        ratioPercent.toPlainString()
                );

            case CAUTION:
                if (!hasAdequateEmergencyFund) {
                    long gap = idealEmergencyFund - currentEmergencyFund;
                    return String.format(
                            "Dana darurat kamu masih kurang %s dari ideal. " +
                                    "Pertimbangkan untuk sisihkan dana darurat dulu. " +
                                    "Maksimal investasi aman: %s.",
                            MoneyParser.formatIdr(gap),
                            MoneyParser.formatIdr(maxSafeInvest)
                    );
                } else {
                    return String.format(
                            "Rasio investasi %s%% cukup tinggi. " +
                                    "Sebaiknya investasi maksimal %s (30%% dari sisa cashflow).",
                            ratioPercent.toPlainString(),
                            MoneyParser.formatIdr(maxSafeInvest)
                    );
                }

            case DANGER:
                if (freeCashflow <= 0) {
                    return "Cashflow kamu negatif! Fokus dulu untuk menyeimbangkan " +
                            "pemasukan dan pengeluaran sebelum investasi.";
                } else if (currentEmergencyFund <= 0) {
                    return String.format(
                            "Kamu belum punya dana darurat. Prioritaskan menyisihkan " +
                                    "%s (3 bulan pengeluaran) sebelum mulai investasi.",
                            MoneyParser.formatIdr(idealEmergencyFund)
                    );
                } else {
                    return String.format(
                            "Investasi %s terlalu besar (%s%% dari sisa cashflow). " +
                                    "Maksimal yang aman: %s.",
                            MoneyParser.formatIdr(investCost),
                            ratioPercent.toPlainString(),
                            MoneyParser.formatIdr(maxSafeInvest)
                    );
                }

            default:
                return "Analisis selesai.";
        }
    }
}
