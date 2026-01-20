package com.cashcheck.utils;

import com.cashcheck.models.CashflowData;
import com.cashcheck.models.Transaction;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class CashflowCalculatorTest {

    @Test
    public void buildCashflowDataFromTransactions_nullList_defaultsToZero() {
        CashflowData data = CashflowCalculator.buildCashflowDataFromTransactions(null);
        assertEquals(0d, data.getMonthlyIncome(), 0.0001);
        assertEquals(0d, data.getMonthlyExpenses(), 0.0001);
        assertEquals(0d, data.getMonthlyDebt(), 0.0001);
        assertEquals(0d, data.getFreeCashflow(), 0.0001);
    }

    @Test
    public void buildCashflowDataFromTransactions_splitsDebtAndExpenses() {
        Transaction income = new Transaction("Salary", 10_000, Transaction.Type.INCOME, Transaction.Category.SALARY);
        Transaction expense = new Transaction("Food", 3_000, Transaction.Type.EXPENSE, Transaction.Category.FOOD);
        Transaction debt = new Transaction("Pay", 2_000, Transaction.Type.EXPENSE, Transaction.Category.DEBT_PAYMENT);

        CashflowData data = CashflowCalculator.buildCashflowDataFromTransactions(Arrays.asList(income, expense, debt));

        assertEquals(10_000d, data.getMonthlyIncome(), 0.0001);
        assertEquals(3_000d, data.getMonthlyExpenses(), 0.0001);
        assertEquals(2_000d, data.getMonthlyDebt(), 0.0001);
        assertEquals(5_000d, data.getFreeCashflow(), 0.0001);
    }

    @Test
    public void buildCashflowDataFromTransactions_emptyList_defaultsToZero() {
        CashflowData data = CashflowCalculator.buildCashflowDataFromTransactions(Collections.emptyList());
        assertEquals(0d, data.getFreeCashflow(), 0.0001);
    }

    @Test
    public void computeCurrentBalance_appliesOnlyAfterBaseline() {
        Transaction oldIncome = new Transaction("Old", 1000, Transaction.Type.INCOME, Transaction.Category.SALARY);
        oldIncome.setTimestamp(100);

        Transaction newExpense = new Transaction("New", 200, Transaction.Type.EXPENSE, Transaction.Category.FOOD);
        newExpense.setTimestamp(200);

        double balance = CashflowCalculator.computeCurrentBalance(50_000, 150, Arrays.asList(oldIncome, newExpense));
        assertEquals(49_800d, balance, 0.0001);
    }
}
