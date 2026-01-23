package saafiramez.grp2.friendmapper.ui.map;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import android.os.Handler;
import android.os.Looper;
import com.android.volley.toolbox.StringRequest; // Important: We are switching to StringRequest
import org.json.JSONArray;

import java.text.ParseException;
import java.util.HashMap;
import java.util.Map;

import saafiramez.grp2.friendmapper.AppConfig;
import saafiramez.grp2.friendmapper.SessionManager; // Import SessionManager
import saafiramez.grp2.friendmapper.SettingsManager;
import com.google.android.gms.maps.model.CameraPosition;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.Volley;
import saafiramez.grp2.friendmapper.R;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

public class MapFragment extends Fragment implements OnMapReadyCallback {

    private GoogleMap mMap;
    private SettingsManager settingsManager;
    private static final long ONE_HOUR_IN_MILLIS = 3600000;
    private SessionManager sessionManager;
    private View layoutError;
    private Button buttonRetry;
    private FloatingActionButton fabZoomReset, fabZoomIn, fabZoomOutStep;

    private Handler refreshHandler = new Handler(Looper.getMainLooper());
    private Runnable refreshRunnable;
    private static final long REFRESH_INTERVAL = 15000; // 15 seconds
    // This method is called when the map is fully loaded and ready to be used.
    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        applyMapSettings();
        // Move the camera to a default location initially
        resetMapZoom();
        // Now that the map is ready, let's fetch the friend locations from the server.
        fetchFriendLocations();

        mMap.getUiSettings().setZoomControlsEnabled(false);
        mMap.getUiSettings().setCompassEnabled(true);
        mMap.getUiSettings().setMapToolbarEnabled(false);

