package com.cashcheck.models;

import java.io.Serializable;

/**
 * Model for user's cashflow data
 */
public class CashflowData implements Serializable {
    private double monthlyIncome;       // Pendapatan bulanan
    private double monthlyExpenses;     // Pengeluaran wajib
    private double monthlyDebt;         // Cicilan/utang bulanan
    private double emergencyFund;       // Dana darurat yang tersedia

    public CashflowData() {
    }

    public CashflowData(double monthlyIncome, double monthlyExpenses,
                        double monthlyDebt, double emergencyFund) {
        this.monthlyIncome = monthlyIncome;
        this.monthlyExpenses = monthlyExpenses;
        this.monthlyDebt = monthlyDebt;
        this.emergencyFund = emergencyFund;
    }

    // Getters and Setters
    public double getMonthlyIncome() {
        return monthlyIncome;
    }

    public void setMonthlyIncome(double monthlyIncome) {
        this.monthlyIncome = monthlyIncome;
    }

    public double getMonthlyExpenses() {
        return monthlyExpenses;
    }

    public void setMonthlyExpenses(double monthlyExpenses) {
        this.monthlyExpenses = monthlyExpenses;
    }

    public double getMonthlyDebt() {
        return monthlyDebt;
    }

    public void setMonthlyDebt(double monthlyDebt) {
        this.monthlyDebt = monthlyDebt;
    }

    public double getEmergencyFund() {
        return emergencyFund;
    }

    public void setEmergencyFund(double emergencyFund) {
        this.emergencyFund = emergencyFund;
    }

    /**
     * Calculate remaining cashflow after expenses and debt
     * sisa_cashflow = pendapatan - pengeluaran - cicilan
     */
    public double getFreeCashflow() {
        return monthlyIncome - monthlyExpenses - monthlyDebt;
    }

    /**
     * Calculate ideal emergency fund (3 months of expenses)
     * dana_darurat_ideal = pengeluaran × 3 bulan
     */
    public double getIdealEmergencyFund() {
        return monthlyExpenses * 3;
    }

    /**
     * Check if user has sufficient emergency fund
     */
    public boolean hasAdequateEmergencyFund() {
        return emergencyFund >= getIdealEmergencyFund();
    }

    /**
     * Get emergency fund coverage ratio (current / ideal)
     */
    public double getEmergencyFundRatio() {
        double ideal = getIdealEmergencyFund();
        if (ideal == 0) return 1.0;
        return emergencyFund / ideal;
    }

    /**
     * Calculate safe amount available for investment
     * This considers both free cashflow and emergency fund status
     */
    public double getSafeInvestmentAmount() {
        double freeCashflow = getFreeCashflow();

        // If no free cashflow, cannot invest
        if (freeCashflow <= 0) {
            return 0;
        }

        // If emergency fund is inadequate, recommend saving more
        if (!hasAdequateEmergencyFund()) {
            // Suggest investing max 20% of free cashflow if emergency fund is low
            return freeCashflow * 0.2;
        }

        // If emergency fund is adequate, can invest up to 30% of free cashflow safely
        return freeCashflow * 0.3;
    }
}
