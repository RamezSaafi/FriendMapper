package saafiramez.grp2.friendmapper;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check the saved login state
        SharedPreferences sharedPreferences = getSharedPreferences("FriendMapperPrefs", MODE_PRIVATE);
        boolean isLoggedIn = sharedPreferences.getBoolean("IS_LOGGED_IN", false);

        Intent intent;
        if (isLoggedIn) {
            // User is logged in, go to the main app screen
            intent = new Intent(SplashActivity.this, MainActivity.class);
        } else {
            // User is not logged in, go to the login screen
            intent = new Intent(SplashActivity.this, LoginActivity.class);
        }

        startActivity(intent);
        // Finish this activity so the user can't press "back" to get to it
        finish();
    }
}