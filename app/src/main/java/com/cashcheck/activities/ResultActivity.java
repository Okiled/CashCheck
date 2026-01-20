package com.cashcheck.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.cashcheck.R;
import com.cashcheck.firebase.FirebaseHelper;
import com.cashcheck.models.Asset;
import com.cashcheck.models.CashflowData;
import com.cashcheck.models.InvestmentAnalysis;
import com.cashcheck.models.InvestmentHistoryRecord;
import com.cashcheck.utils.CurrencyFormatter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.snackbar.Snackbar;

/**
 * Result Activity - Screen 3
 * Displays investment analysis verdict and recommendations
 */
public class ResultActivity extends AppCompatActivity {

    private static final String TAG = "ResultActivity";

    // UI Components
    private MaterialCardView cardVerdict;
    private ImageView ivVerdictIcon;
    private TextView tvVerdict, tvRecommendation;
    private TextView tvAssetName, tvAssetPrice, tvQuantity, tvTotalCost, tvInvestRatio, tvMaxSafeInvest;
    private TextView tvIncome, tvExpenses, tvDebt, tvFreeCashflow;
    private TextView tvCurrentBalance;
    private TextView tvEmergencyIdeal, tvEmergencyCurrent, tvEmergencyStatus;
    private ProgressBar progressEmergency;
    private MaterialButton btnBack, btnStartOver, btnSaveHistory;
    private ProgressBar progressSave;
    private View rootView;

    // Data
    private CashflowData cashflowData;
    private Asset selectedAsset;
    private double purchaseAmount;
    private InvestmentAnalysis analysis;
    private FirebaseHelper firebaseHelper;
    private boolean isSaved = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        // Get data from intent
        if (!loadIntentData()) {
            finish();
            return;
        }