        mMap.setOnMarkerClickListener(new GoogleMap.OnMarkerClickListener() {
            @Override
            public boolean onMarkerClick(@NonNull Marker marker) {
                // Get the position of the clicked marker
                LatLng markerPosition = marker.getPosition();

                // Animate the camera to zoom in on the marker's position
                mMap.animateCamera(CameraUpdateFactory.newCameraPosition(
                        new CameraPosition.Builder()
                                .target(markerPosition)
                                .zoom(18) // Zoom level 18 is very close, like street level
                                .build()
                ));

                // Show the marker's info window (title and snippet) if it's not already showing
                if (!marker.isInfoWindowShown()) {
                    marker.showInfoWindow();
                }

                // Return true to indicate that we have consumed the event.
                // This prevents the default behavior (which is just centering the map on the marker).
                return true;
            }
        });
    }

    private void fetchFriendLocations() {
        // Check if the map or context is null before we even start. This is a safety check.
        if (mMap == null || getContext() == null) {
            Log.e("MapFragmentDebug", "Aborting fetch: Map or Context is not ready.");
            return;
        }

        String url = AppConfig.URL_GET_FRIENDS_LIST;;
        RequestQueue queue = Volley.newRequestQueue(requireContext());

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    Log.d("MapFragmentDebug", "SUCCESS: Received response from server.");
                    try {
                        JSONObject jsonResponse = new JSONObject(response);
                        if ("success".equals(jsonResponse.getString("status"))) {
                            JSONArray friends = jsonResponse.getJSONArray("friends");
                            Log.d("MapFragmentDebug", "Found " + friends.length() + " friends in the JSON array.");

                            // It's safer to clear the map only after we successfully parse the JSON.
                            mMap.clear();

                            int markersAdded = 0;
                            for (int i = 0; i < friends.length(); i++) {
                                JSONObject friend = friends.getJSONObject(i);
                                String name = friend.getString("username");
                                String lastUpdated = friend.getString("last_updated");
                                boolean hasCoords = !friend.isNull("last_latitude");

                                if (hasCoords) {
                                    boolean isFresh = isLocationFresh(lastUpdated);
                                    Log.d("MapFragmentDebug", "Friend: " + name + " | Has Coords: true | Is Fresh: " + isFresh + " | Timestamp: " + lastUpdated);

                                    if (isFresh) {
                                        double lat = friend.getDouble("last_latitude");
                                        double lon = friend.getDouble("last_longitude");
                                        LatLng friendPosition = new LatLng(lat, lon);

                                        // Add the marker right here
                                        mMap.addMarker(new MarkerOptions()
                                                .position(friendPosition)
                                                .title(name)
                                                .snippet("Updated: " + formatTimeAgo(lastUpdated)));

                                        markersAdded++;
                                        Log.d("MapFragmentDebug", ">>> MARKER ADDED for " + name);
                                    }
                                } else {
                                    Log.d("MapFragmentDebug", "Friend: " + name + " | Has Coords: false. Skipping.");
                                }
                            }
                            Log.d("MapFragmentDebug", "FINISHED LOOP. Total markers added to map: " + markersAdded);

                        } else {
                            Log.e("MapFragmentDebug", "API returned status=error: " + jsonResponse.getString("message"));
                        }
                    } catch (JSONException e) {
                        Log.e("MapFragmentDebug", "CRITICAL: JSON parsing failed!", e);
                    }
                },
                error -> {
                    Log.e("MapFragmentDebug", "NETWORK ERROR: " + error.toString());
                    Toast.makeText(getContext(), "Couldn't fetch friend locations.", Toast.LENGTH_SHORT).show();
                    if (layoutError != null) {
                        layoutError.setVisibility(View.VISIBLE);
                    }
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("user_id", String.valueOf(sessionManager.getUserId()));
                return params;
            }
        };

        stringRequest.setShouldCache(false);
        queue.add(stringRequest);
    }

    // Helper method to format the timestamp from the database into a more readable format
    /**
     * Checks if a timestamp from the database is within the last hour.
     * @param dbTimestamp The timestamp string from MySQL (e.g., "2025-12-01 10:30:00").
     * @return true if the location is less than an hour old, false otherwise.
     */
    private boolean isLocationFresh(String dbTimestamp) {
        // This format must match the MySQL TIMESTAMP format
        SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        // Assume the database server stores time in UTC for consistency.
        // If your server is in a different timezone, change "UTC" accordingly.
        dbFormat.setTimeZone(TimeZone.getTimeZone("Africa/Lagos"));

        try {
            Date locationDate = dbFormat.parse(dbTimestamp);
            if (locationDate == null) return false;

            long locationTimeMillis = locationDate.getTime();
            long currentTimeMillis = System.currentTimeMillis();

            // The constant for one hour (3600000 milliseconds)
            long ONE_HOUR_IN_MILLIS = 3600000L;

            // Return true if the difference is less than one hour
            return (currentTimeMillis - locationTimeMillis) < ONE_HOUR_IN_MILLIS;

        } catch (ParseException e) {
            Log.e("MapFragment", "Error parsing timestamp: " + dbTimestamp, e);
            return false; // If parsing fails, treat it as expired
        }
    }

    /**
     * Converts a timestamp string into a readable "time ago" format.
     * @param dbTimestamp The timestamp string from MySQL.
     * @return A user-friendly string like "5 minutes ago".
     */
    private String formatTimeAgo(String dbTimestamp) {
        SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        dbFormat.setTimeZone(TimeZone.getTimeZone("UTC"));

        try {
            Date locationDate = dbFormat.parse(dbTimestamp);
            if (locationDate == null) return "a while ago";

            long locationTimeMillis = locationDate.getTime();
            long currentTimeMillis = System.currentTimeMillis();

            long diffMillis = currentTimeMillis - locationTimeMillis;

            long diffMinutes = TimeUnit.MILLISECONDS.toMinutes(diffMillis);

            if (diffMinutes < 1) {
                return "Just now";
            }
            if (diffMinutes < 60) {
                return diffMinutes + " minute(s) ago";
            }

            // This part should not be reached if isLocationFresh() is working,
            // but it's a good fallback.
            long diffHours = TimeUnit.MILLISECONDS.toHours(diffMillis);
            if (diffHours < 24) {
                return diffHours + " hours ago";
            }

            return "More than a day ago";

        } catch (ParseException e) {
            Log.e("MapFragment", "Error formatting time ago: " + dbTimestamp, e);
            return "a while ago"; // Fallback message
        }
    }


    // --- The rest of the methods are for setting up the fragment view ---

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sessionManager = new SessionManager(requireContext());
        settingsManager = new SettingsManager(requireContext());
        layoutError = view.findViewById(R.id.layout_error);
        buttonRetry = view.findViewById(R.id.button_retry);
        fabZoomReset = view.findViewById(R.id.fab_zoom_reset);
        fabZoomIn = view.findViewById(R.id.fab_zoom_in);
        fabZoomOutStep = view.findViewById(R.id.fab_zoom_out_step);

        buttonRetry.setOnClickListener(v -> {
            layoutError.setVisibility(View.GONE);
            fetchFriendLocations();
        });

        fabZoomReset.setOnClickListener(v -> resetMapZoom());

        fabZoomIn.setOnClickListener(v -> {
            if (mMap != null) {
                // Animate the camera to zoom in by one level
                mMap.animateCamera(CameraUpdateFactory.zoomIn());
            }
        });

        fabZoomOutStep.setOnClickListener(v -> {
            if (mMap != null) {
                // Animate the camera to zoom out by one level
                mMap.animateCamera(CameraUpdateFactory.zoomOut());
            }
        });

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }
    public void focusOnLocation(double latitude, double longitude) {
        if (mMap != null) {
            LatLng newLocation = new LatLng(latitude, longitude);
            // Animate camera to the new position with a nice zoom level
            mMap.animateCamera(CameraUpdateFactory.newCameraPosition(
                    new CameraPosition.Builder()
                            .target(newLocation)
                            .zoom(18)
                            .build()
            ));
            // You can also call fetchFriendLocations() here to make sure all markers are up-to-date
            fetchFriendLocations();
        }
    }
    // Add this new method to the MapFragment class

    private void resetMapZoom() {
        if (mMap != null) {
            // A zoom level of 2 is a good "world view"
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(20, 0), 2));
        }
    }
    @Override
    public void onResume() {
        super.onResume();
        if (mMap != null) {
            applyMapSettings();
        }
        // --- NEW: Start the auto-refresh timer when the user views the map ---
        startLocationRefreshTimer();
    }

    @Override
    public void onPause() {
        super.onPause();
        // --- NEW: Stop the timer when the user leaves the map to save battery ---
        stopLocationRefreshTimer();
    }

    private void startLocationRefreshTimer() {
        refreshRunnable = new Runnable() {
            @Override
            public void run() {
                Log.d("MapFragment", "Auto-refreshing locations...");
                fetchFriendLocations();
                // Schedule this to run again after the interval
                refreshHandler.postDelayed(this, REFRESH_INTERVAL);
            }
        };
        // Run it immediately the first time
        refreshHandler.post(refreshRunnable);
    }

    // --- NEW: Method to stop the timer ---
    private void stopLocationRefreshTimer() {
        if (refreshHandler != null && refreshRunnable != null) {
            refreshHandler.removeCallbacks(refreshRunnable);
        }
    }

    private void applyMapSettings() {
        if (mMap == null) return;

        // Get the saved settings and apply them to the map
        int mapType = settingsManager.getMapType();
        boolean trafficEnabled = settingsManager.isTrafficEnabled();

        mMap.setMapType(mapType);
        mMap.setTrafficEnabled(trafficEnabled);
    }
}
