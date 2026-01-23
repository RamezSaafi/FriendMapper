package saafiramez.grp2.friendmapper;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;
import androidx.appcompat.widget.Toolbar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UserSearchActivity extends AppCompatActivity implements UserSearchAdapter.OnAddFriendClickListener {

    private SearchView searchView;
    private RecyclerView recyclerView;
    private UserSearchAdapter adapter;
    private List<JSONObject> userList = new ArrayList<>();
    private int currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_search);
        Toolbar toolbar = findViewById(R.id.toolbar_search);
        setSupportActionBar(toolbar); // Set our custom Toolbar as the action bar

        // Enable the Up button (the back arrow)
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        setTitle("Find Friends");

        // Get the logged-in user's ID
        SharedPreferences prefs = getSharedPreferences("FriendMapperPrefs", MODE_PRIVATE);
        currentUserId = prefs.getInt("USER_ID", -1);
        if (currentUserId == -1) {
            // This should not happen if the user is logged in.
            Toast.makeText(this, "Error: User not logged in.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        searchView = findViewById(R.id.search_view_users);
        recyclerView = findViewById(R.id.recycler_view_search_results);

        adapter = new UserSearchAdapter(userList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        setupSearchView();
    }
    @Override
    public boolean onSupportNavigateUp() {
        // This method is called when the back arrow is pressed
        onBackPressed(); // Perform the default back action
        return true;
    }

    private void setupSearchView() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                performSearch(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                // You could perform a search here as the user types if you want
                return false;
            }
        });
    }

    private void performSearch(String query) {
        String url = AppConfig.URL_SEARCH_USERS;
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonResponse = new JSONObject(response);
                        if ("success".equals(jsonResponse.getString("status"))) {
                            userList.clear();
                            JSONArray users = jsonResponse.getJSONArray("users");
                            for (int i = 0; i < users.length(); i++) {
                                userList.add(users.getJSONObject(i));
                            }
                            adapter.notifyDataSetChanged();

                            if (userList.isEmpty()) {
                                Toast.makeText(this, "No users found.", Toast.LENGTH_SHORT).show();
                            }
                        }
                    } catch (JSONException e) {
                        Log.e("UserSearchActivity", "JSON parsing error", e);
                    }
                },
                error -> Log.e("UserSearchActivity", "Volley error", error)) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("user_id", String.valueOf(currentUserId));
                params.put("query", query);
                return params;
            }
        };
        queue.add(stringRequest);
    }

    @Override
    public void onAddFriendClick(int friendId) {
        sendFriendRequest(friendId);
    }

    private void sendFriendRequest(int friendId) {
        String url = AppConfig.URL_FRIEND_REQUEST;
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonResponse = new JSONObject(response);
                        if ("success".equals(jsonResponse.getString("status"))) {
                            Toast.makeText(this, "Friend request sent!", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, "Failed to send request.", Toast.LENGTH_SHORT).show();
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> Toast.makeText(this, "Network error.", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("user_id", String.valueOf(currentUserId));
                params.put("friend_id", String.valueOf(friendId));
                params.put("action", "send");
                return params;
            }
        };
        queue.add(stringRequest);
    }
}