package com.cashcheck.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cashcheck.R;
import com.cashcheck.adapters.AssetAdapter;
import com.cashcheck.api.ApiClient;
import com.cashcheck.api.BinanceApi;
import com.cashcheck.firebase.FirebaseHelper;
import com.cashcheck.models.Asset;
import com.cashcheck.models.CashflowData;
import com.cashcheck.utils.CashflowCalculator;
import com.cashcheck.utils.CurrencyFormatter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Select Asset Activity - Screen 2
 * User selects crypto and enters purchase amount
 */
public class SelectAssetActivity extends AppCompatActivity implements AssetAdapter.OnAssetClickListener {

    private static final String TAG = "SelectAssetActivity";
    private static final double USD_TO_IDR = 16000.0;

    // UI Components
    private RecyclerView rvAssets;
    private ProgressBar progressBar;
    private LinearLayout layoutError;
    private TextView tvError;
    private MaterialButton btnRetry;
    private MaterialCardView cardSelectedAsset;
    private TextView tvSelectedAssetName, tvSelectedAssetPrice, tvTotalCost;
    private TextInputLayout tilAmount;
    private TextInputEditText etAmount;
    private ImageButton btnClearSelection;
    private MaterialButton btnAnalyze;

    // Data
    private CashflowData cashflowData;
    private Double currentBalance = null;
    private AssetAdapter adapter;
    private Asset selectedAsset;
    private List<Asset> cryptoAssets = new ArrayList<>();

    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_select_asset);

        cashflowData = (CashflowData) getIntent().getSerializableExtra("cashflow_data");
        if (cashflowData == null) {
            FirebaseHelper firebaseHelper = FirebaseHelper.getInstance();
            if (firebaseHelper == null || !firebaseHelper.isAuthenticated()) {
                Toast.makeText(this, "Error: Data cashflow tidak ditemukan", Toast.LENGTH_SHORT).show();
                finish();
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
                                                    initViews();
                                                    setupToolbar();
                                                    setupRecyclerView();
                                                    setupClickListeners();
                                                    setupAmountWatcher();
                                                    loadCryptoData();
                                                });
                                            });
                                        }

                                        @Override
                                        public void onError(String error) {
                                            cashflowData = CashflowCalculator.buildCashflowDataForCurrentBalance(Math.max(0, currentBalance));
                                            initViews();
                                            setupToolbar();
                                            setupRecyclerView();
                                            setupClickListeners();
                                            setupAmountWatcher();
                                            loadCryptoData();
                                        }
                                    });
                                });
                            });
                        }

                        @Override
                        public void onError(String error) {
                            Toast.makeText(SelectAssetActivity.this, "Error: Data cashflow tidak ditemukan", Toast.LENGTH_SHORT).show();
                            finish();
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
                                                initViews();
                                                setupToolbar();
                                                setupRecyclerView();
                                                setupClickListeners();
                                                setupAmountWatcher();
                                                loadCryptoData();
                                            });
                                        });
                                    }

                                    @Override
                                    public void onError(String error) {
                                        cashflowData = CashflowCalculator.buildCashflowDataForCurrentBalance(Math.max(0, currentBalance));
                                        initViews();
                                        setupToolbar();
                                        setupRecyclerView();
                                        setupClickListeners();
                                        setupAmountWatcher();
                                        loadCryptoData();
                                    }
                                });
                            });
                        });
                        }

                        @Override
                        public void onError(String error) {
                            Toast.makeText(SelectAssetActivity.this, "Error: Data cashflow tidak ditemukan", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    });
                }
            });
            return;
        }

        initViews();
        setupToolbar();
        setupRecyclerView();
        setupClickListeners();
        setupAmountWatcher();

        loadCryptoData();
    }

    private void initViews() {
        rvAssets = findViewById(R.id.rvAssets);
        progressBar = findViewById(R.id.progressBar);
        layoutError = findViewById(R.id.layoutError);
        tvError = findViewById(R.id.tvError);
        btnRetry = findViewById(R.id.btnRetry);
        cardSelectedAsset = findViewById(R.id.cardSelectedAsset);
        tvSelectedAssetName = findViewById(R.id.tvSelectedAssetName);
        tvSelectedAssetPrice = findViewById(R.id.tvSelectedAssetPrice);
        tvTotalCost = findViewById(R.id.tvTotalCost);
        tilAmount = findViewById(R.id.tilAmount);
        etAmount = findViewById(R.id.etAmount);
        btnClearSelection = findViewById(R.id.btnClearSelection);
        btnAnalyze = findViewById(R.id.btnAnalyze);
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void setupRecyclerView() {
        adapter = new AssetAdapter(this);
        rvAssets.setLayoutManager(new LinearLayoutManager(this));
        rvAssets.setAdapter(adapter);
    }

    private void setupClickListeners() {
        btnRetry.setOnClickListener(v -> loadCryptoData());
        btnClearSelection.setOnClickListener(v -> clearSelection());
        btnAnalyze.setOnClickListener(v -> analyzeInvestment());
    }

    private void setupAmountWatcher() {
        etAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                updateTotalCost();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        background.shutdownNow();
    }

    private void loadCryptoData() {
        showLoading();

        BinanceApi api = ApiClient.getBinanceApi();

        api.get24hrTickers().enqueue(new Callback<List<BinanceApi.BinanceTicker>>() {
            @Override
            public void onResponse(Call<List<BinanceApi.BinanceTicker>> call,
                                   Response<List<BinanceApi.BinanceTicker>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    cryptoAssets.clear();
                    List<BinanceApi.BinanceTicker> tickers = response.body();

                    for (String symbol : ApiClient.CRYPTO_SYMBOLS) {
                        for (BinanceApi.BinanceTicker ticker : tickers) {
                            if (symbol.equals(ticker.symbol)) {
                                double priceUsd = ticker.getLastPriceDouble();
                                double priceIdr = priceUsd * USD_TO_IDR;
                                double change24h = ticker.getPriceChangePercentDouble();

                                String baseSymbol = symbol.replace("USDT", "");
                                String name = getName(baseSymbol);

                                Asset asset = new Asset(symbol, baseSymbol, name, Asset.AssetType.CRYPTO, priceIdr);
                                asset.setPriceChange(change24h);
                                cryptoAssets.add(asset);
                                break;
                            }
                        }
                    }

                    adapter.setAssets(cryptoAssets);
                    showContent();
                } else {
                    Log.e(TAG, "API Error: " + response.code());
                    showError("Gagal memuat data crypto");
                }
            }

            @Override
            public void onFailure(Call<List<BinanceApi.BinanceTicker>> call, Throwable t) {
                Log.e(TAG, "Network Error: " + t.getMessage());
                showError("Network error: " + t.getMessage());
            }
        });
    }

    private String getName(String symbol) {
        switch (symbol) {
            case "BTC": return "Bitcoin";
            case "ETH": return "Ethereum";
            case "BNB": return "BNB";
            case "SOL": return "Solana";
            case "XRP": return "XRP";
            case "ADA": return "Cardano";
            case "DOGE": return "Dogecoin";
            case "DOT": return "Polkadot";
            default: return symbol;
        }
    }

    @Override
    public void onAssetClick(Asset asset, int position) {
        selectedAsset = asset;
        showSelectedAssetCard();
    }

    private void showSelectedAssetCard() {
        if (selectedAsset == null) {
            cardSelectedAsset.setVisibility(View.GONE);
            return;
        }

        cardSelectedAsset.setVisibility(View.VISIBLE);

        String displayName = selectedAsset.getName() + " (" + selectedAsset.getSymbol() + ")";
        tvSelectedAssetName.setText(displayName);
        tvSelectedAssetPrice.setText(CurrencyFormatter.formatRupiah(selectedAsset.getPrice()));

        tilAmount.setHint("Jumlah " + selectedAsset.getSymbol());

        etAmount.setText("");
        tvTotalCost.setText("Rp 0");
    }

    private void clearSelection() {
        selectedAsset = null;
        adapter.clearSelection();
        cardSelectedAsset.setVisibility(View.GONE);
        etAmount.setText("");
    }

    private void updateTotalCost() {
        if (selectedAsset == null) {
            tvTotalCost.setText("Rp 0");
            return;
        }

        double amount = parseAmount();
        if (amount > 0) {
            double totalCost = selectedAsset.calculateCost(amount);
            tvTotalCost.setText(CurrencyFormatter.formatRupiah(totalCost));
        } else {
            tvTotalCost.setText("Rp 0");
        }
    }

    private double parseAmount() {
        String text = etAmount.getText() != null ? etAmount.getText().toString().trim() : "";
        if (text.isEmpty()) {
            return 0;
        }
        try {
            return Double.parseDouble(text.replace(",", "."));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void analyzeInvestment() {
        if (selectedAsset == null) {
            Toast.makeText(this, "Pilih aset terlebih dahulu", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount = parseAmount();
        if (amount <= 0) {
            etAmount.setError("Masukkan jumlah yang valid");
            etAmount.requestFocus();
            return;
        }

        Intent intent = new Intent(this, ResultActivity.class);
        intent.putExtra("cashflow_data", cashflowData);
        intent.putExtra("asset_id", selectedAsset.getId());
        intent.putExtra("asset_symbol", selectedAsset.getSymbol());
        intent.putExtra("asset_name", selectedAsset.getName());
        intent.putExtra("asset_type", selectedAsset.getType().name());
        intent.putExtra("asset_price", selectedAsset.getPrice());
        intent.putExtra("purchase_amount", amount);
        startActivity(intent);
    }

    private void showLoading() {
        progressBar.setVisibility(View.VISIBLE);
        rvAssets.setVisibility(View.GONE);
        layoutError.setVisibility(View.GONE);
    }

    private void showContent() {
        progressBar.setVisibility(View.GONE);
        rvAssets.setVisibility(View.VISIBLE);
        layoutError.setVisibility(View.GONE);
    }

    private void showError(String message) {
        progressBar.setVisibility(View.GONE);
        rvAssets.setVisibility(View.GONE);
        layoutError.setVisibility(View.VISIBLE);
        tvError.setText(message);
    }
}
