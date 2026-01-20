package com.cashcheck.firebase;

import android.util.Log;

import androidx.annotation.NonNull;

import com.cashcheck.models.BudgetCategory;
import com.cashcheck.models.CashflowData;
import com.cashcheck.models.InvestmentAnalysis;
import com.cashcheck.models.InvestmentHistoryRecord;
import com.cashcheck.models.Transaction;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Helper class for Firebase Realtime Database operations
 */
public class FirebaseHelper {

    private static final String TAG = "FirebaseHelper";

    private static final String REF_USERS = "users";
    private static final String REF_CASHFLOW = "cashflow";
    private static final String REF_HISTORY = "investment_history";
    private static final String REF_TRANSACTIONS = "transactions";
    private static final String REF_BUDGETS = "budgets";

    private static FirebaseHelper instance;
    private FirebaseDatabase database;
    private FirebaseAuth auth;
    private DatabaseReference usersRef;
    private boolean isInitialized = false;

    // Callbacks
    public interface OnCashflowSaveListener {
        void onSuccess();

        void onError(String error);
    }

    public interface OnCashflowLoadListener {
        void onSuccess(CashflowData data);

        void onError(String error);
    }

    public interface OnHistoryLoadListener {
        void onSuccess(List<InvestmentHistoryRecord> records);

        void onError(String error);
    }

    public interface OnHistorySaveListener {
        void onSuccess();
        void onError(String error);
    }

    public interface OnAuthListener {
        void onSuccess(String userId);

        void onError(String error);
    }

    public interface OnTransactionListener {
        void onSuccess();

        void onError(String error);
    }

    public interface OnTransactionsLoadListener {
        void onSuccess(List<Transaction> transactions);

        void onError(String error);
    }

    public interface OnTransactionSummaryListener {
        void onSuccess(double totalIncome, double totalExpense, int count);

        void onError(String error);
    }

    public interface OnBudgetLoadListener {
        void onSuccess(List<BudgetCategory> budgets);
        void onError(String error);
    }

    public interface OnBudgetSaveListener {
        void onSuccess();
        void onError(String error);
    }

    private FirebaseHelper() {
        try {
            database = FirebaseDatabase.getInstance();
            auth = FirebaseAuth.getInstance();
            usersRef = database.getReference(REF_USERS);
            isInitialized = true;
            Log.d(TAG, "Firebase initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Firebase initialization failed: " + e.getMessage());
            isInitialized = false;
        }
    }

    public static synchronized FirebaseHelper getInstance() {
        if (instance == null) {
            instance = new FirebaseHelper();
        }
        return instance;
    }

    public boolean isAvailable() {
        return isInitialized && database != null && auth != null;
    }

    public boolean isInitialized() {
        return isInitialized;
    }

