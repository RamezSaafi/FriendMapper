package saafiramez.grp2.friendmapper;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

import saafiramez.grp2.friendmapper.databinding.ActivityMainBinding;
import saafiramez.grp2.friendmapper.ui.map.MapFragment;

public class MainActivity extends AppCompatActivity implements LocationUpdateListener {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        AppBarConfiguration appBarConfiguration = new AppBarConfiguration.Builder(
                R.id.navigation_map, R.id.navigation_friends, R.id.navigation_settings)
                .build();
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main);
        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
        NavigationUI.setupWithNavController(binding.navView, navController);
    }

    @Override
    protected void onResume() {
        super.onResume();
        LocationEventNotifier.registerListener(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        LocationEventNotifier.unregisterListener(this);
    }

    // --- MODIFIED METHOD ---
    // This is called when the SmsReceiver gets a location.
    @Override
    public void onLocationAccepted(String sender, double latitude, double longitude) {
        // Instead of showing the dialog immediately, we first fetch the friend's name.
        fetchFriendNameAndShowDialog(sender, latitude, longitude);
    }

    // --- NEW METHOD ---
    // This method makes a network call to get the name associated with the phone number.
    private void fetchFriendNameAndShowDialog(final String phoneNumber, final double lat, final double lon) {
        String url = AppConfig.URL_GET_FRIEND_NAME;
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonResponse = new JSONObject(response);
                        String friendName = phoneNumber; // Default to phone number if name not found

                        if ("success".equals(jsonResponse.getString("status"))) {
                            friendName = jsonResponse.getString("name");
                        }
                        // Now that we have the name, we can show the improved dialog.
                        showLocationAcceptedDialog(friendName, lat, lon);

                    } catch (JSONException e) {
                        Log.e("MainActivity", "Error parsing name response", e);
                        // If parsing fails, still show the dialog but with the phone number.
                        showLocationAcceptedDialog(phoneNumber, lat, lon);
                    }
                },
                error -> {
                    Log.e("MainActivity", "Volley error fetching name", error);
                    // If network fails, still show the dialog but with the phone number.
                    showLocationAcceptedDialog(phoneNumber, lat, lon);
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone_number", phoneNumber);
                return params;
            }
        };
        queue.add(stringRequest);
    }


    // --- MODIFIED METHOD ---
    // The signature and message have been updated.
    private void showLocationAcceptedDialog(String friendName, double lat, double lon) {
        new AlertDialog.Builder(this)
                .setTitle("Location Share Started")
                // The message now uses the friend's name and adds the time.
                .setMessage(friendName + " started sharing their location with you just now.")
                .setPositiveButton("Show on Map", (dialog, which) -> {
                    // The code to switch to the map and focus is the same robust code from before.
                    binding.navView.setSelectedItemId(R.id.navigation_map);
                    try {
                        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment_activity_main);
                        if (navHostFragment != null) {
                            Fragment currentFragment = navHostFragment.getChildFragmentManager().getPrimaryNavigationFragment();
                            if (currentFragment instanceof MapFragment) {
                                ((MapFragment) currentFragment).focusOnLocation(lat, lon);
                            } else {
                                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                                    Fragment newCurrentFragment = navHostFragment.getChildFragmentManager().getPrimaryNavigationFragment();
                                    if (newCurrentFragment instanceof MapFragment) {
                                        ((MapFragment) newCurrentFragment).focusOnLocation(lat, lon);
                                    }
                                }, 100);
                            }
                        }
                    } catch (Exception e) {
                        Log.e("MainActivity", "Error finding MapFragment", e);
                        Toast.makeText(this, "Error switching to map.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("OK", null)
                .show();
    }
}