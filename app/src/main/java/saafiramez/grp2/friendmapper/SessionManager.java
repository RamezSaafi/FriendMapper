package saafiramez.grp2.friendmapper;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences("FriendMapperPrefs", Context.MODE_PRIVATE);
    }

    public int getUserId() {
        return prefs.getInt("USER_ID", -1);
    }
}