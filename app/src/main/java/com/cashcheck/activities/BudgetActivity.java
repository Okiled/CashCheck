package com.cashcheck.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cashcheck.R;
import com.cashcheck.adapters.BudgetAdapter;
import com.cashcheck.firebase.FirebaseHelper;
import com.cashcheck.models.BudgetCategory;
import com.cashcheck.models.BudgetSummary;
import com.cashcheck.models.Transaction;
import com.cashcheck.ui.bottomsheet.EditBudgetBottomSheet;
import com.cashcheck.utils.MoneyParser;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BudgetActivity extends AppCompatActivity implements BudgetAdapter.OnBudgetClickListener {

    private static final String TAG = "BudgetActivity";

    private MaterialToolbar toolbar;
    private TextView tvTotalBudget, tvTotalSpent, tvRemaining;
    private ProgressBar progressOverall, progressLoading;
    private LinearLayout layoutEmpty;
    private MaterialButton btnGenerateBudget;
    private RecyclerView rvBudgets;

    private BudgetAdapter adapter;
    private FirebaseHelper firebaseHelper;
    private String currentMonthKey;
    private BudgetSummary budgetSummary;
    private Map<String, Long> recommendedBudgets = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget);

        firebaseHelper = FirebaseHelper.getInstance();
        currentMonthKey = getCurrentMonthKey();

        initViews();
        setupToolbar();
        setupRecyclerView();
        setupGenerateButton();
        loadData();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        tvTotalBudget = findViewById(R.id.tvTotalBudget);
        tvTotalSpent = findViewById(R.id.tvTotalSpent);
        tvRemaining = findViewById(R.id.tvRemaining);
        progressOverall = findViewById(R.id.progressOverall);
        progressLoading = findViewById(R.id.progressLoading);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        btnGenerateBudget = findViewById(R.id.btnGenerateBudget);
        rvBudgets = findViewById(R.id.rvBudgets);
    }

    private void setupToolbar() {
        toolbar.setNavigationOnClickListener(v -> finish());

        // Update title with month
        SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", new Locale("id"));
        toolbar.setTitle("Budget " + sdf.format(Calendar.getInstance().getTime()));
    }

    private void setupRecyclerView() {
        adapter = new BudgetAdapter(this);
        rvBudgets.setLayoutManager(new LinearLayoutManager(this));
        rvBudgets.setAdapter(adapter);
    }

    private void setupGenerateButton() {
        btnGenerateBudget.setOnClickListener(v -> generateRecommendedBudgets());
    }

    private String getCurrentMonthKey() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM", Locale.US);
        return sdf.format(Calendar.getInstance().getTime());
    }

    private void loadData() {
        showLoading(true);

        // First load recommended budgets from past 3 months
        firebaseHelper.loadExpensesForPastMonths(3, new FirebaseHelper.OnTransactionsLoadListener() {
            @Override
            public void onSuccess(List<Transaction> transactions) {
                calculateRecommendedBudgets(transactions);
                loadBudgetsAndExpenses();
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Error loading past expenses: " + error);
                loadBudgetsAndExpenses();
            }
        });
    }

    private void calculateRecommendedBudgets(List<Transaction> transactions) {
        // Group expenses by category and calculate median
        Map<String, List<Long>> categoryAmounts = new HashMap<>();

        for (Transaction t : transactions) {
            if (t.getType() == Transaction.Type.EXPENSE && t.getCategory() != null) {
                String catId = t.getCategory().name();
                if (!categoryAmounts.containsKey(catId)) {
                    categoryAmounts.put(catId, new ArrayList<>());
                }
                categoryAmounts.get(catId).add((long) t.getAmount());
            }
        }

        // Calculate median + 10% buffer for each category
        for (Map.Entry<String, List<Long>> entry : categoryAmounts.entrySet()) {
            List<Long> amounts = entry.getValue();
            if (amounts.isEmpty()) continue;

            // Sum per category (simplified - could be per month median)
            long total = 0;
            for (Long amt : amounts) {
                total += amt;
            }
            long avg = total / 3; // Average over 3 months
            long recommended = (long) (avg * 1.1); // +10% buffer
            recommendedBudgets.put(entry.getKey(), recommended);
        }
    }

    private void loadBudgetsAndExpenses() {
        // Load saved budgets
        firebaseHelper.loadBudgets(currentMonthKey, new FirebaseHelper.OnBudgetLoadListener() {
            @Override
            public void onSuccess(List<BudgetCategory> budgets) {
                // Load current month expenses
                firebaseHelper.loadExpensesForMonth(currentMonthKey,
                        new FirebaseHelper.OnTransactionsLoadListener() {
                            @Override
                            public void onSuccess(List<Transaction> transactions) {
                                processBudgetData(budgets, transactions);
                            }

                            @Override
                            public void onError(String error) {
                                showLoading(false);
                                showError("Gagal memuat pengeluaran: " + error);
                            }
                        });
            }

            @Override
            public void onError(String error) {
                showLoading(false);
                showError("Gagal memuat budget: " + error);
            }
        });
    }

    private void processBudgetData(List<BudgetCategory> budgets, List<Transaction> transactions) {
        // Calculate spent per category from transactions
        Map<String, Long> spentByCategory = new HashMap<>();
        for (Transaction t : transactions) {
            if (t.getType() == Transaction.Type.EXPENSE && t.getCategory() != null) {
                String catId = t.getCategory().name();
                long current = spentByCategory.getOrDefault(catId, 0L);
                spentByCategory.put(catId, current + (long) t.getAmount());
            }
        }

        // Update budget categories with spent amounts and display names
        for (BudgetCategory budget : budgets) {
            String catId = budget.getCategoryId();
            budget.setSpentIdr(spentByCategory.getOrDefault(catId, 0L));

            // Set display name
            try {
                Transaction.Category cat = Transaction.Category.valueOf(catId);
                budget.setCategoryDisplayName(cat.getDisplayName());
            } catch (Exception e) {
                budget.setCategoryDisplayName(catId);
            }
        }

        // Create summary
        budgetSummary = new BudgetSummary(currentMonthKey);
        budgetSummary.setCategories(budgets);
        budgetSummary.computeTotals();

        showLoading(false);
        updateUI();
    }

    private void updateUI() {
        if (budgetSummary == null || budgetSummary.isEmpty()) {
            showEmptyState(true);
            updateSummaryCard(0, 0, 0);
        } else {
            showEmptyState(false);
            updateSummaryCard(
                    budgetSummary.getTotalBudgetIdr(),
                    budgetSummary.getTotalSpentIdr(),
                    budgetSummary.getRemainingIdr()
            );
            adapter.setBudgets(budgetSummary.getCategories());
        }
    }

    private void updateSummaryCard(long totalBudget, long totalSpent, long remaining) {
        tvTotalBudget.setText(MoneyParser.formatIdr(totalBudget));
        tvTotalSpent.setText(MoneyParser.formatIdr(totalSpent));
        tvRemaining.setText(MoneyParser.formatIdr(remaining));

        int percent = totalBudget > 0 ? (int) ((totalSpent * 100) / totalBudget) : 0;
        progressOverall.setProgress(Math.min(percent, 100));
    }

    private void showLoading(boolean show) {
        progressLoading.setVisibility(show ? View.VISIBLE : View.GONE);
        rvBudgets.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    private void showEmptyState(boolean show) {
        layoutEmpty.setVisibility(show ? View.VISIBLE : View.GONE);
        rvBudgets.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    private void generateRecommendedBudgets() {
        if (recommendedBudgets.isEmpty()) {
            showError("Tidak ada data transaksi untuk membuat rekomendasi");
            return;
        }

        btnGenerateBudget.setEnabled(false);
        btnGenerateBudget.setText("Membuat...");

        List<BudgetCategory> newBudgets = new ArrayList<>();
        for (Map.Entry<String, Long> entry : recommendedBudgets.entrySet()) {
            BudgetCategory budget = new BudgetCategory(entry.getKey(), entry.getValue());
            try {
                Transaction.Category cat = Transaction.Category.valueOf(entry.getKey());
                budget.setCategoryDisplayName(cat.getDisplayName());
            } catch (Exception e) {
                budget.setCategoryDisplayName(entry.getKey());
            }
            newBudgets.add(budget);
        }

        firebaseHelper.saveBudgets(currentMonthKey, newBudgets,
                new FirebaseHelper.OnBudgetSaveListener() {
                    @Override
                    public void onSuccess() {
                        btnGenerateBudget.setEnabled(true);
                        btnGenerateBudget.setText("Buat Budget Otomatis");
                        showSnackbar("Budget berhasil dibuat");
                        loadData(); // Reload
                    }

                    @Override
                    public void onError(String error) {
                        btnGenerateBudget.setEnabled(true);
                        btnGenerateBudget.setText("Buat Budget Otomatis");
                        showError("Gagal membuat budget: " + error);
                    }
                });
    }

    @Override
    public void onEditClick(BudgetCategory budget, int position) {
        long recommended = recommendedBudgets.getOrDefault(budget.getCategoryId(), 0L);

        EditBudgetBottomSheet sheet = EditBudgetBottomSheet.newInstance(
                budget.getCategoryId(),
                budget.getCategoryDisplayName(),
                budget.getLimitIdr(),
                recommended,
                currentMonthKey,
                budget.isRollover()
        );

        sheet.setOnBudgetSavedListener(savedBudget -> {
            loadData(); // Reload after save
        });

        sheet.show(getSupportFragmentManager(), EditBudgetBottomSheet.TAG);
    }

    private void showError(String message) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_SHORT).show();
    }

    private void showSnackbar(String message) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_SHORT).show();
    }
}
