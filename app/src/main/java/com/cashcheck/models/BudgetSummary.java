package com.cashcheck.models;

import java.util.ArrayList;
import java.util.List;

/**
 * Computed summary of budget for a month.
 */
public class BudgetSummary {

    private String monthKey;
    private long totalBudgetIdr;
    private long totalSpentIdr;
    private List<BudgetCategory> categories;

    public BudgetSummary() {
        this.categories = new ArrayList<>();
    }

    public BudgetSummary(String monthKey) {
        this.monthKey = monthKey;
        this.categories = new ArrayList<>();
    }

    public String getMonthKey() {
        return monthKey;
    }

    public void setMonthKey(String monthKey) {
        this.monthKey = monthKey;
    }

    public long getTotalBudgetIdr() {
        return totalBudgetIdr;
    }

    public void setTotalBudgetIdr(long totalBudgetIdr) {
        this.totalBudgetIdr = totalBudgetIdr;
    }

    public long getTotalSpentIdr() {
        return totalSpentIdr;
    }

    public void setTotalSpentIdr(long totalSpentIdr) {
        this.totalSpentIdr = totalSpentIdr;
    }

    public long getRemainingIdr() {
        return totalBudgetIdr - totalSpentIdr;
    }

    public int getOverallProgressPercent() {
        if (totalBudgetIdr <= 0) return 0;
        return (int) ((totalSpentIdr * 100) / totalBudgetIdr);
    }

    public List<BudgetCategory> getCategories() {
        return categories;
    }

    public void setCategories(List<BudgetCategory> categories) {
        this.categories = categories;
    }

    public void addCategory(BudgetCategory category) {
        this.categories.add(category);
    }

    public boolean isEmpty() {
        return categories == null || categories.isEmpty();
    }

    public void computeTotals() {
        totalBudgetIdr = 0;
        totalSpentIdr = 0;
        for (BudgetCategory cat : categories) {
            totalBudgetIdr += cat.getLimitIdr();
            totalSpentIdr += cat.getSpentIdr();
        }
    }
}
