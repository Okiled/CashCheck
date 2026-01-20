package com.cashcheck.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cashcheck.R;
import com.cashcheck.adapters.HistoryAdapter;
import com.cashcheck.firebase.FirebaseHelper;
import com.cashcheck.models.InvestmentHistoryRecord;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class InvestmentHistoryActivity extends AppCompatActivity {

    private RecyclerView rvHistory;
    private ProgressBar progressBar;
    private LinearLayout layoutEmpty, layoutError;
    private TextView tvEmptyTitle, tvEmptyDesc, tvErrorMessage;
    private MaterialButton btnRetry;
    private ImageView ivEmpty;

    private HistoryAdapter adapter;
    private FirebaseHelper firebaseHelper;
    private List<InvestmentHistoryRecord> historyList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_investment_history);

        firebaseHelper = FirebaseHelper.getInstance();
        initViews();
        setupToolbar();
        setupRecyclerView();
        loadHistory();
    }

    private void initViews() {
        rvHistory = findViewById(R.id.rvHistory);
        progressBar = findViewById(R.id.progressBar);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        layoutError = findViewById(R.id.layoutError);
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle);
        tvEmptyDesc = findViewById(R.id.tvEmptyDesc);
        tvErrorMessage = findViewById(R.id.tvErrorMessage);
        btnRetry = findViewById(R.id.btnRetry);
        ivEmpty = findViewById(R.id.ivEmpty);

        btnRetry.setOnClickListener(v -> loadHistory());
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.title_history);
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void setupRecyclerView() {
        adapter = new HistoryAdapter(historyList);
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setAdapter(adapter);
    }

    private void loadHistory() {
        showLoading();

        if (firebaseHelper == null || !firebaseHelper.isAuthenticated()) {
            showError("Tidak terautentikasi. Silakan login ulang.");
            return;
        }

        firebaseHelper.loadInvestmentHistory(new FirebaseHelper.OnHistoryLoadListener() {
            @Override
            public void onSuccess(List<InvestmentHistoryRecord> records) {
                runOnUiThread(() -> {
                    historyList.clear();
                    historyList.addAll(records);
                    adapter.notifyDataSetChanged();

                    if (historyList.isEmpty()) {
                        showEmpty();
                    } else {
                        showContent();
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> showError(error));
            }
        });
    }

    private void showLoading() {
        progressBar.setVisibility(View.VISIBLE);
        rvHistory.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.GONE);
        layoutError.setVisibility(View.GONE);
    }

    private void showContent() {
        progressBar.setVisibility(View.GONE);
        rvHistory.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
        layoutError.setVisibility(View.GONE);
    }

    private void showEmpty() {
        progressBar.setVisibility(View.GONE);
        rvHistory.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.VISIBLE);
        layoutError.setVisibility(View.GONE);

        tvEmptyTitle.setText(R.string.empty_history_title);
        tvEmptyDesc.setText(R.string.empty_history_desc);
    }

    private void showError(String message) {
        progressBar.setVisibility(View.GONE);
        rvHistory.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.GONE);
        layoutError.setVisibility(View.VISIBLE);

        tvErrorMessage.setText(message);
    }
}
