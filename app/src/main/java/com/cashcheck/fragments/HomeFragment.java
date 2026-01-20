package com.cashcheck.fragments;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.cashcheck.R;
import com.cashcheck.firebase.FirebaseHelper;
import com.cashcheck.models.Transaction;
import com.cashcheck.utils.CashflowCalculator;
import com.cashcheck.utils.CurrencyFormatter;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeFragment extends Fragment {

    private static final String TAG = "HomeFragment";

    private TextView tvFreeCashflow, tvIncome, tvExpenses, tvDebt;
    private TextView tvEmergencyStatus, tvEmergencyAmount;
    private CardView cardInvest;
    private FirebaseHelper firebaseHelper;

    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        firebaseHelper = FirebaseHelper.getInstance();

        initViews(view);
        loadData();
    }

    private void initViews(View view) {
        tvFreeCashflow = view.findViewById(R.id.tvFreeCashflow);
        tvIncome = view.findViewById(R.id.tvIncome);
        tvExpenses = view.findViewById(R.id.tvExpenses);
        tvDebt = view.findViewById(R.id.tvDebt);
        tvEmergencyStatus = view.findViewById(R.id.tvEmergencyStatus);
        tvEmergencyAmount = view.findViewById(R.id.tvEmergencyAmount);
        cardInvest = view.findViewById(R.id.cardInvest);

        if (cardInvest != null) {
            cardInvest.setOnClickListener(v -> {
                try {
                    if (getActivity() != null) {
                        ((com.cashcheck.activities.MainActivity) getActivity()).navigateToInvest();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error navigating", e);
                }
            });
        }
    }

    private void loadData() {
        if (firebaseHelper == null) {
            return;
        }

        if (!firebaseHelper.isAuthenticated()) {
            firebaseHelper.signInAnonymously(new FirebaseHelper.OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    loadData();
                }

                @Override
                public void onError(String error) {
                    Log.w(TAG, "Anonymous sign-in failed: " + error);
                }
            });
            return;
        }

        // Month summary
        firebaseHelper.loadTransactionsForCurrentMonth(new FirebaseHelper.OnTransactionsLoadListener() {
            @Override
            public void onSuccess(List<Transaction> monthTx) {
                if (getContext() == null)
                    return;

                background.execute(() -> {
                    double totalIncome = 0;
                    double totalExpense = 0;
                    double debtPayments = 0;

                    for (Transaction t : monthTx) {
                        if (t.isIncome()) {
                            totalIncome += t.getAmount();
                        } else {
                            totalExpense += t.getAmount();
                            if (t.getCategory() == Transaction.Category.DEBT_PAYMENT) {
                                debtPayments += t.getAmount();
                            }
                        }
                    }

                    final double finalIncome = totalIncome;
                    final double finalExpense = totalExpense;
                    final double finalDebt = debtPayments;

                    mainHandler.post(() -> {
                        if (!isAdded()) return;
                        if (tvIncome != null)
                            tvIncome.setText(CurrencyFormatter.formatRupiah(finalIncome));
                        if (tvExpenses != null)
                            tvExpenses.setText(CurrencyFormatter.formatRupiah(finalExpense));
                        if (tvDebt != null)
                            tvDebt.setText(CurrencyFormatter.formatRupiah(finalDebt));
                    });
                });
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Error loading month summary: " + error);
            }
        });

        // Current balance (snapshot + deltas)
        firebaseHelper.loadCurrentBalance(new FirebaseHelper.OnCurrentBalanceListener() {
            @Override
            public void onSuccess(double balance, long setAtMs) {
                firebaseHelper.loadTransactionsSince(setAtMs, new FirebaseHelper.OnTransactionsLoadListener() {
                    @Override
                    public void onSuccess(List<Transaction> allTx) {
                        if (getContext() == null)
                            return;

                        background.execute(() -> {
                            double currentBalance = CashflowCalculator.computeCurrentBalance(balance, setAtMs, allTx);
                            mainHandler.post(() -> {
                                if (!isAdded()) return;
                                if (tvFreeCashflow != null)
                                    tvFreeCashflow.setText(CurrencyFormatter.formatRupiah(currentBalance));

                                if (tvEmergencyAmount != null) {
                                    tvEmergencyAmount.setText(CurrencyFormatter.formatRupiah(Math.max(0, currentBalance)));
                                }
                                if (tvEmergencyStatus != null) {
                                    tvEmergencyStatus.setText(currentBalance > 0 ? "Uang tersedia" : "Saldo 0");
                                }
                            });
                        });
                    }

                    @Override
                    public void onError(String error) {
                        Log.e(TAG, "Error loading balance tx: " + error);
                    }
                });
            }

            @Override
            public void onError(String error) {
                // fallback: show net all time
                firebaseHelper.loadAllTransactions(new FirebaseHelper.OnTransactionsLoadListener() {
                    @Override
                    public void onSuccess(List<Transaction> allTx) {
                        if (getContext() == null)
                            return;

                        background.execute(() -> {
                            double currentBalance = CashflowCalculator.buildCashflowDataFromTransactions(allTx).getFreeCashflow();
                            mainHandler.post(() -> {
                                if (!isAdded()) return;
                                if (tvFreeCashflow != null)
                                    tvFreeCashflow.setText(CurrencyFormatter.formatRupiah(currentBalance));
                            });
                        });
                    }

                    @Override
                    public void onError(String error) {
                        Log.e(TAG, "Error loading: " + error);
                    }
                });
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            loadData();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        background.shutdownNow();
    }
}
