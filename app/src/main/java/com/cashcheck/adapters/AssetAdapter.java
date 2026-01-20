package com.cashcheck.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.cashcheck.R;
import com.cashcheck.models.Asset;
import com.cashcheck.utils.CurrencyFormatter;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class AssetAdapter extends RecyclerView.Adapter<AssetAdapter.AssetViewHolder> {

    private List<Asset> assetList;
    private OnAssetClickListener listener;
    private int selectedPosition = -1;
    private Double usdToIdr = null;

    private static final Map<String, String> CRYPTO_LOGOS = new HashMap<>();
    static {
        CRYPTO_LOGOS.put("BTC", "https://cryptologos.cc/logos/bitcoin-btc-logo.png");
        CRYPTO_LOGOS.put("ETH", "https://cryptologos.cc/logos/ethereum-eth-logo.png");
        CRYPTO_LOGOS.put("BNB", "https://cryptologos.cc/logos/bnb-bnb-logo.png");
        CRYPTO_LOGOS.put("SOL", "https://cryptologos.cc/logos/solana-sol-logo.png");
        CRYPTO_LOGOS.put("XRP", "https://cryptologos.cc/logos/xrp-xrp-logo.png");
        CRYPTO_LOGOS.put("ADA", "https://cryptologos.cc/logos/cardano-ada-logo.png");
        CRYPTO_LOGOS.put("DOGE", "https://cryptologos.cc/logos/dogecoin-doge-logo.png");
        CRYPTO_LOGOS.put("DOT", "https://cryptologos.cc/logos/polkadot-new-dot-logo.png");
    }

    public interface OnAssetClickListener {
        void onAssetClick(Asset asset, int position);
    }

    public AssetAdapter(OnAssetClickListener listener) {
        this.assetList = new ArrayList<>();
        this.listener = listener;
    }

    public void setAssets(List<Asset> newAssets) {
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new AssetDiffCallback(this.assetList, newAssets));
        this.assetList = new ArrayList<>(newAssets);
        this.selectedPosition = -1;
        diffResult.dispatchUpdatesTo(this);
    }

    public void setUsdToIdr(Double rate) {
        if (!Objects.equals(this.usdToIdr, rate)) {
            this.usdToIdr = rate;
            notifyItemRangeChanged(0, assetList.size());
        }
    }

    public void clearSelection() {
        int previousSelected = selectedPosition;
        selectedPosition = -1;
        if (previousSelected >= 0 && previousSelected < assetList.size()) {
            assetList.get(previousSelected).setSelected(false);
            notifyItemChanged(previousSelected);
        }
    }

    public Asset getSelectedAsset() {
        if (selectedPosition >= 0 && selectedPosition < assetList.size()) {
            return assetList.get(selectedPosition);
        }
        return null;
    }

    @NonNull
    @Override
    public AssetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_asset, parent, false);
        return new AssetViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AssetViewHolder holder, int position) {
        Asset asset = assetList.get(position);
        holder.bind(asset, position);
    }

    @Override
    public int getItemCount() {
        return assetList.size();
    }

    class AssetViewHolder extends RecyclerView.ViewHolder {
        private MaterialCardView cardAsset;
        private ImageView ivAssetLogo;
        private View bgCircle;
        private TextView tvAssetInitial;
        private TextView tvAssetName;
        private TextView tvAssetSymbol;
        private TextView tvAssetPrice;
        private TextView tvPriceIdr;
        private TextView tvPriceChange;
        private ImageView ivSelected;

        AssetViewHolder(@NonNull View itemView) {
            super(itemView);
            cardAsset = itemView.findViewById(R.id.cardAsset);
            ivAssetLogo = itemView.findViewById(R.id.ivAssetLogo);
            bgCircle = itemView.findViewById(R.id.bgCircle);
            tvAssetInitial = itemView.findViewById(R.id.tvAssetInitial);
            tvAssetName = itemView.findViewById(R.id.tvAssetName);
            tvAssetSymbol = itemView.findViewById(R.id.tvAssetSymbol);
            tvAssetPrice = itemView.findViewById(R.id.tvAssetPrice);
            tvPriceIdr = itemView.findViewById(R.id.tvPriceIdr);
            tvPriceChange = itemView.findViewById(R.id.tvPriceChange);
            ivSelected = itemView.findViewById(R.id.ivSelected);
        }

        void bind(Asset asset, int position) {
            tvAssetName.setText(asset.getName());
            tvAssetSymbol.setText(asset.getSymbol());

            loadCryptoLogo(asset);

            // USDT price as primary
            double priceUsdt = asset.getPrice();
            tvAssetPrice.setText(formatUsdt(priceUsdt));

            // IDR estimate as secondary (if FX rate available)
            if (usdToIdr != null && tvPriceIdr != null) {
                double priceIdr = priceUsdt * usdToIdr;
                tvPriceIdr.setText("≈ " + CurrencyFormatter.formatRupiah(priceIdr));
                tvPriceIdr.setVisibility(View.VISIBLE);
            } else if (tvPriceIdr != null) {
                tvPriceIdr.setVisibility(View.GONE);
            }

            double change = asset.getPriceChange();
            String changeText = String.format(Locale.US, "%+.2f%% (24h)", change);
            tvPriceChange.setText(changeText);

            if (change >= 0) {
                tvPriceChange.setTextColor(itemView.getContext().getColor(R.color.price_up));
            } else {
                tvPriceChange.setTextColor(itemView.getContext().getColor(R.color.price_down));
            }

            boolean isSelected = position == selectedPosition;
            asset.setSelected(isSelected);
            ivSelected.setVisibility(isSelected ? View.VISIBLE : View.GONE);

            if (isSelected) {
                cardAsset.setStrokeColor(itemView.getContext().getColor(R.color.primary));
                cardAsset.setStrokeWidth(4);
            } else {
                cardAsset.setStrokeWidth(0);
            }

            cardAsset.setOnClickListener(v -> {
                int previousSelected = selectedPosition;
                selectedPosition = position;

                if (previousSelected >= 0 && previousSelected < assetList.size()) {
                    assetList.get(previousSelected).setSelected(false);
                    notifyItemChanged(previousSelected);
                }

                asset.setSelected(true);
                notifyItemChanged(position);

                if (listener != null) {
                    listener.onAssetClick(asset, position);
                }
            });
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

        private void loadCryptoLogo(Asset asset) {
            String logoUrl = CRYPTO_LOGOS.get(asset.getSymbol());

            if (logoUrl != null) {
                tvAssetInitial.setVisibility(View.GONE);
                bgCircle.setVisibility(View.GONE);
                ivAssetLogo.setVisibility(View.VISIBLE);

                Glide.with(itemView.getContext())
                        .load(logoUrl)
                        .transform(new CircleCrop())
                        .placeholder(R.drawable.bg_circle)
                        .error(R.drawable.bg_circle)
                        .into(ivAssetLogo);
            } else {
                showInitial(asset);
            }
        }

        private void showInitial(Asset asset) {
            ivAssetLogo.setVisibility(View.GONE);
            tvAssetInitial.setVisibility(View.VISIBLE);
            bgCircle.setVisibility(View.VISIBLE);

            String initial = asset.getSymbol().length() >= 3 ? asset.getSymbol().substring(0, 3) : asset.getSymbol();
            tvAssetInitial.setText(initial);
        }
    }

    private static class AssetDiffCallback extends DiffUtil.Callback {
        private final List<Asset> oldList;
        private final List<Asset> newList;

        AssetDiffCallback(List<Asset> oldList, List<Asset> newList) {
            this.oldList = oldList;
            this.newList = newList;
        }

        @Override
        public int getOldListSize() {
            return oldList.size();
        }

        @Override
        public int getNewListSize() {
            return newList.size();
        }

        @Override
        public boolean areItemsTheSame(int oldPos, int newPos) {
            return Objects.equals(oldList.get(oldPos).getId(), newList.get(newPos).getId());
        }

        @Override
        public boolean areContentsTheSame(int oldPos, int newPos) {
            Asset oldAsset = oldList.get(oldPos);
            Asset newAsset = newList.get(newPos);
            return oldAsset.getPrice() == newAsset.getPrice()
                    && oldAsset.getPriceChange() == newAsset.getPriceChange()
                    && oldAsset.isSelected() == newAsset.isSelected();
        }
    }
}
