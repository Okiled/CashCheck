package com.cashcheck.activities;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.cashcheck.R;
import com.cashcheck.fragments.CashflowFragment;
import com.cashcheck.fragments.HomeFragment;
import com.cashcheck.fragments.InvestFragment;
import com.cashcheck.fragments.ProfileFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    
    private static final String TAG_HOME = "fragment_home";
    private static final String TAG_CASHFLOW = "fragment_cashflow";
    private static final String TAG_INVEST = "fragment_invest";
    private static final String TAG_PROFILE = "fragment_profile";

    private BottomNavigationView bottomNav;

    private HomeFragment homeFragment;
    private CashflowFragment cashflowFragment;
    private InvestFragment investFragment;
    private ProfileFragment profileFragment;
    private Fragment activeFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate started");

        try {
            setContentView(R.layout.activity_main);

            bottomNav = findViewById(R.id.bottomNav);
            if (bottomNav == null) {
                Log.e(TAG, "bottomNav is NULL!");
                Toast.makeText(this, "Error: bottomNav null", Toast.LENGTH_LONG).show();
                return;
            }

            initFragments();
            setupBottomNavigation();

            Log.d(TAG, "MainActivity setup complete");

        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate", e);
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void initFragments() {
        try {
            homeFragment = new HomeFragment();
            cashflowFragment = new CashflowFragment();
            investFragment = new InvestFragment();
            profileFragment = new ProfileFragment();

            activeFragment = homeFragment;

            // Add all fragments but only show home initially
            getSupportFragmentManager().beginTransaction()
                    .add(R.id.fragmentContainer, homeFragment, TAG_HOME)
                    .add(R.id.fragmentContainer, cashflowFragment, TAG_CASHFLOW)
                    .add(R.id.fragmentContainer, investFragment, TAG_INVEST)
                    .add(R.id.fragmentContainer, profileFragment, TAG_PROFILE)
                    .hide(cashflowFragment)
                    .hide(investFragment)
                    .hide(profileFragment)
                    .commit();

        } catch (Exception e) {
            Log.e(TAG, "Error adding fragments", e);
            Toast.makeText(this, "Fragment error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void showFragment(Fragment fragment) {
        if (fragment == activeFragment) return;
        
        FragmentTransaction ft = getSupportFragmentManager().beginTransaction();
        ft.hide(activeFragment);
        ft.show(fragment);
        ft.commit();
        
        activeFragment = fragment;
    }

    private void setupBottomNavigation() {
        bottomNav.setOnItemSelectedListener(item -> {
            try {
                int itemId = item.getItemId();
                if (itemId == R.id.nav_home) {
                    showFragment(homeFragment);
                } else if (itemId == R.id.nav_cashflow) {
                    showFragment(cashflowFragment);
                } else if (itemId == R.id.nav_invest) {
                    showFragment(investFragment);
                } else if (itemId == R.id.nav_profile) {
                    showFragment(profileFragment);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error switching fragment", e);
                Toast.makeText(this, "Tab error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }

            return true;
        });
    }

    public void navigateToInvest() {
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_invest);
        }
    }

    public void navigateToCashflow() {
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_cashflow);
        }
    }
}
