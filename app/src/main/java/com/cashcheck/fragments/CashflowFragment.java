package com.cashcheck.fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cashcheck.R;
import com.cashcheck.adapters.TransactionAdapter;
import com.cashcheck.firebase.FirebaseHelper;
import com.cashcheck.models.Transaction;
import com.cashcheck.ui.bottomsheet.AddTransactionBottomSheet;
import com.cashcheck.utils.CurrencyFormatter;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.ArrayList;
import java.util.List;

public class CashflowFragment extends Fragment {

    private static final String TAG = "CashflowFragment";

    private TextView tvTotalIncome, tvTotalExpense, tvBalance;
    private RecyclerView rvTransactions;
    private FloatingActionButton fabAdd;
    private View emptyState, progressBar;
    private Button btn7Days, btnMonth, btnYear;
    private SwipeRefreshLayout swipeRefresh;

    private FirebaseHelper firebaseHelper;
    private TransactionAdapter adapter;
    private List<Transaction> transactions = new ArrayList<>();
    private int currentFilterDays = 7;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        Log.d(TAG, "onCreateView called");
        return inflater.inflate(R.layout.fragment_cashflow, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "onViewCreated called");

        firebaseHelper = FirebaseHelper.getInstance();

        initViews(view);
        setupRecyclerView();
        setupFilterButtons();
        loadTransactions();

