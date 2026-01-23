package saafiramez.grp2.friendmapper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.util.Log;
import android.widget.Toast;


import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class SmsReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Bundle bundle = intent.getExtras();
        if (bundle != null) {
            Object[] pdus = (Object[]) bundle.get("pdus");
            if (pdus == null) return;

            StringBuilder messageBody = new StringBuilder();
            String senderPhoneNumber = "";

            for (int i = 0; i < pdus.length; i++) {
                // For modern Android versions, you might need to specify the format
                String format = bundle.getString("format");
                SmsMessage message = SmsMessage.createFromPdu((byte[]) pdus[i], format);
                messageBody.append(message.getMessageBody());
                if (senderPhoneNumber.isEmpty()) {
                    senderPhoneNumber = message.getOriginatingAddress();
                }
            }

            String finalMessage = messageBody.toString();

            // --- THIS IS THE NEW LOGIC BLOCK ---

            // Check 1: Is this an invitation message?
            if (finalMessage.startsWith("FRIENDMAPPER_REQUEST:")) {
                // If so, launch the popup Activity to ask the user to accept/decline.
                Intent popupIntent = new Intent(context, LocationRequestActivity.class);
                // We need this flag because we are starting an Activity from outside another Activity.
                popupIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                // Pass the sender's number to the popup so it knows who to reply to.
                popupIntent.putExtra("SENDER_PHONE_NUMBER", senderPhoneNumber);
                context.startActivity(popupIntent);

            }
            // Check 2: If not an invitation, is it a location reply?
            else if (finalMessage.contains(",") && senderPhoneNumber != null) {
                try {
                    String[] parts = finalMessage.split(",");
                    if (parts.length == 2) {
                        double latitude = Double.parseDouble(parts[0].trim());
                        double longitude = Double.parseDouble(parts[1].trim());

                        // Step A: Send the location to the database (as before).
                        updateLocationInDatabase(context, senderPhoneNumber, latitude, longitude);

                        // Step B: Send a local broadcast to notify the running app.
                        LocationEventNotifier.notifyLocationAccepted(senderPhoneNumber, latitude, longitude);
                    }
                } catch (NumberFormatException e) {
                    Log.e("SmsReceiver", "Failed to parse coordinates.", e);
                }
            }
        }
    }

    private void updateLocationInDatabase(Context context, final String phone, final double lat, final double lon) {
        // USING YOUR SPECIFIC URL
        String url = "http://192.168.0.171/friend-mapper/update_location.php";

        RequestQueue queue = Volley.newRequestQueue(context);

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    // This happens in the background, we can log it for debugging
                    Log.d("SmsReceiver", "Server response: " + response);
                },
                error -> {
                    // Log the error
                    Log.e("SmsReceiver", "Network error updating location: " + error.toString());
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone_number", phone);
                params.put("latitude", String.valueOf(lat));
                params.put("longitude", String.valueOf(lon));
                return params;
            }
        };
        queue.add(stringRequest);
    }
}