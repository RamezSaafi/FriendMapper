package saafiramez.grp2.friendmapper;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.android.gms.maps.GoogleMap;

public class SettingsManager {

    private static final String PREFERENCES_NAME = "FriendMapperSettings";
    private static final String KEY_MAP_TYPE = "map_type";
    private static final String KEY_TRAFFIC_ENABLED = "traffic_enabled";

    private SharedPreferences sharedPreferences;

    public SettingsManager(Context context) {
        // Initialize SharedPreferences
        sharedPreferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
    }

    // --- Methods for Map Type ---

    /**
     * Saves the user's chosen map type.
     * @param mapType The integer constant from GoogleMap (e.g., GoogleMap.MAP_TYPE_NORMAL).
     */
    public void saveMapType(int mapType) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putInt(KEY_MAP_TYPE, mapType);
        editor.apply();
    }

    /**
     * Retrieves the saved map type.
     * @return The saved integer constant, or MAP_TYPE_NORMAL if nothing is saved yet.
     */
    public int getMapType() {
        return sharedPreferences.getInt(KEY_MAP_TYPE, GoogleMap.MAP_TYPE_NORMAL);
    }

    // --- Methods for Traffic Layer ---

    /**
     * Saves the user's preference for the traffic layer.
     * @param enabled true to show traffic, false to hide it.
     */
    public void saveTrafficEnabled(boolean enabled) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(KEY_TRAFFIC_ENABLED, enabled);
        editor.apply();
    }

    /**
     * Retrieves the saved traffic preference.
     * @return The saved boolean, or false if nothing is saved yet.
     */
    public boolean isTrafficEnabled() {
        return sharedPreferences.getBoolean(KEY_TRAFFIC_ENABLED, false);
    }
}