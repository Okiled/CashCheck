package com.cashcheck.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.cashcheck.R;
import com.cashcheck.firebase.FirebaseHelper;

/**
 * Splash screen activity - Auto sign in to Firebase with timeout
 */
public class SplashActivity extends AppCompatActivity {

    private static final String TAG = "SplashActivity";
    private static final int TIMEOUT_MS = 3000; // 3 second timeout

    private boolean hasNavigated = false;
    private Handler handler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        handler = new Handler(Looper.getMainLooper());

        // Set timeout to prevent freeze
        handler.postDelayed(() -> {
            if (!hasNavigated) {
                Log.w(TAG, "Timeout - navigating anyway");
                navigateToMain();
            }
        }, TIMEOUT_MS);

        // Auto sign in to Firebase
        signInAndNavigate();
    }

    private void signInAndNavigate() {
        try {
            FirebaseHelper firebaseHelper = FirebaseHelper.getInstance();

            if (!firebaseHelper.isAvailable()) {
                Log.w(TAG, "Firebase not available");
                navigateToMain();
                return;
            }

            if (firebaseHelper.isAuthenticated()) {
                Log.d(TAG, "Already authenticated");
                navigateToMain();
                return;
            }

            firebaseHelper.signInAnonymously(new FirebaseHelper.OnAuthListener() {
                @Override
                public void onSuccess(String userId) {
                    Log.d(TAG, "Signed in: " + userId);
                    navigateToMain();
                }

                @Override
                public void onError(String error) {
                    Log.e(TAG, "Auth failed: " + error);
                    navigateToMain();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error during sign in", e);
            navigateToMain();
        }
    }

    private synchronized void navigateToMain() {
        if (hasNavigated)
            return;
        hasNavigated = true;

        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }

        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
    }
}
