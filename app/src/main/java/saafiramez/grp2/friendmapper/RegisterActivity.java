package saafiramez.grp2.friendmapper;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText editTextUsername, editTextPhone, editTextPassword;
    private Button buttonRegister;
    private TextView textViewLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // Hide the action bar for a cleaner look
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        editTextUsername = findViewById(R.id.edit_text_username);
        editTextPhone = findViewById(R.id.edit_text_phone);
        editTextPassword = findViewById(R.id.edit_text_password);
        buttonRegister = findViewById(R.id.button_register);
        textViewLogin = findViewById(R.id.text_view_login);

        buttonRegister.setOnClickListener(v -> {
            String username = editTextUsername.getText().toString().trim();
            String phone = editTextPhone.getText().toString().trim();
            String password = editTextPassword.getText().toString().trim();

            // Simple validation
            if (username.isEmpty() || phone.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show();
            } else if (password.length() < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            } else {
                performRegistration(username, phone, password);
            }
        });

        textViewLogin.setOnClickListener(v -> {
            // Simply finish this activity to go back to the LoginActivity
            finish();
        });
    }

    private void performRegistration(final String username, final String phone, final String password) {
        String url = AppConfig.URL_REGISTER;
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonResponse = new JSONObject(response);
                        String status = jsonResponse.getString("status");
                        String message = jsonResponse.getString("message");

                        Toast.makeText(this, message, Toast.LENGTH_LONG).show();

                        if (status.equals("success")) {
                            savePhoneNumberLocally(phone);

                            // If registration is successful, close this activity and return to the login screen
                            finish();
                        }
                    } catch (JSONException e) {
                        Log.e("RegisterActivity", "JSON parsing error", e);
                    }
                },
                error -> {
                    Log.e("RegisterActivity", "Volley error", error);
                    Toast.makeText(this, "Network error. Please try again.", Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("username", username);
                params.put("phone_number", phone);
                params.put("password", password);
                return params;
            }
        };
        queue.add(stringRequest);
    }
    private void savePhoneNumberLocally(String phoneNumber) {
        SharedPreferences sharedPreferences = getSharedPreferences("FriendMapperPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString("USER_PHONE_NUMBER", phoneNumber);
        editor.apply();
    }
}
