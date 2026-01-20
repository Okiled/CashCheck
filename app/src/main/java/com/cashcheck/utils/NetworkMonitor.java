package com.cashcheck.utils;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.lang.ref.WeakReference;
import java.util.HashSet;
import java.util.Set;

/**
 * Central network connectivity monitor.
 * Provides online/offline state and listener callbacks.
 */
public class NetworkMonitor {

    private static NetworkMonitor instance;

    private final ConnectivityManager connectivityManager;
    private final MutableLiveData<Boolean> isOnlineLiveData = new MutableLiveData<>(true);
    private final Set<WeakReference<OnNetworkChangeListener>> listeners = new HashSet<>();
    private boolean isRegistered = false;

    public interface OnNetworkChangeListener {
        void onNetworkChanged(boolean isOnline);
    }

    private final ConnectivityManager.NetworkCallback networkCallback = new ConnectivityManager.NetworkCallback() {
        @Override
        public void onAvailable(@NonNull Network network) {
            updateConnectivityState(true);
        }

        @Override
        public void onLost(@NonNull Network network) {
            // Check if any network is still available
            boolean stillOnline = checkCurrentConnectivity();
            updateConnectivityState(stillOnline);
        }

        @Override
        public void onCapabilitiesChanged(@NonNull Network network, @NonNull NetworkCapabilities caps) {
            boolean hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
            updateConnectivityState(hasInternet);
        }
    };

    private NetworkMonitor(Context context) {
        connectivityManager = (ConnectivityManager) context.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        // Set initial state
        isOnlineLiveData.postValue(checkCurrentConnectivity());
    }

    public static synchronized NetworkMonitor getInstance(Context context) {
        if (instance == null) {
            instance = new NetworkMonitor(context);
        }
        return instance;
    }

    /**
     * Start monitoring network changes.
     * Call this from Application.onCreate() or MainActivity.
     */
    public void startMonitoring() {
        if (isRegistered || connectivityManager == null) return;

        try {
            NetworkRequest request = new NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build();
            connectivityManager.registerNetworkCallback(request, networkCallback);
            isRegistered = true;
        } catch (Exception e) {
            // Fallback: just check current state
            isOnlineLiveData.postValue(checkCurrentConnectivity());
        }
    }

    /**
     * Stop monitoring. Call on app termination if needed.
     */
    public void stopMonitoring() {
        if (!isRegistered || connectivityManager == null) return;

        try {
            connectivityManager.unregisterNetworkCallback(networkCallback);
            isRegistered = false;
        } catch (Exception ignored) {
        }
    }

    /**
     * Check current connectivity synchronously.
     */
    public boolean isOnline() {
        Boolean value = isOnlineLiveData.getValue();
        return value != null && value;
    }

    /**
     * Get LiveData for observing connectivity changes.
     */
    public LiveData<Boolean> getIsOnlineLiveData() {
        return isOnlineLiveData;
    }

    /**
     * Add listener for network changes.
     */
    public void addListener(OnNetworkChangeListener listener) {
        listeners.add(new WeakReference<>(listener));
    }

    /**
     * Remove listener.
     */
    public void removeListener(OnNetworkChangeListener listener) {
        listeners.removeIf(ref -> ref.get() == null || ref.get() == listener);
    }

    private boolean checkCurrentConnectivity() {
        if (connectivityManager == null) return true; // Assume online if can't check

        Network network = connectivityManager.getActiveNetwork();
        if (network == null) return false;

        NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(network);
        if (caps == null) return false;

        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    private void updateConnectivityState(boolean isOnline) {
        Boolean current = isOnlineLiveData.getValue();
        if (current == null || current != isOnline) {
            isOnlineLiveData.postValue(isOnline);
            notifyListeners(isOnline);
        }
    }

    private void notifyListeners(boolean isOnline) {
        for (WeakReference<OnNetworkChangeListener> ref : listeners) {
            OnNetworkChangeListener listener = ref.get();
            if (listener != null) {
                listener.onNetworkChanged(isOnline);
            }
        }
        // Clean up dead references
        listeners.removeIf(ref -> ref.get() == null);
    }
}
