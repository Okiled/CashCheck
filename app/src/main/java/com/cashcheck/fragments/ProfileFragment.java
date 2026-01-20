package com.cashcheck.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.cashcheck.R;
import com.cashcheck.activities.InvestmentHistoryActivity;
import com.cashcheck.firebase.FirebaseHelper;
import com.cashcheck.utils.PreferencesManager;

public class ProfileFragment extends Fragment {

    private static final String TAG = "ProfileFragment";

    private Button btnReset, btnAbout, btnHistory, btnSetBalance;
    private ProgressBar progressBar;
    private TextView tvUserId;
    private FirebaseHelper firebaseHelper;
    private PreferencesManager preferencesManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        Log.d(TAG, "onCreateView");
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "onViewCreated");

        firebaseHelper = FirebaseHelper.getInstance();
        preferencesManager = PreferencesManager.getInstance(requireContext());

        initViews(view);
        setupButtons();
        displayUserId();
    }

    private void initViews(View view) {
        btnReset = view.findViewById(R.id.btnReset);
        btnAbout = view.findViewById(R.id.btnAbout);
        btnHistory = view.findViewById(R.id.btnHistory);
        btnSetBalance = view.findViewById(R.id.btnSetBalance);
        progressBar = view.findViewById(R.id.progressBar);
        tvUserId = view.findViewById(R.id.tvUserId);
    }

    private void setupButtons() {
        if (btnReset != null) {
            btnReset.setOnClickListener(v -> showResetDialog());
        }
        if (btnAbout != null) {
            btnAbout.setOnClickListener(v -> showAboutDialog());
        }
        if (btnHistory != null) {
            btnHistory.setOnClickListener(v -> openHistory());
        }
        if (btnSetBalance != null) {
            btnSetBalance.setOnClickListener(v -> showSetBalanceDialog());
        }
    }

    private void showSetBalanceDialog() {
        EditText input = new EditText(requireContext());
        input.setHint(getString(R.string.hint_set_current_balance));
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.title_set_current_balance)
                .setView(input)
                .setPositiveButton(R.string.btn_save, (dialog, which) -> {
                    String text = input.getText() != null ? input.getText().toString().trim() : "";
                    if (text.isEmpty()) {
                        Toast.makeText(requireContext(), R.string.error_amount_required, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        double value = Double.parseDouble(text);
                        saveCurrentBalance(value);
                    } catch (NumberFormatException e) {
                        Toast.makeText(requireContext(), R.string.error_invalid_amount, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void saveCurrentBalance(double balance) {
        if (progressBar != null)
            progressBar.setVisibility(View.VISIBLE);

        if (firebaseHelper == null || !firebaseHelper.isAuthenticated()) {
            if (progressBar != null)
                progressBar.setVisibility(View.GONE);
            Toast.makeText(requireContext(), "User belum login", Toast.LENGTH_SHORT).show();
            return;
        }

        firebaseHelper.saveCurrentBalance(balance, new FirebaseHelper.OnTransactionListener() {
            @Override
            public void onSuccess() {
                if (getContext() == null)
                    return;
                if (progressBar != null)
                    progressBar.setVisibility(View.GONE);
                Toast.makeText(requireContext(), R.string.msg_balance_saved, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String error) {
                if (getContext() == null)
                    return;
                if (progressBar != null)
                    progressBar.setVisibility(View.GONE);
                Toast.makeText(requireContext(), "Gagal: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openHistory() {
        startActivity(new Intent(requireContext(), InvestmentHistoryActivity.class));
    }

    private void displayUserId() {
        if (tvUserId != null && firebaseHelper != null) {
            String userId = firebaseHelper.getCurrentUserId();
            if (userId != null && userId.length() > 8) {
                tvUserId.setText("User ID: " + userId.substring(0, 8) + "...");
            } else if (userId != null) {
                tvUserId.setText("User ID: " + userId);
            }
        }
    }

    private void showResetDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Reset Data")
                .setMessage("Hapus semua data transaksi?\n\nData yang dihapus tidak dapat dikembalikan!")
                .setPositiveButton("Hapus", (dialog, which) -> resetData())
                .setNegativeButton("Batal", null)
                .show();
    }

    private void resetData() {
        if (progressBar != null)
            progressBar.setVisibility(View.VISIBLE);

        // Clear local data
        preferencesManager.clearAll();

        // Clear Firebase data
        if (firebaseHelper != null && firebaseHelper.isAuthenticated()) {
            firebaseHelper.deleteAllUserData(new FirebaseHelper.OnTransactionListener() {
                @Override
                public void onSuccess() {
                    if (getContext() == null)
                        return;
                    if (progressBar != null)
                        progressBar.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Data berhasil dihapus", Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onError(String error) {
                    if (getContext() == null)
                        return;
                    if (progressBar != null)
                        progressBar.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Gagal: " + error, Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            if (progressBar != null)
                progressBar.setVisibility(View.GONE);
            Toast.makeText(requireContext(), "Data lokal dihapus", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Tentang CashCheck")
                .setMessage(
                        "CashCheck v1.0.0\n\nAplikasi analisis cashflow dan investasi crypto untuk membantu Anda membuat keputusan keuangan yang lebih baik.\n\nFitur:\n• Tracking pemasukan & pengeluaran\n• Analisis kelayakan investasi\n• Harga crypto real-time")
                .setPositiveButton("OK", null)
                .show();
    }
}
