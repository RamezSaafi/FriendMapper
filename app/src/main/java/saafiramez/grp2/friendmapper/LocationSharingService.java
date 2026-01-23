package saafiramez.grp2.friendmapper;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.location.Location;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import android.os.CountDownTimer;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.util.HashMap;
import java.util.Map;

public class LocationSharingService extends Service {

    private static final String TAG = "LocationSharingService";
    private static final String NOTIFICATION_CHANNEL_ID = "LocationSharingChannel";
    private static final int NOTIFICATION_ID = 12345;
    private static final long UPDATE_INTERVAL = 15000;
    private static final long FASTEST_INTERVAL = 10000;
    private static final long SHARING_DURATION = 3600000;
    private CountDownTimer countdownTimer; // NEW: Timer for UI updates

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private Handler serviceHandler;
    private String ownPhoneNumber; // The phone number of the person SHARING the location

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        serviceHandler = new Handler();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "onStartCommand called."); // LOG #1

        if (intent != null && "ACTION_START_SHARING".equals(intent.getAction())) {
            ownPhoneNumber = intent.getStringExtra("OWN_PHONE_NUMBER");
            Log.d(TAG, "Action: START_SHARING for phone number: " + ownPhoneNumber); // LOG #2

            startLocationUpdates();

            // --- THIS IS THE FIX ---
            // Start the countdown timer that will update the UI every second.
            startCountdownTimer();

            // Immediately notify the UI that sharing has started.
            // This makes the banner appear right away.
            LocationEventNotifier.notifySharingStatusChanged(true, SHARING_DURATION);
            // --- END OF FIX ---

            Log.d(TAG, "Starting foreground service..."); // LOG #3
            startForeground(NOTIFICATION_ID, createNotification());
            Log.d(TAG, "startForeground command issued."); // LOG #4

            // This line is no longer needed because the countdown timer's onFinish() handles it.
            // serviceHandler.postDelayed(this::stopService, SHARING_DURATION);

        } else if (intent != null && "ACTION_STOP_SHARING".equals(intent.getAction())) {
            Log.d(TAG, "Action: STOP_SHARING"); // LOG #5
            stopService();
        }
        return START_NOT_STICKY;
    }

    private void startCountdownTimer() {
        countdownTimer = new CountDownTimer(SHARING_DURATION, 1000) { // Tick every 1 second
            @Override
            public void onTick(long millisUntilFinished) {
                // Periodically notify listeners of the time left
                LocationEventNotifier.notifySharingStatusChanged(true, millisUntilFinished);
            }
            @Override
            public void onFinish() {
                // This is called when the timer naturally ends after one hour
                stopService();
            }
        }.start();
    }
    private void startLocationUpdates() {
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, UPDATE_INTERVAL)
                .setWaitForAccurateLocation(false)
                .setMinUpdateIntervalMillis(FASTEST_INTERVAL)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null) {
                    return;
                }
                for (Location location : locationResult.getLocations()) {
                    if (location != null) {
                        Log.d(TAG, "New Location: " + location.getLatitude() + ", " + location.getLongitude());
                        sendLocationToServer(location);
                    }
                }
            }
        };

        try {
            Log.d(TAG, "Requesting location updates..."); // LOG #6
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.myLooper());
            Log.d(TAG, "Location updates requested successfully."); // LOG #7
        } catch (SecurityException e) {
            Log.e(TAG, "SecurityException: Location permission not granted.", e); // LOG #8
            stopService();
        }
    }

    private void sendLocationToServer(Location location) {
        // We use our existing update_location.php script.
        String url = AppConfig.URL_UPDATE_LOCATION;
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> Log.d(TAG, "Server Response: " + response),
                error -> Log.e(TAG, "Volley Error: " + error.toString())) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                // IMPORTANT: We send our OWN phone number to the server.
                params.put("phone_number", ownPhoneNumber);
                params.put("latitude", String.valueOf(location.getLatitude()));
                params.put("longitude", String.valueOf(location.getLongitude()));
                return params;
            }
        };
        queue.add(stringRequest);
    }

    private void stopService() {
        if (locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
        if (countdownTimer != null) {
            countdownTimer.cancel(); // Stop the countdown
        }

        // Notify listeners that sharing has stopped
        LocationEventNotifier.notifySharingStatusChanged(false, 0);

        stopForeground(true);
        stopSelf();
    }

    private Notification createNotification() {
        // Intent for the "Stop" action button in the notification
        Intent stopSelf = new Intent(this, LocationSharingService.class);
        stopSelf.setAction("ACTION_STOP_SHARING");
        PendingIntent pStopSelf = PendingIntent.getService(this, 0, stopSelf, PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
                .setContentTitle("FriendMapper")
                .setContentText("Sharing your location in real-time.")
                .setSmallIcon(R.drawable.ic_map) // Use one of your existing icons
                .setOngoing(true) // Makes the notification non-dismissible
                .addAction(R.drawable.ic_remove, "Stop Sharing", pStopSelf)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    "Location Sharing",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(serviceChannel);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "Service Destroyed");
    }
}