package saafiramez.grp2.friendmapper.ui.friends;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import android.widget.Button;
import androidx.cardview.widget.CardView;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import saafiramez.grp2.friendmapper.AppConfig;
import saafiramez.grp2.friendmapper.LocationEventNotifier;
import saafiramez.grp2.friendmapper.LocationSharingService;
import saafiramez.grp2.friendmapper.SharingStatusListener;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import saafiramez.grp2.friendmapper.R;
import saafiramez.grp2.friendmapper.SessionManager;
import saafiramez.grp2.friendmapper.UserSearchActivity;

public class FriendsFragment extends Fragment implements FriendsAdapter.OnFriendInteractionListener,SharingStatusListener {

    private static final int SEND_SMS_PERMISSION_REQUEST_CODE = 1;
    private CardView sharingStatusCard;
    private TextView countdownText;
    private Button stopSharingButton;
    private RecyclerView friendsRecyclerView, requestsRecyclerView;
    private FriendsAdapter friendsAdapter, requestsAdapter;
    private List<JSONObject> friendsList = new ArrayList<>();
    private List<JSONObject> requestsList = new ArrayList<>();
    private SessionManager sessionManager;
    private TextView requestsTitle;
    private String pendingSmsNumber; // ADDED: To store number when requesting permission

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_friends, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sessionManager = new SessionManager(requireContext());

        requestsTitle = view.findViewById(R.id.text_title_requests);

        // Setup Friends RecyclerView
        sharingStatusCard = view.findViewById(R.id.card_sharing_status);
        countdownText = view.findViewById(R.id.text_countdown);
        stopSharingButton = view.findViewById(R.id.button_stop_sharing);
        friendsRecyclerView = view.findViewById(R.id.recycler_view_friends);
        friendsAdapter = new FriendsAdapter(friendsList, false, this);
        friendsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        friendsRecyclerView.setAdapter(friendsAdapter);

        // Setup Requests RecyclerView
        requestsRecyclerView = view.findViewById(R.id.recycler_view_requests);
        requestsAdapter = new FriendsAdapter(requestsList, true, this);
        requestsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        requestsRecyclerView.setAdapter(requestsAdapter);

        FloatingActionButton fab = view.findViewById(R.id.fab_add_friend);
        fab.setOnClickListener(v -> {
            startActivity(new Intent(getActivity(), UserSearchActivity.class));
        });
        stopSharingButton.setOnClickListener(v -> {
            // Send an intent to the service to tell it to stop
            Intent stopIntent = new Intent(getActivity(), LocationSharingService.class);
            stopIntent.setAction("ACTION_STOP_SHARING");
            getActivity().startService(stopIntent);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        fetchFriendsAndRequests();
        // Register this fragment as a listener for status updates
        LocationEventNotifier.registerSharingStatusListener(this);
    }
    @Override
    public void onPause() {
        super.onPause();
        // Unregister to prevent memory leaks
        LocationEventNotifier.unregisterSharingStatusListener(this);
    }
    @Override
    public void onSharingStatusChanged(boolean isSharing, long timeLeftMillis) {
        if (isSharing) {
            sharingStatusCard.setVisibility(View.VISIBLE);
            // Format the milliseconds into a MM:SS format
            String timeFormatted = String.format(Locale.getDefault(), "%02d:%02d",
                    TimeUnit.MILLISECONDS.toMinutes(timeLeftMillis) % 60,
                    TimeUnit.MILLISECONDS.toSeconds(timeLeftMillis) % 60
            );
            countdownText.setText("Time remaining: " + timeFormatted);
        } else {
            sharingStatusCard.setVisibility(View.GONE);
        }
    }
    private void fetchFriendsAndRequests() {
        String url = AppConfig.URL_GET_FRIENDS_LIST;
        RequestQueue queue = Volley.newRequestQueue(requireContext());

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonResponse = new JSONObject(response);
                        if ("success".equals(jsonResponse.getString("status"))) {
                            friendsList.clear();
                            requestsList.clear();

                            JSONArray friends = jsonResponse.getJSONArray("friends");
                            for (int i = 0; i < friends.length(); i++) {
                                friendsList.add(friends.getJSONObject(i));
                            }

                            JSONArray requests = jsonResponse.getJSONArray("requests");
                            for (int i = 0; i < requests.length(); i++) {
                                requestsList.add(requests.getJSONObject(i));
                            }

                            friendsAdapter.notifyDataSetChanged();
                            requestsAdapter.notifyDataSetChanged();

                            requestsTitle.setVisibility(requestsList.isEmpty() ? View.GONE : View.VISIBLE);
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> Log.e("FriendsFragment", "Volley error", error)) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("user_id", String.valueOf(sessionManager.getUserId()));
                return params;
            }
        };
        queue.add(stringRequest);
    }

    // --- Adapter Callbacks ---
    @Override
    public void onRequestLocationClick(String phoneNumber) {
        // ADDED BACK: Your existing, correct logic
        this.pendingSmsNumber = phoneNumber;
        checkForSmsPermissionAndSend();
    }

    @Override
    public void onAcceptRequestClick(int friendId) {
        handleFriendRequest(friendId, "accept");
    }

    @Override
    public void onDeclineRequestClick(int friendId) {
        handleFriendRequest(friendId, "decline");
    }

    private void handleFriendRequest(int friendId, String action) {
        String url = AppConfig.URL_FRIEND_REQUEST;
        RequestQueue queue = Volley.newRequestQueue(requireContext());
        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonResponse = new JSONObject(response);
                        if("success".equals(jsonResponse.getString("status"))) {
                            Toast.makeText(getContext(), "Action successful!", Toast.LENGTH_SHORT).show();
                            fetchFriendsAndRequests(); // Refresh lists
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                }, error -> {}) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("user_id", String.valueOf(sessionManager.getUserId()));
                params.put("friend_id", String.valueOf(friendId));
                params.put("action", action);
                return params;
            }
        };
        queue.add(request);
    }

    // --- ADDED BACK: All methods required for sending the SMS invitation ---

    private void checkForSmsPermissionAndSend() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            // Use the new Fragment permissions API
            requestPermissions(new String[]{Manifest.permission.SEND_SMS}, SEND_SMS_PERMISSION_REQUEST_CODE);
        } else {
            sendSmsInvitation(pendingSmsNumber);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == SEND_SMS_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                sendSmsInvitation(pendingSmsNumber);
            } else {
                Toast.makeText(getContext(), "Permission denied. Cannot send SMS.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void sendSmsInvitation(String number) {
        String message = "FRIENDMAPPER_REQUEST: Your friend would like to see your location.";
        try {
            SmsManager.getDefault().sendTextMessage(number, null, message, null, null);
            Toast.makeText(getContext(), "Location request sent to " + number, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(getContext(), "Failed to send SMS.", Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }
}