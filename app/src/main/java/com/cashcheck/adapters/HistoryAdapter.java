package com.cashcheck.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.cashcheck.R;
import com.cashcheck.models.InvestmentHistoryRecord;
import com.cashcheck.utils.CurrencyFormatter;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    private final List<InvestmentHistoryRecord> items;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy, HH:mm", new Locale("id", "ID"));

    public HistoryAdapter(List<InvestmentHistoryRecord> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        InvestmentHistoryRecord record = items.get(position);
        holder.bind(record);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivVerdictIcon;
        private final TextView tvAssetName, tvVerdict, tvAmount, tvRatio, tvDate;
        private final View cardContainer;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivVerdictIcon = itemView.findViewById(R.id.ivVerdictIcon);
            tvAssetName = itemView.findViewById(R.id.tvAssetName);
            tvVerdict = itemView.findViewById(R.id.tvVerdict);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvRatio = itemView.findViewById(R.id.tvRatio);
            tvDate = itemView.findViewById(R.id.tvDate);
            cardContainer = itemView.findViewById(R.id.cardContainer);
        }

        void bind(InvestmentHistoryRecord record) {
            // Asset name
            String displayName = record.getDisplayName();
            if (displayName == null || displayName.isEmpty()) {
                displayName = record.getBaseSymbol();
            }
            tvAssetName.setText(displayName + " (" + record.getBaseSymbol() + ")");

            // Amount
            tvAmount.setText(CurrencyFormatter.formatRupiah(record.getApproxIdr()));

            // Ratio
            String ratioText = record.getRatioPercent() != null ? record.getRatioPercent() + "%" : "-";
            tvRatio.setText("Rasio: " + ratioText);

            // Date
            if (record.getCreatedAt() > 0) {
                tvDate.setText(dateFormat.format(new Date(record.getCreatedAt())));
            } else {
                tvDate.setText("-");
            }

            // Verdict styling
            String verdict = record.getVerdict();
            int iconRes, colorRes, bgColorRes;
            String verdictText;

            if ("SAFE".equals(verdict)) {
                iconRes = R.drawable.ic_check_circle;
                colorRes = R.color.verdict_safe;
                bgColorRes = R.color.verdict_safe_light;
                verdictText = "AMAN";
            } else if ("CAUTION".equals(verdict)) {
                iconRes = R.drawable.ic_warning;
                colorRes = R.color.verdict_caution;
                bgColorRes = R.color.verdict_caution_light;
                verdictText = "HATI-HATI";
            } else {
                iconRes = R.drawable.ic_cancel;
                colorRes = R.color.verdict_danger;
                bgColorRes = R.color.verdict_danger_light;
                verdictText = "JANGAN";
            }

            ivVerdictIcon.setImageResource(iconRes);
            ivVerdictIcon.setColorFilter(ContextCompat.getColor(itemView.getContext(), colorRes));
            tvVerdict.setText(verdictText);
            tvVerdict.setTextColor(ContextCompat.getColor(itemView.getContext(), colorRes));
        }
    }
}
