package com.cashcheck.ui.bottomsheet;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.cashcheck.R;
import com.cashcheck.firebase.FirebaseHelper;
import com.cashcheck.models.Transaction;
import com.cashcheck.ui.widgets.RupiahTextWatcher;
import com.cashcheck.utils.ErrorMapper;
import com.cashcheck.utils.MoneyParser;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class AddTransactionBottomSheet extends BottomSheetDialogFragment {

    private static final long MAX_AMOUNT = 999_999_999_999L;

    private MaterialButtonToggleGroup toggleType;
    private MaterialButton btnIncome, btnExpense;
    private TextInputLayout tilCategory, tilDescription, tilAmount;
    private MaterialAutoCompleteTextView actvCategory;
    private TextInputEditText etDescription, etAmount;
    private MaterialButton btnCancel, btnSave;
    private ImageButton btnClose;

    private FirebaseHelper firebaseHelper;
    private boolean isIncome = true;
    private long currentAmountValue = 0;
    private RupiahTextWatcher rupiahTextWatcher;
    private OnTransactionSavedListener listener;

    public interface OnTransactionSavedListener {
        void onTransactionSaved();
    }

    public void setOnTransactionSavedListener(OnTransactionSavedListener listener) {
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
        return inflater.inflate(R.layout.bs_add_transaction, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        firebaseHelper = FirebaseHelper.getInstance();
        initViews(view);
        setupTypeToggle();
        setupCategoryDropdown();
        setupAmountFormatter();
        setupValidation();
        setupButtons();
    }

    private void initViews(View view) {
        toggleType = view.findViewById(R.id.toggleType);
        btnIncome = view.findViewById(R.id.btnIncome);
        btnExpense = view.findViewById(R.id.btnExpense);
        tilCategory = view.findViewById(R.id.tilCategory);
        tilDescription = view.findViewById(R.id.tilDescription);
        tilAmount = view.findViewById(R.id.tilAmount);
        actvCategory = view.findViewById(R.id.actvCategory);
        etDescription = view.findViewById(R.id.etDescription);
        etAmount = view.findViewById(R.id.etAmount);
        btnCancel = view.findViewById(R.id.btnCancel);
        btnSave = view.findViewById(R.id.btnSave);
        btnClose = view.findViewById(R.id.btnClose);

        // Default: income selected
        toggleType.check(R.id.btnIncome);
    }

    private void setupTypeToggle() {
        toggleType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                isIncome = (checkedId == R.id.btnIncome);
                updateCategoryDropdown();
                updateButtonStyles();
            }
        });
    }

    private void updateButtonStyles() {
        if (isIncome) {
            btnIncome.setStrokeColorResource(R.color.income);
            btnIncome.setTextColor(getResources().getColor(R.color.income, null));
            btnExpense.setStrokeColorResource(R.color.outline);
            btnExpense.setTextColor(getResources().getColor(R.color.text_secondary, null));
        } else {
            btnExpense.setStrokeColorResource(R.color.expense);
            btnExpense.setTextColor(getResources().getColor(R.color.expense, null));
            btnIncome.setStrokeColorResource(R.color.outline);
            btnIncome.setTextColor(getResources().getColor(R.color.text_secondary, null));
        }
    }

    private void setupCategoryDropdown() {
        updateCategoryDropdown();
    }

    private void updateCategoryDropdown() {
        Transaction.Category[] categories = isIncome ?
                Transaction.getIncomeCategories() : Transaction.getExpenseCategories();

        String[] names = new String[categories.length];
        for (int i = 0; i < categories.length; i++) {
            names[i] = categories[i].getDisplayName();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                names
        );
        actvCategory.setAdapter(adapter);
        actvCategory.setText("", false);
    }

    private void setupAmountFormatter() {
        rupiahTextWatcher = new RupiahTextWatcher(etAmount, value -> {
            currentAmountValue = value;
            validateForm();
        });
        etAmount.addTextChangedListener(rupiahTextWatcher);
    }

    private void setupValidation() {
        actvCategory.setOnItemClickListener((parent, view, position, id) -> {
            tilCategory.setError(null);
            validateForm();
        });
    }

    private void validateForm() {
        boolean isValid = true;

        // Category validation
        String category = actvCategory.getText().toString().trim();
        if (category.isEmpty()) {
            isValid = false;
        }

        // Amount validation using long
        if (currentAmountValue <= 0) {
            isValid = false;
        } else if (currentAmountValue > MAX_AMOUNT) {
            isValid = false;
        }

        btnSave.setEnabled(isValid);
    }

    private void setupButtons() {
        btnClose.setOnClickListener(v -> dismiss());
        btnCancel.setOnClickListener(v -> dismiss());
        btnSave.setOnClickListener(v -> saveTransaction());

        updateButtonStyles();
    }

    private void saveTransaction() {
        String categoryName = actvCategory.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        // Validate amount using long value
        String amountError = MoneyParser.validateAmount(currentAmountValue);
        if (amountError != null) {
            tilAmount.setError(amountError);
            return;
        }
        tilAmount.setError(null);

        // Find category
        Transaction.Category[] categories = isIncome ?
                Transaction.getIncomeCategories() : Transaction.getExpenseCategories();
        Transaction.Category selectedCategory = null;

        for (Transaction.Category cat : categories) {
            if (cat.getDisplayName().equals(categoryName)) {
                selectedCategory = cat;
                break;
            }
        }

        if (selectedCategory == null) {
            tilCategory.setError(getString(R.string.error_category_required));
            return;
        }
        tilCategory.setError(null);

        // Create transaction with long amount
        Transaction.Type type = isIncome ? Transaction.Type.INCOME : Transaction.Type.EXPENSE;
        String desc = description.isEmpty() ? categoryName : description;
        Transaction transaction = new Transaction(desc, (double) currentAmountValue, type, selectedCategory);

        // Disable save button
        btnSave.setEnabled(false);
        btnSave.setText(R.string.btn_saving);

        // Save to Firebase
        firebaseHelper.saveTransaction(transaction, new FirebaseHelper.OnTransactionListener() {
            @Override
            public void onSuccess() {
                if (getContext() == null) return;

                if (listener != null) {
                    listener.onTransactionSaved();
                }

                dismiss();
            }

            @Override
            public void onError(String error) {
                if (getContext() == null) return;

                btnSave.setEnabled(true);
                btnSave.setText(R.string.btn_save);

                View view = getView();
                if (view != null) {
                    String userMessage = ErrorMapper.mapFirebaseError(error);
                    Snackbar.make(view, userMessage, Snackbar.LENGTH_SHORT).show();
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        // Remove TextWatcher to prevent memory leak
        if (etAmount != null && rupiahTextWatcher != null) {
            etAmount.removeTextChangedListener(rupiahTextWatcher);
        }
        rupiahTextWatcher = null;
        listener = null;
        super.onDestroyView();
    }

    public static String TAG = "AddTransactionBottomSheet";
}
