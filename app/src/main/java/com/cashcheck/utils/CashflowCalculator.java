package com.cashcheck.utils;

import com.cashcheck.models.CashflowData;
import com.cashcheck.models.Transaction;

import java.util.List;

/**
 * Pure cashflow aggregation helpers (no Android dependencies).
 */
public final class CashflowCalculator {

    private CashflowCalculator() {}

    public static CashflowData buildCashflowDataFromTransactions(List<Transaction> transactions) {
        double income = 0;
        double expenses = 0;
        double debt = 0;

        if (transactions != null) {
            for (Transaction t : transactions) {
                if (t == null) continue;

                if (t.isIncome()) {
                    income += t.getAmount();
                } else {
                    if (t.getCategory() == Transaction.Category.DEBT_PAYMENT) {
                        debt += t.getAmount();
                    } else {
                        expenses += t.getAmount();
                    }
                }
            }
        }

        // Emergency fund is not captured by transactions, keep conservative default.
        double emergencyFund = 0;

        return new CashflowData(income, expenses, debt, emergencyFund);
    }

    public static double computeCurrentBalance(double baselineBalance, long baselineSetAtMs, List<Transaction> transactions) {
        double delta = 0;

        if (transactions != null) {
            for (Transaction t : transactions) {
                if (t == null) continue;

                if (baselineSetAtMs > 0 && t.getTimestamp() < baselineSetAtMs) {
                    continue;
                }

                if (t.isIncome()) {
                    delta += t.getAmount();
                } else {
                    delta -= t.getAmount();
                }
            }
        }

        return baselineBalance + delta;
    }

    /**
     * For analysis that is based on "uang saat ini" (current balance).
     * We map it to freeCashflow to keep existing analysis logic.
     */
    public static CashflowData buildCashflowDataForCurrentBalance(double currentBalance) {
        double safe = Math.max(0, currentBalance);
        return new CashflowData(safe, 0, 0, safe);
    }
}
