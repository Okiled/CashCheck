package com.cashcheck.ui.bottomsheet;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.cashcheck.R;
import com.cashcheck.firebase.FirebaseHelper;
import com.cashcheck.models.BudgetCategory;
import com.cashcheck.ui.widgets.RupiahTextWatcher;
import com.cashcheck.utils.MoneyParser;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class EditBudgetBottomSheet extends BottomSheetDialogFragment {

    public static final String TAG = "EditBudgetBottomSheet";

    private static final String ARG_CATEGORY_ID = "category_id";
    private static final String ARG_CATEGORY_NAME = "category_name";
    private static final String ARG_CURRENT_LIMIT = "current_limit";
    private static final String ARG_RECOMMENDED = "recommended";
    private static final String ARG_MONTH_KEY = "month_key";
    private static final String ARG_ROLLOVER = "rollover";

    private TextView tvCategoryName, tvRecommended;
    private TextInputLayout tilLimit;
    private TextInputEditText etLimit;
    private SwitchMaterial switchRollover;
    private MaterialButton btnCancel, btnSave;

    private RupiahTextWatcher rupiahTextWatcher;
    private long currentLimitValue = 0;
    private OnBudgetSavedListener listener;

    public interface OnBudgetSavedListener {
        void onBudgetSaved(BudgetCategory budget);
    }

    public static EditBudgetBottomSheet newInstance(String categoryId, String categoryName,
                                                     long currentLimit, long recommended,
                                                     String monthKey, boolean rollover) {
        EditBudgetBottomSheet sheet = new EditBudgetBottomSheet();
        Bundle args = new Bundle();
        args.putString(ARG_CATEGORY_ID, categoryId);
        args.putString(ARG_CATEGORY_NAME, categoryName);
        args.putLong(ARG_CURRENT_LIMIT, currentLimit);
        args.putLong(ARG_RECOMMENDED, recommended);
        args.putString(ARG_MONTH_KEY, monthKey);
        args.putBoolean(ARG_ROLLOVER, rollover);
        sheet.setArguments(args);
        return sheet;
    }

    public void setOnBudgetSavedListener(OnBudgetSavedListener listener) {
        this.listener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NORMAL, R.style.Theme_CashCheck_BottomSheet);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bs_edit_budget, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
        setupData();
        setupAmountFormatter();
        setupButtons();
    }

    private void initViews(View view) {
        tvCategoryName = view.findViewById(R.id.tvCategoryName);
        tvRecommended = view.findViewById(R.id.tvRecommended);
        tilLimit = view.findViewById(R.id.tilLimit);
        etLimit = view.findViewById(R.id.etLimit);
        switchRollover = view.findViewById(R.id.switchRollover);
        btnCancel = view.findViewById(R.id.btnCancel);
        btnSave = view.findViewById(R.id.btnSave);
    }

    private void setupData() {
        Bundle args = getArguments();
        if (args == null) return;

        String categoryName = args.getString(ARG_CATEGORY_NAME, "");
        long currentLimit = args.getLong(ARG_CURRENT_LIMIT, 0);
        long recommended = args.getLong(ARG_RECOMMENDED, 0);
        boolean rollover = args.getBoolean(ARG_ROLLOVER, false);

        tvCategoryName.setText(categoryName);
        switchRollover.setChecked(rollover);

        if (recommended > 0) {
            tvRecommended.setText("Rekomendasi dari 3 bulan terakhir: " +
                    MoneyParser.formatIdr(recommended));
            tvRecommended.setVisibility(View.VISIBLE);
        }

        // Pre-fill current limit
        if (currentLimit > 0) {
            currentLimitValue = currentLimit;
        }
    }

    private void setupAmountFormatter() {
        rupiahTextWatcher = new RupiahTextWatcher(etLimit, value -> {
            currentLimitValue = value;
            validateForm();
        });
        etLimit.addTextChangedListener(rupiahTextWatcher);

        // Set initial value if exists
        Bundle args = getArguments();
        if (args != null) {
            long currentLimit = args.getLong(ARG_CURRENT_LIMIT, 0);
            if (currentLimit > 0) {
                rupiahTextWatcher.setValue(currentLimit);
            }
        }
    }

    private void validateForm() {
        boolean isValid = currentLimitValue > 0;
        btnSave.setEnabled(isValid);
    }

    private void setupButtons() {
        btnCancel.setOnClickListener(v -> dismiss());
        btnSave.setOnClickListener(v -> saveBudget());
    }

    private void saveBudget() {
        Bundle args = getArguments();
        if (args == null) return;

        String categoryId = args.getString(ARG_CATEGORY_ID);
        String monthKey = args.getString(ARG_MONTH_KEY);

        if (categoryId == null || monthKey == null) {
            showError("Data tidak valid");
            return;
        }

        if (currentLimitValue <= 0) {
            tilLimit.setError("Limit harus lebih dari 0");
            return;
        }
        tilLimit.setError(null);

        // Create budget object
        BudgetCategory budget = new BudgetCategory(categoryId, currentLimitValue);
        budget.setRollover(switchRollover.isChecked());
        budget.setCategoryDisplayName(args.getString(ARG_CATEGORY_NAME));

        // Disable button
        btnSave.setEnabled(false);
        btnSave.setText("Menyimpan...");

        // Save to Firebase
        FirebaseHelper.getInstance().saveBudget(monthKey, budget,
                new FirebaseHelper.OnBudgetSaveListener() {
                    @Override
                    public void onSuccess() {
                        if (getContext() == null) return;

                        if (listener != null) {
                            listener.onBudgetSaved(budget);
                        }
                        dismiss();
                    }

                    @Override
                    public void onError(String error) {
                        if (getContext() == null) return;

                        btnSave.setEnabled(true);
                        btnSave.setText("Simpan");
                        showError("Gagal menyimpan: " + error);
                    }
                });
    }

    private void showError(String message) {
        View view = getView();
        if (view != null) {
            Snackbar.make(view, message, Snackbar.LENGTH_SHORT).show();
        }
    }
}
