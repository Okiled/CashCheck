package com.cashcheck.activities;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MenuItem;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.cashcheck.R;
import com.cashcheck.firebase.FirebaseHelper;
import com.cashcheck.models.CashflowData;
import com.cashcheck.utils.CashflowCalculator;
import com.cashcheck.utils.CurrencyFormatter;
import com.cashcheck.utils.PreferencesManager;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Asset Detail Activity - Shows asset info with price line chart
 */
public class AssetDetailActivity extends AppCompatActivity {

    private TextView tvAssetName, tvAssetSymbol, tvCurrentPrice, tvPriceIdr, tvPriceChange;
    private TextView tvHigh24h, tvLow24h, tvMarketCap, tvVolume;
    private LineChart lineChart;
    private MaterialButton btnAnalyze;

    private String assetId, assetSymbol, assetName, assetType;
    private double assetPrice; // Price in USDT
    private Double usdToIdrRate = null;
    private CashflowData cashflowData;
    private Double currentBalance = null;

    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_asset_detail);

        getIntentData();
        initViews();
        setupToolbar();
        setupChart();
        loadFxRateAndDisplay();
        ensureCashflowDataForAnalysis();
    }

    private void getIntentData() {
        assetId = getIntent().getStringExtra("asset_id");
        assetSymbol = getIntent().getStringExtra("asset_symbol");
        assetName = getIntent().getStringExtra("asset_name");
        assetType = getIntent().getStringExtra("asset_type");
        assetPrice = getIntent().getDoubleExtra("asset_price", 0);
        cashflowData = (CashflowData) getIntent().getSerializableExtra("cashflow_data");
        
        // Get FX rate from intent if available (passed from InvestFragment)
        if (getIntent().hasExtra("usd_to_idr_rate")) {
            usdToIdrRate = getIntent().getDoubleExtra("usd_to_idr_rate", 0);
            if (usdToIdrRate == 0) usdToIdrRate = null;
        }
    }

    private void initViews() {
        tvAssetName = findViewById(R.id.tvAssetName);
        tvAssetSymbol = findViewById(R.id.tvAssetSymbol);
        tvCurrentPrice = findViewById(R.id.tvCurrentPrice);
        tvPriceIdr = findViewById(R.id.tvPriceIdr);
        tvPriceChange = findViewById(R.id.tvPriceChange);
        tvHigh24h = findViewById(R.id.tvHigh24h);
        tvLow24h = findViewById(R.id.tvLow24h);
        tvMarketCap = findViewById(R.id.tvMarketCap);
        tvVolume = findViewById(R.id.tvVolume);
        lineChart = findViewById(R.id.lineChart);
        btnAnalyze = findViewById(R.id.btnAnalyze);

        btnAnalyze.setOnClickListener(v -> analyzeInvestment());
        updateAnalyzeButtonState();
    }

    private void ensureCashflowDataForAnalysis() {
        if (cashflowData != null) {
            updateAnalyzeButtonState();
            return;
        }

        if (btnAnalyze != null) {
            btnAnalyze.setEnabled(false);
            btnAnalyze.setAlpha(0.6f);
        }

        FirebaseHelper firebaseHelper = FirebaseHelper.getInstance();
        if (firebaseHelper == null || !firebaseHelper.isAuthenticated()) {
            updateAnalyzeButtonState();
            return;
        }

        firebaseHelper.loadCurrentBalance(new FirebaseHelper.OnCurrentBalanceListener() {
            @Override
            public void onSuccess(double balance, long setAtMs) {
                firebaseHelper.loadTransactionsSince(setAtMs, new FirebaseHelper.OnTransactionsLoadListener() {
                    @Override
                    public void onSuccess(List<com.cashcheck.models.Transaction> transactions) {
                        background.execute(() -> {
                            double computed = CashflowCalculator.computeCurrentBalance(balance, setAtMs, transactions);
                            mainHandler.post(() -> {
                                currentBalance = computed;
                                firebaseHelper.loadTransactionsForCurrentMonth(new FirebaseHelper.OnTransactionsLoadListener() {
                                    @Override
                                    public void onSuccess(List<com.cashcheck.models.Transaction> monthTx) {
                                        background.execute(() -> {
                                            CashflowData month = CashflowCalculator.buildCashflowDataFromTransactions(monthTx);
                                            month.setEmergencyFund(Math.max(0, currentBalance));
                                            mainHandler.post(() -> {
                                                cashflowData = month;
                                                updateAnalyzeButtonState();
                                            });
                                        });
                                    }

                                    @Override
                                    public void onError(String error) {
                                        cashflowData = CashflowCalculator.buildCashflowDataForCurrentBalance(Math.max(0, currentBalance));
                                        updateAnalyzeButtonState();
                                    }
                                });
                            });
                        });
                    }

                    @Override
                    public void onError(String error) {
                        updateAnalyzeButtonState();
                    }
                });
            }

            @Override
            public void onError(String error) {
                firebaseHelper.loadAllTransactions(new FirebaseHelper.OnTransactionsLoadListener() {
                    @Override
                    public void onSuccess(List<com.cashcheck.models.Transaction> transactions) {
                        background.execute(() -> {
                            CashflowData net = CashflowCalculator.buildCashflowDataFromTransactions(transactions);
                            mainHandler.post(() -> {
                                currentBalance = net.getFreeCashflow();
                                firebaseHelper.loadTransactionsForCurrentMonth(new FirebaseHelper.OnTransactionsLoadListener() {
                                    @Override
                                    public void onSuccess(List<com.cashcheck.models.Transaction> monthTx) {
                                        background.execute(() -> {
                                            CashflowData month = CashflowCalculator.buildCashflowDataFromTransactions(monthTx);
                                            month.setEmergencyFund(Math.max(0, currentBalance));
                                            mainHandler.post(() -> {
                                                cashflowData = month;
                                                updateAnalyzeButtonState();
                                            });
                                        });
                                    }

                                    @Override
                                    public void onError(String error) {
                                        cashflowData = CashflowCalculator.buildCashflowDataForCurrentBalance(Math.max(0, currentBalance));
                                        updateAnalyzeButtonState();
                                    }
                                });
                                updateAnalyzeButtonState();
                            });
                        });
                    }

                    @Override
                    public void onError(String error) {
                        updateAnalyzeButtonState();
                    }
                });
            }
        });
    }

    private void updateAnalyzeButtonState() {
        if (btnAnalyze == null) return;

        boolean enabled = cashflowData != null && cashflowData.getEmergencyFund() > 0;
        btnAnalyze.setEnabled(enabled);
        btnAnalyze.setAlpha(enabled ? 1f : 0.6f);
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(assetSymbol);
        }
    }

    private void setupChart() {
        // Configure chart appearance
        lineChart.setBackgroundColor(ContextCompat.getColor(this, R.color.surface));
        lineChart.getDescription().setEnabled(false);
        lineChart.setTouchEnabled(true);
        lineChart.setDragEnabled(true);
        lineChart.setScaleEnabled(false);
        lineChart.setPinchZoom(false);
        lineChart.setDrawGridBackground(false);
        lineChart.getLegend().setEnabled(false);

        // X Axis
        XAxis xAxis = lineChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setLabelCount(7);
        String[] days = { "Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min" };
        xAxis.setValueFormatter(new IndexAxisValueFormatter(days));
        xAxis.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

        // Y Axis Left
        YAxis leftAxis = lineChart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.setGridColor(ContextCompat.getColor(this, R.color.divider));
        leftAxis.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

        // Y Axis Right - disable
        lineChart.getAxisRight().setEnabled(false);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        background.shutdownNow();
    }

    private void loadFxRateAndDisplay() {
        // If we already have FX rate from intent, just display
        if (usdToIdrRate != null) {
            displayAssetData();
            return;
        }

        // Otherwise try to get from cache
        PreferencesManager prefs = PreferencesManager.getInstance(this);
        prefs.getUsdToIdrRate((rate, date, source) -> {
            usdToIdrRate = rate;
            displayAssetData();
        });
    }

    private void displayAssetData() {
        // Set basic info
        tvAssetName.setText(assetName);
        tvAssetSymbol.setText(assetSymbol);
        
        // Display USDT price as primary
        tvCurrentPrice.setText(formatUsdt(assetPrice));
        
        // Display IDR estimate if rate available
        if (usdToIdrRate != null && tvPriceIdr != null) {
            double priceIdr = assetPrice * usdToIdrRate;
            tvPriceIdr.setText("≈ " + CurrencyFormatter.formatRupiah(priceIdr) + " (kurs harian)");
            tvPriceIdr.setVisibility(android.view.View.VISIBLE);
        } else if (tvPriceIdr != null) {
            tvPriceIdr.setVisibility(android.view.View.GONE);
        }

        // Generate mock price data for 7 days
        List<Entry> entries = generateMockPriceData();

        // Determine trend
        float firstPrice = entries.get(0).getY();
        float lastPrice = entries.get(entries.size() - 1).getY();
        double changePercent = ((lastPrice - firstPrice) / firstPrice) * 100;

        // Find high and low
        float high = Float.MIN_VALUE;
        float low = Float.MAX_VALUE;
        for (Entry entry : entries) {
            if (entry.getY() > high)
                high = entry.getY();
            if (entry.getY() < low)
                low = entry.getY();
        }

        // Update price change display
        String changeText = String.format(Locale.US, "%+.2f%%", changePercent);
        tvPriceChange.setText(changeText);

        int chartColor;
        if (changePercent >= 0) {
            tvPriceChange.setTextColor(getColor(R.color.verdict_safe));
            chartColor = ContextCompat.getColor(this, R.color.verdict_safe);
        } else {
            tvPriceChange.setTextColor(getColor(R.color.verdict_danger));
            chartColor = ContextCompat.getColor(this, R.color.verdict_danger);
        }

        // Set high/low in USDT
        tvHigh24h.setText(formatUsdt(high));
        tvLow24h.setText(formatUsdt(low));

        // Mock market cap and volume in USDT
        tvMarketCap.setText(formatLargeNumberUsdt(assetPrice * 21000000));
        tvVolume.setText(formatLargeNumberUsdt(assetPrice * 500000));

        // Create and style dataset
        LineDataSet dataSet = new LineDataSet(entries, "Harga");
        dataSet.setColor(chartColor);
        dataSet.setLineWidth(2.5f);
        dataSet.setDrawCircles(true);
        dataSet.setCircleColor(chartColor);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawCircleHole(true);
        dataSet.setCircleHoleRadius(2f);
        dataSet.setDrawValues(false);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setCubicIntensity(0.2f);

        // Fill under line
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(chartColor);
        dataSet.setFillAlpha(30);

        LineData lineData = new LineData(dataSet);
        lineChart.setData(lineData);
        lineChart.animateX(1000);
        lineChart.invalidate();
    }

    private String formatUsdt(double price) {
        if (price >= 1000) {
            return String.format(Locale.US, "$ %,.2f", price);
        } else if (price >= 1) {
            return String.format(Locale.US, "$ %.4f", price);
        } else {
            return String.format(Locale.US, "$ %.6f", price);
        }
    }

    private List<Entry> generateMockPriceData() {
        List<Entry> entries = new ArrayList<>();
        Random random = new Random(assetId != null ? assetId.hashCode() : 0);

        double basePrice = assetPrice;
        double volatility = 0.05; // 5% crypto volatility

        for (int i = 0; i < 7; i++) {
            // Generate price with some randomness but trending
            double change = (random.nextDouble() - 0.5) * 2 * volatility;
            double dayPrice = basePrice * (1 + change);
            entries.add(new Entry(i, (float) dayPrice));

            // Update base for next day (slight trend)
            basePrice = dayPrice;
        }

        return entries;
    }

    private String formatLargeNumberUsdt(double number) {
        if (number >= 1_000_000_000_000L) {
            return String.format(Locale.US, "$ %.1fT", number / 1_000_000_000_000.0);
        } else if (number >= 1_000_000_000) {
            return String.format(Locale.US, "$ %.1fB", number / 1_000_000_000.0);
        } else if (number >= 1_000_000) {
            return String.format(Locale.US, "$ %.1fM", number / 1_000_000.0);
        } else if (number >= 1_000) {
            return String.format(Locale.US, "$ %.1fK", number / 1_000.0);
        }
        return formatUsdt(number);
    }

    private void analyzeInvestment() {
        if (cashflowData == null) {
            Toast.makeText(this, "Cashflow belum siap, coba lagi sebentar", Toast.LENGTH_SHORT).show();
            ensureCashflowDataForAnalysis();
            return;
        }
        if (cashflowData.getEmergencyFund() <= 0) {
            Toast.makeText(this, "Cashflow tidak cukup untuk analisis", Toast.LENGTH_SHORT).show();
            return;
        }

        android.content.Intent intent = new android.content.Intent(this, ResultActivity.class);
        intent.putExtra("cashflow_data", cashflowData);
        intent.putExtra("asset_id", assetId);
        intent.putExtra("asset_symbol", assetSymbol);
        intent.putExtra("asset_name", assetName);
        intent.putExtra("asset_type", assetType);
        intent.putExtra("asset_price", assetPrice);
        intent.putExtra("purchase_amount", 1.0);
        if (usdToIdrRate != null) {
            intent.putExtra("usd_to_idr_rate", usdToIdrRate);
        }
        startActivity(intent);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