        firebaseHelper = FirebaseHelper.getInstance();
        initViews();
        setupToolbar();
        performAnalysis();
        displayResults();
        setupClickListeners();
    }

    private boolean loadIntentData() {
        Intent intent = getIntent();

        cashflowData = (CashflowData) intent.getSerializableExtra("cashflow_data");
        if (cashflowData == null) {
            return false;
        }

        String assetId = intent.getStringExtra("asset_id");
        String assetSymbol = intent.getStringExtra("asset_symbol");
        String assetName = intent.getStringExtra("asset_name");
        String assetTypeStr = intent.getStringExtra("asset_type");
        double assetPrice = intent.getDoubleExtra("asset_price", 0);
        purchaseAmount = intent.getDoubleExtra("purchase_amount", 0);

        if (assetId == null || assetPrice == 0 || purchaseAmount == 0) {
            return false;
        }

        Asset.AssetType assetType = Asset.AssetType.valueOf(assetTypeStr);
        selectedAsset = new Asset(assetId, assetSymbol, assetName, assetType, assetPrice);

        return true;
    }

    private void initViews() {
        rootView = findViewById(android.R.id.content);
        
        // Verdict card
        cardVerdict = findViewById(R.id.cardVerdict);
        ivVerdictIcon = findViewById(R.id.ivVerdictIcon);
        tvVerdict = findViewById(R.id.tvVerdict);
        tvRecommendation = findViewById(R.id.tvRecommendation);

        // Investment details
        tvAssetName = findViewById(R.id.tvAssetName);
        tvAssetPrice = findViewById(R.id.tvAssetPrice);
        tvQuantity = findViewById(R.id.tvQuantity);
        tvTotalCost = findViewById(R.id.tvTotalCost);
        tvInvestRatio = findViewById(R.id.tvInvestRatio);
        tvMaxSafeInvest = findViewById(R.id.tvMaxSafeInvest);

        // Cashflow summary
        tvIncome = findViewById(R.id.tvIncome);
        tvExpenses = findViewById(R.id.tvExpenses);
        tvDebt = findViewById(R.id.tvDebt);
        tvFreeCashflow = findViewById(R.id.tvFreeCashflow);
        tvCurrentBalance = findViewById(R.id.tvCurrentBalance);

        // Emergency fund
        tvEmergencyIdeal = findViewById(R.id.tvEmergencyIdeal);
        tvEmergencyCurrent = findViewById(R.id.tvEmergencyCurrent);
        tvEmergencyStatus = findViewById(R.id.tvEmergencyStatus);
        progressEmergency = findViewById(R.id.progressEmergency);

        // Buttons
        btnBack = findViewById(R.id.btnBack);
        btnStartOver = findViewById(R.id.btnStartOver);
        btnSaveHistory = findViewById(R.id.btnSaveHistory);
        progressSave = findViewById(R.id.progressSave);
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void performAnalysis() {
        analysis = new InvestmentAnalysis(cashflowData, selectedAsset, purchaseAmount);
    }

    private void displayResults() {
        displayVerdict();
        displayInvestmentDetails();
        displayCashflowSummary();
        displayEmergencyFundStatus();
    }

    private void displayVerdict() {
        InvestmentAnalysis.Verdict verdict = analysis.getVerdict();

        int iconRes, colorRes, bgColorRes;
        String verdictText;

        switch (verdict) {
            case SAFE:
                iconRes = R.drawable.ic_check_circle;
                colorRes = R.color.verdict_safe;
                bgColorRes = R.color.verdict_safe_light;
                verdictText = getString(R.string.verdict_safe);
                break;
            case CAUTION:
                iconRes = R.drawable.ic_warning;
                colorRes = R.color.verdict_caution;
                bgColorRes = R.color.verdict_caution_light;
                verdictText = getString(R.string.verdict_caution);
                break;
            case DANGER:
            default:
                iconRes = R.drawable.ic_cancel;
                colorRes = R.color.verdict_danger;
                bgColorRes = R.color.verdict_danger_light;
                verdictText = getString(R.string.verdict_danger);
                break;
        }

        ivVerdictIcon.setImageResource(iconRes);
        ivVerdictIcon.setColorFilter(ContextCompat.getColor(this, colorRes));
        tvVerdict.setText(verdictText);
        tvVerdict.setTextColor(ContextCompat.getColor(this, colorRes));
        cardVerdict.setCardBackgroundColor(ContextCompat.getColor(this, bgColorRes));

        tvRecommendation.setText(analysis.getRecommendationMessage());
    }

    private void displayInvestmentDetails() {
        // Asset info
        String displayName = selectedAsset.getName() + " (" + selectedAsset.getSymbol() + ")";
        tvAssetName.setText(displayName);
        tvAssetPrice.setText(CurrencyFormatter.formatRupiah(selectedAsset.getPrice()));

        // Quantity
        String quantityStr = CurrencyFormatter.formatCrypto(purchaseAmount) + " " + selectedAsset.getSymbol();
        tvQuantity.setText(quantityStr);

        // Total cost
        tvTotalCost.setText(CurrencyFormatter.formatRupiah(analysis.getTotalInvestmentCost()));

        // Investment ratio
        double ratio = analysis.getInvestmentRatio();
        tvInvestRatio.setText(CurrencyFormatter.formatPercentage(ratio));

        int ratioColor;
        if (ratio <= 30) {
            ratioColor = R.color.verdict_safe;
        } else if (ratio <= 50) {
            ratioColor = R.color.verdict_caution;
        } else {
            ratioColor = R.color.verdict_danger;
        }
        tvInvestRatio.setTextColor(ContextCompat.getColor(this, ratioColor));

        // Max safe investment
        tvMaxSafeInvest.setText(CurrencyFormatter.formatRupiah(analysis.getMaxSafeInvestment()));
    }

    private void displayCashflowSummary() {
        tvIncome.setText(CurrencyFormatter.formatRupiah(cashflowData.getMonthlyIncome()));
        tvExpenses.setText("- " + CurrencyFormatter.formatRupiah(cashflowData.getMonthlyExpenses()));
        tvDebt.setText("- " + CurrencyFormatter.formatRupiah(cashflowData.getMonthlyDebt()));
        tvFreeCashflow.setText(CurrencyFormatter.formatRupiah(cashflowData.getFreeCashflow()));

        if (tvCurrentBalance != null) {
            tvCurrentBalance.setText(CurrencyFormatter.formatRupiah(cashflowData.getEmergencyFund()));
        }
    }

    private void displayEmergencyFundStatus() {
        double ideal = cashflowData.getIdealEmergencyFund();
        double current = cashflowData.getEmergencyFund();
        double ratio = cashflowData.getEmergencyFundRatio() * 100;

        tvEmergencyIdeal.setText(CurrencyFormatter.formatRupiah(ideal));
        tvEmergencyCurrent.setText(CurrencyFormatter.formatRupiah(current));

        // Progress bar (max 100%)
        int progress = (int) Math.min(ratio, 100);
        progressEmergency.setProgress(progress);

        // Status text and color
        String statusText;
        int statusColor;

        if (ratio >= 100) {
            statusText = String.format("Dana darurat terpenuhi %.0f%%", ratio);
            statusColor = R.color.verdict_safe;
            progressEmergency.setProgressTintList(ContextCompat.getColorStateList(this, R.color.verdict_safe));
        } else if (ratio >= 50) {
            statusText = String.format("Dana darurat %.0f%% dari ideal", ratio);
            statusColor = R.color.verdict_caution;
            progressEmergency.setProgressTintList(ContextCompat.getColorStateList(this, R.color.verdict_caution));
        } else {
            statusText = String.format("Dana darurat baru %.0f%% dari ideal", ratio);
            statusColor = R.color.verdict_danger;
            progressEmergency.setProgressTintList(ContextCompat.getColorStateList(this, R.color.verdict_danger));
        }

        tvEmergencyStatus.setText(statusText);
        tvEmergencyStatus.setTextColor(ContextCompat.getColor(this, statusColor));
        tvEmergencyCurrent.setTextColor(ContextCompat.getColor(this, statusColor));
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> onBackPressed());

        btnStartOver.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        btnSaveHistory.setOnClickListener(v -> saveToHistory());
    }

    private void saveToHistory() {
        if (isSaved) {
            showSnackbar("Analisis sudah tersimpan", false);
            return;
        }

        if (firebaseHelper == null || !firebaseHelper.isAuthenticated()) {
            showSnackbar("Gagal menyimpan. Login ulang.", true);
            return;
        }

        setSaveLoading(true);

        InvestmentHistoryRecord record = buildHistoryRecord();
        firebaseHelper.saveInvestmentHistoryRecord(record, new FirebaseHelper.OnHistorySaveListener() {
            @Override
            public void onSuccess() {
                runOnUiThread(() -> {
                    setSaveLoading(false);
                    isSaved = true;
                    btnSaveHistory.setText(R.string.btn_saved);
                    btnSaveHistory.setEnabled(false);
                    btnSaveHistory.setIconResource(R.drawable.ic_check_circle);
                    showSnackbar("Tersimpan ke riwayat", false);
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    setSaveLoading(false);
                    showSnackbar("Gagal menyimpan: " + error, true);
                });
            }
        });
    }

    private InvestmentHistoryRecord buildHistoryRecord() {
        InvestmentHistoryRecord record = new InvestmentHistoryRecord();
        record.setAssetPair(selectedAsset.getId());
        record.setBaseSymbol(selectedAsset.getSymbol());
        record.setDisplayName(selectedAsset.getName());
        record.setInvestAmountUsdt(String.valueOf(purchaseAmount));
        record.setPriceUsdt(String.valueOf(selectedAsset.getPrice()));
        record.setUsdIdrRate("0");
        record.setApproxIdr((long) analysis.getTotalInvestmentCost());
        record.setIncomeIdr((long) cashflowData.getMonthlyIncome());
        record.setExpenseIdr((long) cashflowData.getMonthlyExpenses());
        record.setDebtIdr((long) cashflowData.getMonthlyDebt());
        record.setEmergencyFundIdr((long) cashflowData.getEmergencyFund());
        record.setFreeCashflowIdr((long) cashflowData.getFreeCashflow());
        record.setVerdict(analysis.getVerdict().name());
        record.setRatioPercent(String.format("%.2f", analysis.getInvestmentRatio()));
        record.setRecommendation(analysis.getRecommendationMessage());
        return record;
    }

    private void setSaveLoading(boolean loading) {
        if (progressSave != null) {
            progressSave.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
        if (btnSaveHistory != null) {
            btnSaveHistory.setEnabled(!loading);
            if (loading) {
                btnSaveHistory.setText(R.string.btn_saving);
            } else if (!isSaved) {
                btnSaveHistory.setText(R.string.btn_save_history);
            }
        }
    }

    private void showSnackbar(String message, boolean isError) {
        Snackbar snackbar = Snackbar.make(rootView, message, Snackbar.LENGTH_SHORT);
        if (isError) {
            snackbar.setBackgroundTint(ContextCompat.getColor(this, R.color.verdict_danger));
        } else {
            snackbar.setBackgroundTint(ContextCompat.getColor(this, R.color.verdict_safe));
        }
        snackbar.show();
    }
}