        if (fabAdd != null) {
            Log.d(TAG, "FAB found, setting click listener");
            fabAdd.setOnClickListener(v -> {
                Log.d(TAG, "FAB clicked!");
                showAddTransactionBottomSheet();
            });
        } else {
            Log.e(TAG, "fabAdd is NULL!");
        }
    }

    private void showAddTransactionBottomSheet() {
        AddTransactionBottomSheet bottomSheet = new AddTransactionBottomSheet();
        bottomSheet.setOnTransactionSavedListener(() -> {
            loadTransactions();
            if (getView() != null) {
                Snackbar.make(getView(), R.string.success_transaction_saved, Snackbar.LENGTH_SHORT)
                        .setBackgroundTint(getResources().getColor(R.color.success, null))
                        .show();
            }
        });
        bottomSheet.show(getChildFragmentManager(), AddTransactionBottomSheet.TAG);
    }

    private void initViews(View view) {
        tvTotalIncome = view.findViewById(R.id.tvTotalIncome);
        tvTotalExpense = view.findViewById(R.id.tvTotalExpense);
        tvBalance = view.findViewById(R.id.tvBalance);
        rvTransactions = view.findViewById(R.id.rvTransactions);
        fabAdd = view.findViewById(R.id.fabAdd);
        emptyState = view.findViewById(R.id.emptyState);
        progressBar = view.findViewById(R.id.progressBar);
        btn7Days = view.findViewById(R.id.btn7Days);
        btnMonth = view.findViewById(R.id.btnMonth);
        btnYear = view.findViewById(R.id.btnYear);
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        
        if (swipeRefresh != null) {
            swipeRefresh.setColorSchemeColors(requireContext().getColor(R.color.primary));
            swipeRefresh.setOnRefreshListener(this::loadTransactions);
        }

        Log.d(TAG, "Views initialized");
    }

    private void setupRecyclerView() {
        adapter = new TransactionAdapter(transactions, this::onDeleteTransaction);
        rvTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTransactions.setHasFixedSize(true);
        rvTransactions.setAdapter(adapter);
    }

    private void setupFilterButtons() {
        updateFilterButtonStates();
        
        if (btn7Days != null) {
            btn7Days.setOnClickListener(v -> {
                currentFilterDays = 7;
                updateFilterButtonStates();
                loadTransactions();
            });
        }
        if (btnMonth != null) {
            btnMonth.setOnClickListener(v -> {
                currentFilterDays = 30;
                updateFilterButtonStates();
                loadTransactions();
            });
        }
        if (btnYear != null) {
            btnYear.setOnClickListener(v -> {
                currentFilterDays = 365;
                updateFilterButtonStates();
                loadTransactions();
            });
        }
    }
    
    private void updateFilterButtonStates() {
        int activeColor = requireContext().getColor(R.color.primary);
        int inactiveColor = requireContext().getColor(R.color.text_secondary);
        int activeBackground = requireContext().getColor(R.color.primary_light);
        int inactiveBackground = requireContext().getColor(android.R.color.transparent);
        
        if (btn7Days != null) {
            btn7Days.setTextColor(currentFilterDays == 7 ? activeColor : inactiveColor);
            btn7Days.setBackgroundColor(currentFilterDays == 7 ? activeBackground : inactiveBackground);
        }
        if (btnMonth != null) {
            btnMonth.setTextColor(currentFilterDays == 30 ? activeColor : inactiveColor);
            btnMonth.setBackgroundColor(currentFilterDays == 30 ? activeBackground : inactiveBackground);
        }
        if (btnYear != null) {
            btnYear.setTextColor(currentFilterDays == 365 ? activeColor : inactiveColor);
            btnYear.setBackgroundColor(currentFilterDays == 365 ? activeBackground : inactiveBackground);
        }
    }

    private void loadTransactions() {
        Log.d(TAG, "loadTransactions called, days=" + currentFilterDays);

        if (firebaseHelper == null) {
            showEmptyState();
            stopRefreshing();
            return;
        }

        if (!firebaseHelper.isAuthenticated()) {
            firebaseHelper.signInAnonymously(new FirebaseHelper.OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    loadTransactions();
                }

                @Override
                public void onError(String error) {
                    Log.w(TAG, "Anonymous sign-in failed: " + error);
                    showEmptyState();
                    stopRefreshing();
                }
            });
            return;
        }

        if (progressBar != null)
            progressBar.setVisibility(View.VISIBLE);

        firebaseHelper.loadTransactionsForDays(currentFilterDays, new FirebaseHelper.OnTransactionsLoadListener() {
            @Override
            public void onSuccess(List<Transaction> loadedTransactions) {
                Log.d(TAG, "Loaded " + loadedTransactions.size() + " transactions");
                if (getContext() == null)
                    return;

                if (progressBar != null)
                    progressBar.setVisibility(View.GONE);
                stopRefreshing();

                transactions.clear();
                transactions.addAll(loadedTransactions);
                adapter.notifyDataSetChanged();

                updateSummary();

                if (transactions.isEmpty()) {
                    showEmptyState();
                } else {
                    if (emptyState != null)
                        emptyState.setVisibility(View.GONE);
                    if (rvTransactions != null)
                        rvTransactions.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Error: " + error);
                if (getContext() == null)
                    return;
                if (progressBar != null)
                    progressBar.setVisibility(View.GONE);
                stopRefreshing();
                showEmptyState();
                Toast.makeText(requireContext(), "Gagal memuat", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void stopRefreshing() {
        if (swipeRefresh != null && swipeRefresh.isRefreshing()) {
            swipeRefresh.setRefreshing(false);
        }
    }
    
    private void showEmptyState() {
        if (emptyState != null)
            emptyState.setVisibility(View.VISIBLE);
        if (rvTransactions != null)
            rvTransactions.setVisibility(View.GONE);

        if (tvTotalIncome != null)
            tvTotalIncome.setText("Rp 0");
        if (tvTotalExpense != null)
            tvTotalExpense.setText("Rp 0");
        if (tvBalance != null)
            tvBalance.setText("Rp 0");
    }

    private void updateSummary() {
        double totalIncome = 0;
        double totalExpense = 0;

        for (Transaction t : transactions) {
            if (t.isIncome()) {
                totalIncome += t.getAmount();
            } else {
                totalExpense += t.getAmount();
            }
        }

        if (tvTotalIncome != null)
            tvTotalIncome.setText(CurrencyFormatter.formatRupiah(totalIncome));
        if (tvTotalExpense != null)
            tvTotalExpense.setText(CurrencyFormatter.formatRupiah(totalExpense));

        double balance = totalIncome - totalExpense;
        if (tvBalance != null) {
            tvBalance.setText(CurrencyFormatter.formatRupiah(balance));
        }
    }

    private void onDeleteTransaction(Transaction transaction) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Hapus?")
                .setMessage("Hapus \"" + transaction.getDescription() + "\"?")
                .setPositiveButton("Hapus", (dialog, which) -> deleteTransaction(transaction))
                .setNegativeButton("Batal", null)
                .show();
    }

    private void deleteTransaction(Transaction transaction) {
        firebaseHelper.deleteTransaction(transaction.getId(), new FirebaseHelper.OnTransactionListener() {
            @Override
            public void onSuccess() {
                if (getContext() == null)
                    return;
                Toast.makeText(requireContext(), "Dihapus", Toast.LENGTH_SHORT).show();
                loadTransactions();
            }

            @Override
            public void onError(String error) {
                if (getContext() == null)
                    return;
                Toast.makeText(requireContext(), "Gagal menghapus", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        loadTransactions();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        Log.d(TAG, "onHiddenChanged: " + hidden);
        if (!hidden) {
            loadTransactions();
        }
    }
}
