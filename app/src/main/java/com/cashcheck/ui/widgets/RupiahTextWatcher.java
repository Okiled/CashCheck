package com.cashcheck.ui.widgets;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import com.cashcheck.utils.MoneyParser;

import java.lang.ref.WeakReference;

/**
 * TextWatcher that formats IDR input live without cursor chaos.
 * Stores underlying long value separately.
 */
public class RupiahTextWatcher implements TextWatcher {

    private final WeakReference<EditText> editTextRef;
    private String currentFormatted = "";
    private long currentValue = 0;
    private boolean isFormatting = false;
    private OnValueChangedListener listener;

    public interface OnValueChangedListener {
        void onValueChanged(long value);
    }

    public RupiahTextWatcher(EditText editText) {
        this.editTextRef = new WeakReference<>(editText);
    }

    public RupiahTextWatcher(EditText editText, OnValueChangedListener listener) {
        this.editTextRef = new WeakReference<>(editText);
        this.listener = listener;
    }

    public void setOnValueChangedListener(OnValueChangedListener listener) {
        this.listener = listener;
    }

    public long getCurrentValue() {
        return currentValue;
    }

    public void setValue(long value) {
        EditText editText = editTextRef.get();
        if (editText == null) return;

        this.currentValue = value;
        if (value == 0) {
            this.currentFormatted = "";
            editText.setText("");
        } else {
            this.currentFormatted = MoneyParser.formatIdrNoPrefix(value);
            isFormatting = true;
            editText.setText(currentFormatted);
            editText.setSelection(currentFormatted.length());
            isFormatting = false;
        }
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
    }

    @Override
    public void afterTextChanged(Editable s) {
        if (isFormatting) return;

        EditText editText = editTextRef.get();
        if (editText == null) return;

        String input = s.toString();
        if (input.equals(currentFormatted)) return;

        isFormatting = true;

        // Parse to long
        currentValue = MoneyParser.parseIdr(input);

        // Format back
        if (currentValue == 0) {
            currentFormatted = "";
            editText.setText("");
        } else {
            currentFormatted = MoneyParser.formatIdrNoPrefix(currentValue);
            editText.setText(currentFormatted);
            editText.setSelection(currentFormatted.length());
        }

        isFormatting = false;

        // Notify listener
        if (listener != null) {
            listener.onValueChanged(currentValue);
        }
    }
}
