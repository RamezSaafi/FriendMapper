package saafiramez.grp2.friendmapper;

import android.Manifest;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.OnSuccessListener;

public class LocationRequestActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 101;
    private FusedLocationProviderClient fusedLocationClient;
    private String senderPhoneNumber;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_location_request);
        setTitle("Location Request");

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        senderPhoneNumber = getIntent().getStringExtra("SENDER_PHONE_NUMBER");

        TextView messageView = findViewById(R.id.text_request_message);
        messageView.setText(senderPhoneNumber + " is requesting your location. Share for one hour?");

        Button declineButton = findViewById(R.id.button_decline);
        Button acceptButton = findViewById(R.id.button_accept);

        declineButton.setOnClickListener(v -> finish());

        acceptButton.setOnClickListener(v -> {
            // When user accepts, check for permission and get location
            requestLocationAndSend();
        });
    }

    private void requestLocationAndSend() {
        // Check for permission first. This part remains the same.
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
            return;
        }

        // NEW LOGIC: Start the Foreground Service
        startLocationSharingService();
    }

    private void startLocationSharingService() {
        // We need to find the phone number of the current user (the one sharing).
        // The best way is to save it in SharedPreferences during registration/login.
        // For now, let's assume we have a method to get it.
        String myPhoneNumber = getMyPhoneNumber();

        if (myPhoneNumber == null || myPhoneNumber.isEmpty()) {
            Toast.makeText(this, "Error: Could not identify your phone number.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        Intent serviceIntent = new Intent(this, LocationSharingService.class);
        serviceIntent.setAction("ACTION_START_SHARING");
        // Pass our own phone number so the service knows who "I" am.
        serviceIntent.putExtra("OWN_PHONE_NUMBER", myPhoneNumber);

        // Start the service. This is different from starting an activity.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        }

        Toast.makeText(this, "Location sharing has started for 1 hour.", Toast.LENGTH_LONG).show();
        finish(); // Close the dialog
    }
    private String getMyPhoneNumber() {
        // TODO: You must implement this.
        // The best way: When the user registers, save their phone number in SharedPreferences.
        // Then retrieve it here.
        SharedPreferences prefs = getSharedPreferences("FriendMapperPrefs", MODE_PRIVATE);
        // Let's assume you save it with the key "USER_PHONE_NUMBER"
        return prefs.getString("USER_PHONE_NUMBER", null);
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission was granted, try again
                requestLocationAndSend();
            } else {
                Toast.makeText(this, "Location permission denied.", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }
}