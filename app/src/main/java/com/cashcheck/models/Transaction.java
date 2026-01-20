package com.cashcheck.models;

import java.io.Serializable;

public class Transaction implements Serializable {

    private String id;
    private String description;
    private double amount;
    private Type type;
    private Category category;
    private long timestamp;
    private String notes;

    public enum Type {
        INCOME,
        EXPENSE
    }

    public enum Category {
        SALARY("Gaji"),
        BONUS("Bonus"),
        INVESTMENT_RETURN("Hasil Investasi"),
        FREELANCE("Freelance"),
        OTHER_INCOME("Pemasukan Lain"),

        FOOD("Makanan"),
        TRANSPORT("Transportasi"),
        ENTERTAINMENT("Hiburan"),
        SHOPPING("Belanja"),
        BILLS("Tagihan"),
        HEALTH("Kesehatan"),
        EDUCATION("Pendidikan"),
        DEBT_PAYMENT("Cicilan/Utang"),
        OTHER_EXPENSE("Pengeluaran Lain");

        private final String displayName;

        Category(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public Transaction() {
        this.timestamp = System.currentTimeMillis();
    }

    public Transaction(String description, double amount, Type type, Category category) {
        this.description = description;
        this.amount = amount;
        this.type = type;
        this.category = category;
        this.timestamp = System.currentTimeMillis();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isIncome() {
        return type == Type.INCOME;
    }

    public String getCategoryDisplayName() {
        return category != null ? category.getDisplayName() : "";
    }

    public static Category[] getIncomeCategories() {
        return new Category[] {
                Category.SALARY,
                Category.BONUS,
                Category.INVESTMENT_RETURN,
                Category.FREELANCE,
                Category.OTHER_INCOME
        };
    }

    public static Category[] getExpenseCategories() {
        return new Category[] {
                Category.FOOD,
                Category.TRANSPORT,
                Category.ENTERTAINMENT,
                Category.SHOPPING,
                Category.BILLS,
                Category.HEALTH,
                Category.EDUCATION,
                Category.DEBT_PAYMENT,
                Category.OTHER_EXPENSE
        };
    }
}