    public String getCurrentUserId() {
        if (!isInitialized || auth == null)
            return null;
        FirebaseUser user = auth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    public boolean isAuthenticated() {
        return getCurrentUserId() != null;
    }

    public void signInAnonymously(OnAuthListener listener) {
        if (!isInitialized) {
            listener.onError("Firebase not initialized");
            return;
        }

        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser != null) {
            listener.onSuccess(currentUser.getUid());
            return;
        }

        auth.signInAnonymously()
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user != null) {
                        listener.onSuccess(user.getUid());
                    } else {
                        listener.onError("User is null");
                    }
                })
                .addOnFailureListener(e -> listener.onError(e.getMessage()));
    }

    // ==================== TRANSACTION METHODS ====================

    public void saveTransaction(Transaction transaction, OnTransactionListener listener) {
        if (!isInitialized) {
            listener.onError("Firebase not initialized");
            return;
        }

        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    saveTransaction(transaction, listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        String transactionId = transaction.getId();
        if (transactionId == null || transactionId.isEmpty()) {
            transactionId = usersRef.child(userId).child(REF_TRANSACTIONS).push().getKey();
            transaction.setId(transactionId);
        }

        Map<String, Object> map = new HashMap<>();
        map.put("id", transaction.getId());
        map.put("description", transaction.getDescription());
        map.put("amount", transaction.getAmount());
        map.put("type", transaction.getType().name());
        map.put("category", transaction.getCategory().name());
        map.put("timestamp", transaction.getTimestamp());
        map.put("notes", transaction.getNotes());

        usersRef.child(userId).child(REF_TRANSACTIONS).child(transactionId)
                .setValue(map)
                .addOnSuccessListener(aVoid -> listener.onSuccess())
                .addOnFailureListener(e -> listener.onError(e.getMessage()));
    }

    public void deleteTransaction(String transactionId, OnTransactionListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    deleteTransaction(transactionId, listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        usersRef.child(userId).child(REF_TRANSACTIONS).child(transactionId)
                .removeValue()
                .addOnSuccessListener(aVoid -> listener.onSuccess())
                .addOnFailureListener(e -> listener.onError(e.getMessage()));
    }

    public void loadTransactionsForDays(int days, OnTransactionsLoadListener listener) {
        Calendar calendar = Calendar.getInstance();
        long endDate = calendar.getTimeInMillis();

        calendar.add(Calendar.DAY_OF_YEAR, -days);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        long startDate = calendar.getTimeInMillis();

        loadTransactions(startDate, endDate, listener);
    }

    public void loadTransactionsForCurrentMonth(OnTransactionsLoadListener listener) {
        Calendar calendar = Calendar.getInstance();
        long endDate = calendar.getTimeInMillis();

        calendar.set(Calendar.DAY_OF_MONTH, 1);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        long startDate = calendar.getTimeInMillis();

        loadTransactions(startDate, endDate, listener);
    }

    public void loadTransactionsSince(long startDate, OnTransactionsLoadListener listener) {
        long endDate = System.currentTimeMillis();
        loadTransactions(startDate, endDate, listener);
    }

    public void loadTransactions(long startDate, long endDate, OnTransactionsLoadListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    loadTransactions(startDate, endDate, listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        Query query = usersRef.child(userId).child(REF_TRANSACTIONS)
                .orderByChild("timestamp")
                .startAt(startDate)
                .endAt(endDate);

        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Transaction> transactions = new ArrayList<>();

                for (DataSnapshot child : snapshot.getChildren()) {
                    Transaction t = parseTransaction(child);
                    if (t != null)
                        transactions.add(t);
                }

                transactions.sort((t1, t2) -> Long.compare(t2.getTimestamp(), t1.getTimestamp()));
                listener.onSuccess(transactions);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError(error.getMessage());
            }
        });
    }

    public void loadAllTransactions(OnTransactionsLoadListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    loadAllTransactions(listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        Query query = usersRef.child(userId).child(REF_TRANSACTIONS)
                .orderByChild("timestamp");

        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Transaction> transactions = new ArrayList<>();

                for (DataSnapshot child : snapshot.getChildren()) {
                    Transaction t = parseTransaction(child);
                    if (t != null)
                        transactions.add(t);
                }

                transactions.sort((t1, t2) -> Long.compare(t2.getTimestamp(), t1.getTimestamp()));
                listener.onSuccess(transactions);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError(error.getMessage());
            }
        });
    }

    private Transaction parseTransaction(DataSnapshot snapshot) {
        try {
            Transaction t = new Transaction();
            t.setId(snapshot.getKey());
            t.setDescription(snapshot.child("description").getValue(String.class));

            Double amount = snapshot.child("amount").getValue(Double.class);
            t.setAmount(amount != null ? amount : 0);

            String typeStr = snapshot.child("type").getValue(String.class);
            if (typeStr != null)
                t.setType(Transaction.Type.valueOf(typeStr));

            String catStr = snapshot.child("category").getValue(String.class);
            if (catStr != null)
                t.setCategory(Transaction.Category.valueOf(catStr));

            Long timestamp = snapshot.child("timestamp").getValue(Long.class);
            t.setTimestamp(timestamp != null ? timestamp : 0);

            t.setNotes(snapshot.child("notes").getValue(String.class));
            return t;
        } catch (Exception e) {
            Log.e(TAG, "Error parsing transaction", e);
            return null;
        }
    }

    public void getTransactionSummary(int days, OnTransactionSummaryListener listener) {
        loadTransactionsForDays(days, new OnTransactionsLoadListener() {
            @Override
            public void onSuccess(List<Transaction> transactions) {
                double income = 0, expense = 0;
                for (Transaction t : transactions) {
                    if (t.isIncome())
                        income += t.getAmount();
                    else
                        expense += t.getAmount();
                }
                listener.onSuccess(income, expense, transactions.size());
            }

            @Override
            public void onError(String error) {
                listener.onError(error);
            }
        });
    }

    // ==================== CASHFLOW METHODS ====================

    public void saveCashflowData(CashflowData data, OnCashflowSaveListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    saveCashflowData(data, listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        Map<String, Object> map = new HashMap<>();
        map.put("monthlyIncome", data.getMonthlyIncome());
        map.put("monthlyExpenses", data.getMonthlyExpenses());
        map.put("monthlyDebt", data.getMonthlyDebt());
        map.put("emergencyFund", data.getEmergencyFund());
        map.put("updatedAt", System.currentTimeMillis());

        usersRef.child(userId).child(REF_CASHFLOW)
                .setValue(map)
                .addOnSuccessListener(aVoid -> listener.onSuccess())
                .addOnFailureListener(e -> listener.onError(e.getMessage()));
    }

    public void loadCashflowData(OnCashflowLoadListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    loadCashflowData(listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        usersRef.child(userId).child(REF_CASHFLOW)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            Double income = snapshot.child("monthlyIncome").getValue(Double.class);
                            Double expenses = snapshot.child("monthlyExpenses").getValue(Double.class);
                            Double debt = snapshot.child("monthlyDebt").getValue(Double.class);
                            Double emergency = snapshot.child("emergencyFund").getValue(Double.class);

                            CashflowData data = new CashflowData(
                                    income != null ? income : 0,
                                    expenses != null ? expenses : 0,
                                    debt != null ? debt : 0,
                                    emergency != null ? emergency : 0);
                            listener.onSuccess(data);
                        } else {
                            listener.onError("No data found");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        listener.onError(error.getMessage());
                    }
                });
    }

    public interface OnCurrentBalanceListener {
        void onSuccess(double balance, long setAtMs);

        void onError(String error);
    }

    public void saveCurrentBalance(double balance, OnTransactionListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    saveCurrentBalance(balance, listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        Map<String, Object> map = new HashMap<>();
        map.put("currentBalance", balance);
        map.put("currentBalanceSetAt", System.currentTimeMillis());

        usersRef.child(userId).child(REF_CASHFLOW)
                .updateChildren(map)
                .addOnSuccessListener(aVoid -> listener.onSuccess())
                .addOnFailureListener(e -> listener.onError(e.getMessage()));
    }

    public void loadCurrentBalance(OnCurrentBalanceListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    loadCurrentBalance(listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        usersRef.child(userId).child(REF_CASHFLOW)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Double balance = snapshot.child("currentBalance").getValue(Double.class);
                        Long setAt = snapshot.child("currentBalanceSetAt").getValue(Long.class);

                        if (balance == null || setAt == null) {
                            listener.onError("No current balance set");
                            return;
                        }

                        listener.onSuccess(balance, setAt);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        listener.onError(error.getMessage());
                    }
                });
    }

    // ==================== INVESTMENT HISTORY ====================

    public void saveInvestmentHistoryRecord(InvestmentHistoryRecord record, OnHistorySaveListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    saveInvestmentHistoryRecord(record, listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        String historyId = usersRef.child(userId).child(REF_HISTORY).push().getKey();
        record.setId(historyId);

        Map<String, Object> map = new HashMap<>();
        map.put("id", record.getId());
        map.put("assetPair", record.getAssetPair());
        map.put("baseSymbol", record.getBaseSymbol());
        map.put("displayName", record.getDisplayName());
        map.put("investAmountUsdt", record.getInvestAmountUsdt());
        map.put("priceUsdt", record.getPriceUsdt());
        map.put("usdIdrRate", record.getUsdIdrRate());
        map.put("approxIdr", record.getApproxIdr());
        map.put("incomeIdr", record.getIncomeIdr());
        map.put("expenseIdr", record.getExpenseIdr());
        map.put("debtIdr", record.getDebtIdr());
        map.put("emergencyFundIdr", record.getEmergencyFundIdr());
        map.put("freeCashflowIdr", record.getFreeCashflowIdr());
        map.put("verdict", record.getVerdict());
        map.put("ratioPercent", record.getRatioPercent());
        map.put("recommendation", record.getRecommendation());
        map.put("createdAt", com.google.firebase.database.ServerValue.TIMESTAMP);
        map.put("schemaVersion", InvestmentHistoryRecord.SCHEMA_VERSION);

        usersRef.child(userId).child(REF_HISTORY).child(historyId)
                .setValue(map)
                .addOnSuccessListener(aVoid -> listener.onSuccess())
                .addOnFailureListener(e -> listener.onError(e.getMessage()));
    }

    public void saveInvestmentHistory(InvestmentAnalysis analysis, OnCashflowSaveListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    saveInvestmentHistory(analysis, listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        String historyId = usersRef.child(userId).child(REF_HISTORY).push().getKey();

        Map<String, Object> map = new HashMap<>();
        map.put("assetId", analysis.getSelectedAsset().getId());
        map.put("assetName", analysis.getSelectedAsset().getName());
        map.put("assetSymbol", analysis.getSelectedAsset().getSymbol());
        map.put("assetType", analysis.getSelectedAsset().getType().name());
        map.put("assetPrice", analysis.getSelectedAsset().getPrice());
        map.put("purchaseQuantity", analysis.getPurchaseQuantity());
        map.put("totalCost", analysis.getTotalInvestmentCost());
        map.put("verdict", analysis.getVerdict().name());
        map.put("investmentRatio", analysis.getInvestmentRatio());
        map.put("timestamp", System.currentTimeMillis());

        usersRef.child(userId).child(REF_HISTORY).child(historyId)
                .setValue(map)
                .addOnSuccessListener(aVoid -> listener.onSuccess())
                .addOnFailureListener(e -> listener.onError(e.getMessage()));
    }

    public void loadInvestmentHistory(OnHistoryLoadListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    loadInvestmentHistory(listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        usersRef.child(userId).child(REF_HISTORY)
                .orderByChild("createdAt")
                .limitToLast(50)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        List<InvestmentHistoryRecord> records = new ArrayList<>();

                        for (DataSnapshot child : snapshot.getChildren()) {
                            InvestmentHistoryRecord record = parseHistoryRecord(child);
                            if (record != null) {
                                records.add(record);
                            }
                        }
                        // Sort descending by createdAt
                        records.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                        listener.onSuccess(records);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        listener.onError(error.getMessage());
                    }
                });
    }

    private InvestmentHistoryRecord parseHistoryRecord(DataSnapshot snapshot) {
        try {
            InvestmentHistoryRecord record = new InvestmentHistoryRecord();
            record.setId(snapshot.getKey());
            record.setAssetPair(snapshot.child("assetPair").getValue(String.class));
            record.setBaseSymbol(snapshot.child("baseSymbol").getValue(String.class));
            record.setDisplayName(snapshot.child("displayName").getValue(String.class));
            record.setInvestAmountUsdt(snapshot.child("investAmountUsdt").getValue(String.class));
            record.setPriceUsdt(snapshot.child("priceUsdt").getValue(String.class));
            record.setUsdIdrRate(snapshot.child("usdIdrRate").getValue(String.class));
            
            Long approxIdr = snapshot.child("approxIdr").getValue(Long.class);
            record.setApproxIdr(approxIdr != null ? approxIdr : 0);
            
            Long incomeIdr = snapshot.child("incomeIdr").getValue(Long.class);
            record.setIncomeIdr(incomeIdr != null ? incomeIdr : 0);
            
            Long expenseIdr = snapshot.child("expenseIdr").getValue(Long.class);
            record.setExpenseIdr(expenseIdr != null ? expenseIdr : 0);
            
            Long debtIdr = snapshot.child("debtIdr").getValue(Long.class);
            record.setDebtIdr(debtIdr != null ? debtIdr : 0);
            
            Long emergencyFundIdr = snapshot.child("emergencyFundIdr").getValue(Long.class);
            record.setEmergencyFundIdr(emergencyFundIdr != null ? emergencyFundIdr : 0);
            
            Long freeCashflowIdr = snapshot.child("freeCashflowIdr").getValue(Long.class);
            record.setFreeCashflowIdr(freeCashflowIdr != null ? freeCashflowIdr : 0);
            
            record.setVerdict(snapshot.child("verdict").getValue(String.class));
            record.setRatioPercent(snapshot.child("ratioPercent").getValue(String.class));
            record.setRecommendation(snapshot.child("recommendation").getValue(String.class));
            
            Long createdAt = snapshot.child("createdAt").getValue(Long.class);
            record.setCreatedAt(createdAt != null ? createdAt : 0);
            
            Integer schemaVersion = snapshot.child("schemaVersion").getValue(Integer.class);
            record.setSchemaVersion(schemaVersion != null ? schemaVersion : 1);
            
            return record;
        } catch (Exception e) {
            Log.e(TAG, "Error parsing history record", e);
            return null;
        }
    }

    // Legacy InvestmentRecord class kept for backward compatibility
    public static class InvestmentRecord {
        private String id, assetName, assetSymbol, verdict;
        private double totalCost;
        private long timestamp;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getAssetName() {
            return assetName;
        }

        public void setAssetName(String name) {
            this.assetName = name;
        }

        public String getAssetSymbol() {
            return assetSymbol;
        }

        public void setAssetSymbol(String s) {
            this.assetSymbol = s;
        }

        public double getTotalCost() {
            return totalCost;
        }

        public void setTotalCost(double c) {
            this.totalCost = c;
        }

        public String getVerdict() {
            return verdict;
        }

        public void setVerdict(String v) {
            this.verdict = v;
        }

        public long getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(long t) {
            this.timestamp = t;
        }
    }

    // ==================== DELETE ALL DATA ====================

    /**
     * Delete all user data from Firebase (for reset)
     */
    public void deleteAllUserData(OnTransactionListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    deleteAllUserData(listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        usersRef.child(userId).removeValue()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "All user data deleted");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting data", e);
                    listener.onError(e.getMessage());
                });
    }

    // ==================== BUDGET METHODS ====================

    /**
     * Load budgets for a specific month.
     * Path: users/{uid}/budgets/{monthKey}/categories
     */
    public void loadBudgets(String monthKey, OnBudgetLoadListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    loadBudgets(monthKey, listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        usersRef.child(userId).child(REF_BUDGETS).child(monthKey).child("categories")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        List<BudgetCategory> budgets = new ArrayList<>();
                        for (DataSnapshot child : snapshot.getChildren()) {
                            BudgetCategory budget = parseBudgetCategory(child);
                            if (budget != null) {
                                budgets.add(budget);
                            }
                        }
                        listener.onSuccess(budgets);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        listener.onError(error.getMessage());
                    }
                });
    }

    private BudgetCategory parseBudgetCategory(DataSnapshot snapshot) {
        try {
            BudgetCategory budget = new BudgetCategory();
            budget.setCategoryId(snapshot.child("categoryId").getValue(String.class));
            
            Long limitIdr = snapshot.child("limitIdr").getValue(Long.class);
            budget.setLimitIdr(limitIdr != null ? limitIdr : 0);
            
            Boolean rollover = snapshot.child("rollover").getValue(Boolean.class);
            budget.setRollover(rollover != null && rollover);
            
            Long updatedAt = snapshot.child("updatedAt").getValue(Long.class);
            budget.setUpdatedAt(updatedAt != null ? updatedAt : 0);
            
            return budget;
        } catch (Exception e) {
            Log.e(TAG, "Error parsing budget category", e);
            return null;
        }
    }

    /**
     * Save a single budget category.
     */
    public void saveBudget(String monthKey, BudgetCategory budget, OnBudgetSaveListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    saveBudget(monthKey, budget, listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        Map<String, Object> map = new HashMap<>();
        map.put("categoryId", budget.getCategoryId());
        map.put("limitIdr", budget.getLimitIdr());
        map.put("rollover", budget.isRollover());
        map.put("updatedAt", com.google.firebase.database.ServerValue.TIMESTAMP);

        usersRef.child(userId).child(REF_BUDGETS).child(monthKey).child("categories")
                .child(budget.getCategoryId())
                .setValue(map)
                .addOnSuccessListener(aVoid -> listener.onSuccess())
                .addOnFailureListener(e -> listener.onError(e.getMessage()));
    }

    /**
     * Save multiple budget categories at once.
     */
    public void saveBudgets(String monthKey, List<BudgetCategory> budgets, OnBudgetSaveListener listener) {
        String userId = getCurrentUserId();
        if (userId == null) {
            signInAnonymously(new OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    saveBudgets(monthKey, budgets, listener);
                }

                @Override
                public void onError(String error) {
                    listener.onError(error);
                }
            });
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        for (BudgetCategory budget : budgets) {
            Map<String, Object> budgetMap = new HashMap<>();
            budgetMap.put("categoryId", budget.getCategoryId());
            budgetMap.put("limitIdr", budget.getLimitIdr());
            budgetMap.put("rollover", budget.isRollover());
            budgetMap.put("updatedAt", com.google.firebase.database.ServerValue.TIMESTAMP);
            updates.put(budget.getCategoryId(), budgetMap);
        }

        usersRef.child(userId).child(REF_BUDGETS).child(monthKey).child("categories")
                .updateChildren(updates)
                .addOnSuccessListener(aVoid -> listener.onSuccess())
                .addOnFailureListener(e -> listener.onError(e.getMessage()));
    }

    /**
     * Load expenses for a specific month (for budget calculation).
     * Returns transactions grouped by category with spent totals.
     */
    public void loadExpensesForMonth(String monthKey, OnTransactionsLoadListener listener) {
        // Parse monthKey (YYYY-MM) to get date range
        String[] parts = monthKey.split("-");
        if (parts.length != 2) {
            listener.onError("Invalid month key format");
            return;
        }

        int year = Integer.parseInt(parts[0]);
        int month = Integer.parseInt(parts[1]) - 1; // Calendar months are 0-based

        Calendar startCal = Calendar.getInstance();
        startCal.set(year, month, 1, 0, 0, 0);
        startCal.set(Calendar.MILLISECOND, 0);
        long startDate = startCal.getTimeInMillis();

        Calendar endCal = Calendar.getInstance();
        endCal.set(year, month, 1, 0, 0, 0);
        endCal.set(Calendar.MILLISECOND, 0);
        endCal.add(Calendar.MONTH, 1);
        long endDate = endCal.getTimeInMillis();

        loadTransactions(startDate, endDate, listener);
    }

    /**
     * Load expenses for the past N months (for recommended budget calculation).
     */
    public void loadExpensesForPastMonths(int numMonths, OnTransactionsLoadListener listener) {
        Calendar endCal = Calendar.getInstance();
        endCal.add(Calendar.MONTH, 1);
        endCal.set(Calendar.DAY_OF_MONTH, 1);
        endCal.set(Calendar.HOUR_OF_DAY, 0);
        endCal.set(Calendar.MINUTE, 0);
        endCal.set(Calendar.SECOND, 0);
        endCal.set(Calendar.MILLISECOND, 0);
        long endDate = endCal.getTimeInMillis();

        Calendar startCal = Calendar.getInstance();
        startCal.add(Calendar.MONTH, -numMonths);
        startCal.set(Calendar.DAY_OF_MONTH, 1);
        startCal.set(Calendar.HOUR_OF_DAY, 0);
        startCal.set(Calendar.MINUTE, 0);
        startCal.set(Calendar.SECOND, 0);
        startCal.set(Calendar.MILLISECOND, 0);
        long startDate = startCal.getTimeInMillis();

        loadTransactions(startDate, endDate, listener);
    }
}
