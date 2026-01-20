package com.cashcheck;

import android.app.Application;

import com.google.firebase.database.FirebaseDatabase;

public class CashCheckApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true);
        } catch (Exception ignored) {
            // Safe to ignore: persistence can only be set once per process.
        }
    }
}
