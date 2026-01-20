package com.cashcheck.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cashcheck.R;
import com.cashcheck.models.Transaction;
import com.cashcheck.utils.CurrencyFormatter;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {
    
    public interface OnTransactionDeleteListener {
        void onDelete(Transaction transaction);
    }
    
    private final List<Transaction> items;
    private final OnTransactionDeleteListener deleteListener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy, HH:mm", new Locale("id"));

    public TransactionAdapter(List<Transaction> items, OnTransactionDeleteListener listener) {
        this.items = items;
        this.deleteListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Transaction t = items.get(position);
        holder.tvDescription.setText(t.getDescription());
        holder.tvCategory.setText(t.getCategoryDisplayName());
        holder.tvDate.setText(dateFormat.format(new Date(t.getTimestamp())));

        String prefix = t.isIncome() ? "+ " : "- ";
        holder.tvAmount.setText(prefix + CurrencyFormatter.formatRupiah(t.getAmount()));

        int color = t.isIncome() ? 
                holder.itemView.getContext().getColor(R.color.income) : 
                holder.itemView.getContext().getColor(R.color.expense);
        holder.tvAmount.setTextColor(color);

        holder.itemView.setOnLongClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onDelete(t);
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDescription, tvAmount, tvDate, tvCategory;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvCategory = itemView.findViewById(R.id.tvCategory);
        }
    }
}
