package com.cashcheck.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cashcheck.R;
import com.cashcheck.activities.AssetDetailActivity;
import com.cashcheck.adapters.AssetAdapter;
import com.cashcheck.api.ApiClient;
import com.cashcheck.api.BinanceApi;
import com.cashcheck.firebase.FirebaseHelper;
import com.cashcheck.models.Asset;
import com.cashcheck.models.CashflowData;
import com.cashcheck.models.Transaction;
import com.cashcheck.utils.CashflowCalculator;
import com.cashcheck.utils.CurrencyFormatter;
import com.cashcheck.utils.ErrorMapper;
import com.cashcheck.utils.NetworkMonitor;
import com.cashcheck.utils.PreferencesManager;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class InvestFragment extends Fragment implements AssetAdapter.OnAssetClickListener {

    private static final String TAG = "InvestFragment";
    private static final long STALE_THRESHOLD_MS = 5 * 60 * 1000; // 5 minutes

    private RecyclerView rvAssets;
    private ProgressBar progressBar;
    private TextView tvFreeCashflow, tvMaxInvest;
    private TextView tvMonthlyCashflow;
    private EditText etSearch;
    private LinearLayout layoutDataInfo, layoutStaleBanner;
    private TextView tvDataSource, tvLastUpdated;
    private ImageButton btnRefresh;

    private AssetAdapter adapter;
    private List<Asset> cryptoAssets = new ArrayList<>();
    private List<Asset> filteredAssets = new ArrayList<>();

    private Double usdToIdrRate = null;
    private CashflowData currentCashflowData = null;
    private long lastUpdateTimestamp = 0;
    private String currentDataSource = "Binance";
    private NetworkMonitor networkMonitor;

    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_invest, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        try {
            networkMonitor = NetworkMonitor.getInstance(requireContext());
            initViews(view);
            setupRecyclerView();
            setupSearch();
            setupRefreshButton();
            observeNetwork();
            updateCashflowInfo();
            loadFxRateAndCryptoData();
        } catch (Exception e) {
            Log.e(TAG, "Error in onViewCreated", e);
        }
    }

    private void initViews(View view) {
        rvAssets = view.findViewById(R.id.rvAssets);
        progressBar = view.findViewById(R.id.progressBar);
        tvFreeCashflow = view.findViewById(R.id.tvFreeCashflow);
        tvMaxInvest = view.findViewById(R.id.tvMaxInvest);
        tvMonthlyCashflow = view.findViewById(R.id.tvMonthlyCashflow);
        etSearch = view.findViewById(R.id.etSearch);
        layoutDataInfo = view.findViewById(R.id.layoutDataInfo);
        layoutStaleBanner = view.findViewById(R.id.layoutStaleBanner);
        tvDataSource = view.findViewById(R.id.tvDataSource);
        tvLastUpdated = view.findViewById(R.id.tvLastUpdated);
        btnRefresh = view.findViewById(R.id.btnRefresh);
    }

    private void setupRefreshButton() {
        if (btnRefresh != null) {
            btnRefresh.setOnClickListener(v -> {
                if (!networkMonitor.isOnline()) {
                    showSnackbar(ErrorMapper.ERROR_NO_INTERNET);
                    return;
                }
                loadFxRateAndCryptoData();
            });
        }
    }

    private void observeNetwork() {
        networkMonitor.getIsOnlineLiveData().observe(getViewLifecycleOwner(), isOnline -> {
            updateStaleBanner();
        });
    }

    private void updateDataInfoUI() {
        if (layoutDataInfo == null) return;

        layoutDataInfo.setVisibility(View.VISIBLE);

        if (tvDataSource != null) {
            tvDataSource.setText(currentDataSource);
            tvDataSource.setBackgroundResource(
                    currentDataSource.equals("Binance") ? R.drawable.bg_badge_primary : R.drawable.bg_badge_fallback
            );
        }

        if (tvLastUpdated != null) {
            tvLastUpdated.setText(getRelativeTimeString(lastUpdateTimestamp));
        }
    }

    private void updateStaleBanner() {
        if (layoutStaleBanner == null) return;

        boolean isOnline = networkMonitor.isOnline();
        boolean isStale = (System.currentTimeMillis() - lastUpdateTimestamp) > STALE_THRESHOLD_MS;

        if (!isOnline || (isStale && lastUpdateTimestamp > 0)) {
            layoutStaleBanner.setVisibility(View.VISIBLE);
        } else {
            layoutStaleBanner.setVisibility(View.GONE);
        }
    }

    private String getRelativeTimeString(long timestamp) {
        if (timestamp == 0) return "";

        long diff = System.currentTimeMillis() - timestamp;
        long seconds = diff / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;

        if (seconds < 60) {
            return "Updated just now";
        } else if (minutes < 60) {
            return "Updated " + minutes + "m ago";
        } else if (hours < 24) {
            return "Updated " + hours + "h ago";
        } else {
            return "Updated >1d ago";
        }
    }

    private void showSnackbar(String message) {
        View view = getView();
        if (view != null) {
            Snackbar.make(view, message, Snackbar.LENGTH_SHORT).show();
        }
    }

    private void setupRecyclerView() {
        adapter = new AssetAdapter(this);
        rvAssets.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvAssets.setAdapter(adapter);
    }

    private void setupSearch() {
        if (etSearch == null)
            return;

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterAssets(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void updateCashflowInfo() {
        FirebaseHelper firebaseHelper = FirebaseHelper.getInstance();

        if (firebaseHelper == null) {
            if (tvFreeCashflow != null)
                tvFreeCashflow.setText("Rp 0");
            if (tvMaxInvest != null)
                tvMaxInvest.setText("Rp 0");
            if (tvMonthlyCashflow != null)
                tvMonthlyCashflow.setText("Cashflow bulan ini: Rp 0");
            currentCashflowData = null;
            return;
        }

        if (!firebaseHelper.isAuthenticated()) {
            firebaseHelper.signInAnonymously(new FirebaseHelper.OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    updateCashflowInfo();
                }

                @Override
                public void onError(String error) {
                    Log.w(TAG, "Anonymous sign-in failed: " + error);
                    if (tvFreeCashflow != null)
                        tvFreeCashflow.setText("Rp 0");
                    if (tvMaxInvest != null)
                        tvMaxInvest.setText("Rp 0");
                    if (tvMonthlyCashflow != null)
                        tvMonthlyCashflow.setText("Cashflow bulan ini: Rp 0");
                    currentCashflowData = null;
                }
            });
            return;
        }

        firebaseHelper.loadCurrentBalance(new FirebaseHelper.OnCurrentBalanceListener() {
            @Override
            public void onSuccess(double balance, long setAtMs) {
                firebaseHelper.loadTransactionsSince(setAtMs, new FirebaseHelper.OnTransactionsLoadListener() {
                    @Override
                    public void onSuccess(List<Transaction> transactions) {
                        background.execute(() -> {
                            double currentBalance = CashflowCalculator.computeCurrentBalance(balance, setAtMs, transactions);
                            mainHandler.post(() -> {
                                if (!isAdded()) return;
                                loadMonthlyAndUpdateUI(firebaseHelper, currentBalance);
                            });
                        });
                    }

                    @Override
                    public void onError(String error) {
                        Log.e(TAG, "Error loading transactions: " + error);
                        loadMonthlyAndUpdateUI(firebaseHelper, 0);
                    }
                });
            }

            @Override
            public void onError(String error) {
                // Balance not set -> fallback: treat current balance as net all-time.
                firebaseHelper.loadAllTransactions(new FirebaseHelper.OnTransactionsLoadListener() {
                    @Override
                    public void onSuccess(List<Transaction> transactions) {
                        background.execute(() -> {
                            CashflowData net = CashflowCalculator.buildCashflowDataFromTransactions(transactions);
                            mainHandler.post(() -> {
                                if (!isAdded()) return;
                                loadMonthlyAndUpdateUI(firebaseHelper, net.getFreeCashflow());
                            });
                        });
                    }

                    @Override
                    public void onError(String error) {
                        Log.e(TAG, "Error loading cashflow: " + error);
                        if (tvFreeCashflow != null)
                            tvFreeCashflow.setText("Rp 0");
                        if (tvMaxInvest != null)
                            tvMaxInvest.setText("Rp 0");
                        if (tvMonthlyCashflow != null)
                            tvMonthlyCashflow.setText("Cashflow bulan ini: Rp 0");
                        currentCashflowData = null;
                    }
                });
            }
        });
    }

    private void loadMonthlyAndUpdateUI(FirebaseHelper firebaseHelper, double currentBalance) {
        if (getContext() == null)
            return;

        firebaseHelper.loadTransactionsForCurrentMonth(new FirebaseHelper.OnTransactionsLoadListener() {
            @Override
            public void onSuccess(List<Transaction> transactions) {
                background.execute(() -> {
                    CashflowData month = CashflowCalculator.buildCashflowDataFromTransactions(transactions);
                    month.setEmergencyFund(Math.max(0, currentBalance));

                    double monthlyNet = month.getFreeCashflow();
                    double maxInvest = Math.min(Math.max(0, currentBalance) * 0.20, Math.max(0, monthlyNet) * 0.30);

                    mainHandler.post(() -> {
                        if (!isAdded()) return;
                        currentCashflowData = month;

                        if (tvFreeCashflow != null) {
                            tvFreeCashflow.setText(CurrencyFormatter.formatRupiah(currentBalance));
                        }
                        if (tvMonthlyCashflow != null) {
                            tvMonthlyCashflow.setText("Cashflow bulan ini: " + CurrencyFormatter.formatRupiah(monthlyNet));
                        }
                        if (tvMaxInvest != null) {
                            tvMaxInvest.setText(CurrencyFormatter.formatRupiah(maxInvest));
                        }
                    });
                });
            }

            @Override
            public void onError(String error) {
                currentCashflowData = CashflowCalculator.buildCashflowDataForCurrentBalance(Math.max(0, currentBalance));

                double maxInvest = Math.max(0, currentBalance) * 0.20;

                if (tvFreeCashflow != null) {
                    tvFreeCashflow.setText(CurrencyFormatter.formatRupiah(currentBalance));
                }
                if (tvMonthlyCashflow != null) {
                    tvMonthlyCashflow.setText("Cashflow bulan ini: Rp 0");
                }
                if (tvMaxInvest != null) {
                    tvMaxInvest.setText(CurrencyFormatter.formatRupiah(maxInvest));
                }
            }
        });
    }

    private void loadFxRateAndCryptoData() {
        if (progressBar != null)
            progressBar.setVisibility(View.VISIBLE);

        PreferencesManager prefs = PreferencesManager.getInstance(requireContext());
        prefs.getUsdToIdrRate((rate, date, source) -> {
            if (getContext() == null) return;

            usdToIdrRate = rate;
            if (rate != null) {
                Log.d(TAG, "FX Rate USD/IDR: " + rate + " (source: " + source + ", date: " + date + ")");
            } else {
                Log.w(TAG, "FX Rate unavailable - IDR estimates will be hidden");
            }
            adapter.setUsdToIdr(usdToIdrRate);
            loadCryptoData();
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        background.shutdownNow();
    }

    private void loadCryptoData() {
        Log.d(TAG, "Loading crypto data from Binance API...");

        try {
            BinanceApi api = ApiClient.getBinanceApi();

            api.get24hrTickers().enqueue(new Callback<List<BinanceApi.BinanceTicker>>() {
                @Override
                public void onResponse(Call<List<BinanceApi.BinanceTicker>> call,
                        Response<List<BinanceApi.BinanceTicker>> response) {
                    if (getContext() == null)
                        return;
                    if (progressBar != null)
                        progressBar.setVisibility(View.GONE);

                    Log.d(TAG, "API Response: " + response.code());

                    if (response.isSuccessful() && response.body() != null) {
                        cryptoAssets.clear();
                        List<BinanceApi.BinanceTicker> tickers = response.body();

                        for (String symbol : ApiClient.CRYPTO_SYMBOLS) {
                            for (BinanceApi.BinanceTicker ticker : tickers) {
                                if (symbol.equals(ticker.symbol)) {
                                    double priceUsdt = ticker.getLastPriceDouble();
                                    double change24h = ticker.getPriceChangePercentDouble();

                                    String baseSymbol = symbol.replace("USDT", "");
                                    String name = getName(baseSymbol);

                                    Log.d(TAG, baseSymbol + " = $" + priceUsdt + " USDT (" + change24h + "%)");

                                    Asset asset = new Asset(symbol, baseSymbol, name, Asset.AssetType.CRYPTO, priceUsdt);
                                    asset.setPriceChange(change24h);
                                    cryptoAssets.add(asset);
                                    break;
                                }
                            }
                        }

                        filteredAssets.clear();
                        filteredAssets.addAll(cryptoAssets);
                        adapter.setAssets(filteredAssets);

                        // Update trust layer UI
                        currentDataSource = "Binance";
                        lastUpdateTimestamp = System.currentTimeMillis();
                        updateDataInfoUI();
                        updateStaleBanner();

                        Log.d(TAG, "Loaded " + cryptoAssets.size() + " crypto prices from Binance");
                    } else {
                        Log.e(TAG, "API Error: " + response.code());
                        showSnackbar(ErrorMapper.mapHttpCode(response.code()));
                    }
                }

                @Override
                public void onFailure(Call<List<BinanceApi.BinanceTicker>> call, Throwable t) {
                    if (getContext() == null)
                        return;
                    if (progressBar != null)
                        progressBar.setVisibility(View.GONE);
                    Log.e(TAG, "Network Error: " + t.getMessage(), t);
                    showSnackbar(ErrorMapper.mapError(t));
                    updateStaleBanner();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error: " + e.getMessage(), e);
            if (progressBar != null)
                progressBar.setVisibility(View.GONE);
            showSnackbar(ErrorMapper.ERROR_UNKNOWN);
        }
    }

    private void filterAssets(String query) {
        filteredAssets.clear();

        if (query.isEmpty()) {
            filteredAssets.addAll(cryptoAssets);
        } else {
            String lowerQuery = query.toLowerCase();
            for (Asset asset : cryptoAssets) {
                if (asset.getName().toLowerCase().contains(lowerQuery) ||
                        asset.getSymbol().toLowerCase().contains(lowerQuery)) {
                    filteredAssets.add(asset);
                }
            }
        }

        adapter.setAssets(filteredAssets);
    }

    private String getName(String symbol) {
        switch (symbol) {
            case "BTC":
                return "Bitcoin";
            case "ETH":
                return "Ethereum";
            case "BNB":
                return "BNB";
            case "SOL":
                return "Solana";
            case "XRP":
                return "XRP";
            case "ADA":
                return "Cardano";
            case "DOGE":
                return "Dogecoin";
            case "DOT":
                return "Polkadot";
            default:
                return symbol;
        }
    }

    @Override
    public void onAssetClick(Asset asset, int position) {
        try {
            Intent intent = new Intent(requireContext(), AssetDetailActivity.class);
            intent.putExtra("asset_id", asset.getId());
            intent.putExtra("asset_symbol", asset.getSymbol());
            intent.putExtra("asset_name", asset.getName());
            intent.putExtra("asset_price", asset.getPrice());
            intent.putExtra("asset_type", asset.getType().name());
            if (usdToIdrRate != null) {
                intent.putExtra("usd_to_idr_rate", usdToIdrRate);
            }
            if (currentCashflowData != null) {
                intent.putExtra("cashflow_data", currentCashflowData);
            }
            startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Error opening detail", e);
        }
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            updateCashflowInfo();
            loadFxRateAndCryptoData();
        }
    }
}
