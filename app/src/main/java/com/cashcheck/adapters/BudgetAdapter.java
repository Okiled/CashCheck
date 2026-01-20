package com.cashcheck.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.cashcheck.R;
import com.cashcheck.models.BudgetCategory;
import com.cashcheck.utils.MoneyParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.BudgetViewHolder> {

    private List<BudgetCategory> budgetList = new ArrayList<>();
    private OnBudgetClickListener listener;

    public interface OnBudgetClickListener {
        void onEditClick(BudgetCategory budget, int position);
    }

    public BudgetAdapter(OnBudgetClickListener listener) {
        this.listener = listener;
    }

    public void setBudgets(List<BudgetCategory> newBudgets) {
        DiffUtil.DiffResult result = DiffUtil.calculateDiff(new BudgetDiffCallback(budgetList, newBudgets));
        budgetList = new ArrayList<>(newBudgets);
        result.dispatchUpdatesTo(this);
    }

    @NonNull
    @Override
    public BudgetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_budget_category, parent, false);
        return new BudgetViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BudgetViewHolder holder, int position) {
        holder.bind(budgetList.get(position), position);
    }

    @Override
    public int getItemCount() {
        return budgetList.size();
    }

    class BudgetViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvCategoryName, tvSpent, tvStatus, tvOverBudget;
        private final ProgressBar progressBudget;
        private final ImageButton btnEdit;

        BudgetViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategoryName = itemView.findViewById(R.id.tvCategoryName);
            tvSpent = itemView.findViewById(R.id.tvSpent);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvOverBudget = itemView.findViewById(R.id.tvOverBudget);
            progressBudget = itemView.findViewById(R.id.progressBudget);
            btnEdit = itemView.findViewById(R.id.btnEdit);
        }

        void bind(BudgetCategory budget, int position) {
            // Category name
            String displayName = budget.getCategoryDisplayName();
            if (displayName == null || displayName.isEmpty()) {
                displayName = budget.getCategoryId();
            }
            tvCategoryName.setText(displayName);

            // Spent / Limit
            String spentText = MoneyParser.formatIdr(budget.getSpentIdr()) +
                    " / " + MoneyParser.formatIdr(budget.getLimitIdr());
            tvSpent.setText(spentText);

            // Progress
            int percent = budget.getProgressPercent();
            progressBudget.setProgress(Math.min(percent, 100));
            tvStatus.setText(percent + "%");

            // Status color
            BudgetCategory.BudgetStatus status = budget.getStatus();
            int progressDrawable;
            int statusColor;

            switch (status) {
                case DANGER:
                    progressDrawable = R.drawable.bg_progress_danger;
                    statusColor = 0xFFF44336;
                    tvOverBudget.setVisibility(View.VISIBLE);
                    break;
                case WARNING:
                    progressDrawable = R.drawable.bg_progress_warning;
                    statusColor = 0xFFFF9800;
                    tvOverBudget.setVisibility(View.GONE);
                    break;
                default:
                    progressDrawable = R.drawable.bg_progress_budget;
                    statusColor = 0xFF4CAF50;
                    tvOverBudget.setVisibility(View.GONE);
                    break;
            }

            progressBudget.setProgressDrawable(
                    itemView.getContext().getDrawable(progressDrawable));
            tvStatus.setTextColor(statusColor);

            // Edit button
            btnEdit.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onEditClick(budget, position);
                }
            });
        }
    }

    private static class BudgetDiffCallback extends DiffUtil.Callback {
        private final List<BudgetCategory> oldList;
        private final List<BudgetCategory> newList;

        BudgetDiffCallback(List<BudgetCategory> oldList, List<BudgetCategory> newList) {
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
            return Objects.equals(oldList.get(oldPos).getCategoryId(),
                    newList.get(newPos).getCategoryId());
        }

        @Override
        public boolean areContentsTheSame(int oldPos, int newPos) {
            BudgetCategory oldItem = oldList.get(oldPos);
            BudgetCategory newItem = newList.get(newPos);
            return oldItem.getLimitIdr() == newItem.getLimitIdr()
                    && oldItem.getSpentIdr() == newItem.getSpentIdr();
        }
    }
}
