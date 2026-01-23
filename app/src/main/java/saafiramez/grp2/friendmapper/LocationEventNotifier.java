package saafiramez.grp2.friendmapper;

import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.List;

public class LocationEventNotifier {

    // A static list to hold all active listeners.
    // 'static' means this list is shared across the entire app.
    private static final List<LocationUpdateListener> listeners = new ArrayList<>();

    // A handler to ensure listener methods are called on the main UI thread.
    private static final Handler mainThreadHandler = new Handler(Looper.getMainLooper());
    private static final List<SharingStatusListener> sharingStatusListeners = new ArrayList<>();

    public static void registerSharingStatusListener(SharingStatusListener listener) {
        synchronized (sharingStatusListeners) {
            if (!sharingStatusListeners.contains(listener)) {
                sharingStatusListeners.add(listener);
            }
        }
    }

    public static void unregisterSharingStatusListener(SharingStatusListener listener) {
        synchronized (sharingStatusListeners) {
            sharingStatusListeners.remove(listener);
        }
    }

    public static void notifySharingStatusChanged(boolean isSharing, long timeLeftMillis) {
        synchronized (sharingStatusListeners) {
            for (SharingStatusListener listener : sharingStatusListeners) {
                mainThreadHandler.post(() -> listener.onSharingStatusChanged(isSharing, timeLeftMillis));
            }
        }
    }
    public static void registerListener(LocationUpdateListener listener) {
        synchronized (listeners) {
            if (!listeners.contains(listener)) {
                listeners.add(listener);
            }
        }
    }

    public static void unregisterListener(LocationUpdateListener listener) {
        synchronized (listeners) {
            listeners.remove(listener);
        }
    }

    public static void notifyLocationAccepted(String sender, double latitude, double longitude) {
        synchronized (listeners) {
            for (LocationUpdateListener listener : listeners) {
                // We run this on the main thread because it will trigger UI changes (a dialog).
                mainThreadHandler.post(() -> listener.onLocationAccepted(sender, latitude, longitude));
            }
        }
    }
}