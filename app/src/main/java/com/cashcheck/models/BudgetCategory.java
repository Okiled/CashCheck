package com.cashcheck.models;

import java.io.Serializable;

/**
 * Budget limit per category for a specific month.
 * Path: users/{uid}/budgets/{monthKey}/categories/{categoryId}
 */
public class BudgetCategory implements Serializable {

    private String categoryId;
    private long limitIdr;
    private boolean rollover;
    private long updatedAt;

    // Computed fields (not stored in Firebase)
    private transient long spentIdr;
    private transient String categoryDisplayName;

    public BudgetCategory() {
    }

    public BudgetCategory(String categoryId, long limitIdr) {
        this.categoryId = categoryId;
        this.limitIdr = limitIdr;
        this.rollover = false;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    public long getLimitIdr() {
        return limitIdr;
    }

    public void setLimitIdr(long limitIdr) {
        this.limitIdr = limitIdr;
    }

    public boolean isRollover() {
        return rollover;
    }

    public void setRollover(boolean rollover) {
        this.rollover = rollover;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    // Computed getters/setters
    public long getSpentIdr() {
        return spentIdr;
    }

    public void setSpentIdr(long spentIdr) {
        this.spentIdr = spentIdr;
    }

    public String getCategoryDisplayName() {
        return categoryDisplayName;
    }

    public void setCategoryDisplayName(String categoryDisplayName) {
        this.categoryDisplayName = categoryDisplayName;
    }

    public long getRemainingIdr() {
        return limitIdr - spentIdr;
    }

    public int getProgressPercent() {
        if (limitIdr <= 0) return 0;
        return (int) ((spentIdr * 100) / limitIdr);
    }

    public BudgetStatus getStatus() {
        int percent = getProgressPercent();
        if (percent > 100) return BudgetStatus.DANGER;
        if (percent >= 70) return BudgetStatus.WARNING;
        return BudgetStatus.NORMAL;
    }

    public enum BudgetStatus {
        NORMAL,   // <70%
        WARNING,  // 70-100%
        DANGER    // >100%
    }
}
