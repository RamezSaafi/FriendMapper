package saafiramez.grp2.friendmapper.ui.settings;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import android.content.DialogInterface;
import android.widget.Button;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import saafiramez.grp2.friendmapper.AppConfig;
import saafiramez.grp2.friendmapper.LoginActivity;
import saafiramez.grp2.friendmapper.R;
import saafiramez.grp2.friendmapper.SettingsManager;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

// Make sure your package name matches here

public class SettingsFragment extends Fragment {

    private Button buttonClearLocations;
    private Button buttonLogout; // <-- ADD THIS
    private Button buttonMapType;
    private SwitchMaterial switchTraffic;
    private SettingsManager settingsManager;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);



        // Initialize the SettingsManager
        settingsManager = new SettingsManager(requireContext());

        // Find all UI components
        buttonClearLocations = view.findViewById(R.id.button_clear_locations);
        buttonMapType = view.findViewById(R.id.button_map_type);
        switchTraffic = view.findViewById(R.id.switch_traffic);
        buttonLogout = view.findViewById(R.id.button_logout);
        // Load the current settings and update the UI
        loadCurrentSettings();

        buttonLogout.setOnClickListener(v -> {
            showLogoutConfirmationDialog();
        });
        // --- Set up Listeners ---
        buttonClearLocations.setOnClickListener(v -> showClearConfirmationDialog());

        buttonMapType.setOnClickListener(v -> showMapTypeDialog());

        switchTraffic.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // When the switch is toggled, save the new preference
            settingsManager.saveTrafficEnabled(isChecked);
        });
    }
    private void loadCurrentSettings() {
        // Set the traffic switch to its saved state
        switchTraffic.setChecked(settingsManager.isTrafficEnabled());

        // Set the map type button's text to reflect the saved type
        updateMapTypeButtonText();
    }
    private void updateMapTypeButtonText() {
        int mapType = settingsManager.getMapType();
        if (mapType == com.google.android.gms.maps.GoogleMap.MAP_TYPE_SATELLITE) {
            buttonMapType.setText("Satellite");
        } else if (mapType == com.google.android.gms.maps.GoogleMap.MAP_TYPE_HYBRID) {
            buttonMapType.setText("Hybrid");
        } else {
            buttonMapType.setText("Normal");
        }
    }
    private void showMapTypeDialog() {
        final String[] mapTypeOptions = {"Normal", "Satellite", "Hybrid"};
        int currentMapType = settingsManager.getMapType();
        int checkedItem = 0; // Default to Normal
        if (currentMapType == com.google.android.gms.maps.GoogleMap.MAP_TYPE_SATELLITE) checkedItem = 1;
        if (currentMapType == com.google.android.gms.maps.GoogleMap.MAP_TYPE_HYBRID) checkedItem = 2;

        new AlertDialog.Builder(requireContext())
                .setTitle("Select Map Type")
                .setSingleChoiceItems(mapTypeOptions, checkedItem, (dialog, which) -> {
                    int selectedMapType = com.google.android.gms.maps.GoogleMap.MAP_TYPE_NORMAL;
                    if (which == 1) selectedMapType = com.google.android.gms.maps.GoogleMap.MAP_TYPE_SATELLITE;
                    if (which == 2) selectedMapType = com.google.android.gms.maps.GoogleMap.MAP_TYPE_HYBRID;

                    // Save the new selection and update the button
                    settingsManager.saveMapType(selectedMapType);
                    updateMapTypeButtonText();
                    dialog.dismiss();
                })
                .show();
    }

    private void showClearConfirmationDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Clear Locations")
                .setMessage("Are you sure you want to clear the location history for all friends? This action cannot be undone.")
                .setPositiveButton("Clear All", (dialog, which) -> {
                    // If the user confirms, call the method to send the network request
                    performClearLocations();
                })
                .setNegativeButton("Cancel", null) // 'null' listener simply dismisses the dialog
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    private void performClearLocations() {
        String url = AppConfig.URL_CLEAR_LOCATIONS;
        RequestQueue queue = Volley.newRequestQueue(requireContext());

        // We use a StringRequest and the POST method as defined in our PHP script
        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonResponse = new JSONObject(response);
                        String message = jsonResponse.getString("message");
                        // Show a success message from the server
                        Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
                    } catch (JSONException e) {
                        Log.e("SettingsFragment", "Error parsing clear response", e);
                        Toast.makeText(getContext(), "Locations cleared.", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Log.e("SettingsFragment", "Volley error on clear", error);
                    Toast.makeText(getContext(), "Error: Could not clear locations.", Toast.LENGTH_SHORT).show();
                }) {
            // Even though we aren't sending data, Volley requires this for a POST request.
            @Override
            protected Map<String, String> getParams() {
                return new HashMap<>();
            }
        };

        queue.add(stringRequest);
    }

    private void showLogoutConfirmationDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    performLogout();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performLogout() {
        // Step 1: Clear the saved user session from SharedPreferences
        SharedPreferences sharedPreferences = requireActivity().getSharedPreferences("FriendMapperPrefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.clear(); // This removes all data (USER_ID, IS_LOGGED_IN, etc.)
        editor.apply();

        // Step 2: Navigate back to the LoginActivity
        Intent intent = new Intent(getActivity(), LoginActivity.class);
        // These flags are very important. They clear the entire activity history.
        // This prevents the user from pressing the "back" button after logging out
        // and getting back into the main app.
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);

        // Step 3: Finish the current activity (MainActivity)
        requireActivity().finish();
    }
}