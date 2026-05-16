package com.kevn.kevnchatapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;

public class RegisterActivity extends AppCompatActivity {

    TextInputEditText username, email, password, passcode; // Added passcode
    Button btn_register;
    TextView txt_login;
    RadioGroup radio_group_avatar;

    FirebaseAuth auth;
    DatabaseReference reference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        username = findViewById(R.id.username);
        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        passcode = findViewById(R.id.passcode); // Initialize passcode
        btn_register = findViewById(R.id.btn_register);
        txt_login = findViewById(R.id.txt_login);
        radio_group_avatar = findViewById(R.id.radio_group_avatar);

        auth = FirebaseAuth.getInstance();

        txt_login.setOnClickListener(v -> startActivity(new Intent(RegisterActivity.this, LoginActivity.class)));

        btn_register.setOnClickListener(v -> {
            String txt_username = username.getText().toString().trim();
            String txt_email = email.getText().toString().trim();
            String txt_password = password.getText().toString();
            String txt_passcode = passcode.getText().toString(); // Get passcode
            int selectedAvatarId = radio_group_avatar.getCheckedRadioButtonId();

            if (TextUtils.isEmpty(txt_username) || TextUtils.isEmpty(txt_email) || TextUtils.isEmpty(txt_password) || TextUtils.isEmpty(txt_passcode)) {
                Toast.makeText(RegisterActivity.this, "All fields are required", Toast.LENGTH_SHORT).show();
            } else if (txt_password.length() < 6) {
                Toast.makeText(RegisterActivity.this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            } else if (txt_passcode.length() != 4) { // Validate passcode
                Toast.makeText(RegisterActivity.this, "Passcode must be exactly 4 digits", Toast.LENGTH_SHORT).show();
            } else if (selectedAvatarId == -1) {
                Toast.makeText(RegisterActivity.this, "Please select an avatar", Toast.LENGTH_SHORT).show();
            } else {
                RadioButton selectedRadioButton = findViewById(selectedAvatarId);
                String avatarType = selectedRadioButton.getText().toString().equalsIgnoreCase("boy") ? "boy_avatar" : "girl_avatar";
                checkUsernameAndRegister(txt_username, txt_email, txt_password, txt_passcode, avatarType);
            }
        });
    }

    private void checkUsernameAndRegister(final String username, final String email, final String password, final String passcode, final String avatarType) {
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("Users");
        Query usernameQuery = usersRef.orderByChild("username").equalTo(username);

        usernameQuery.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    Toast.makeText(RegisterActivity.this, "This username is already taken.", Toast.LENGTH_LONG).show();
                } else {
                    registerUser(username, email, password, passcode, avatarType);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {}
        });
    }

    private void registerUser(final String username, String email, String password, final String passcode, final String avatarType) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Save Passcode to SharedPreferences
                        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
                        prefs.edit().putString("chat_passcode", passcode).apply();

                        FirebaseUser firebaseUser = auth.getCurrentUser();
                        String userid = firebaseUser.getUid();
                        reference = FirebaseDatabase.getInstance().getReference("Users").child(userid);
                        HashMap<String, String> hashMap = new HashMap<>();
                        hashMap.put("id", userid);
                        hashMap.put("username", username);
                        hashMap.put("imageURL", avatarType);

                        reference.setValue(hashMap).addOnCompleteListener(task1 -> {
                            if (task1.isSuccessful()) {
                                Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(intent);
                                finish();
                            }
                        });
                    } else {
                        Toast.makeText(RegisterActivity.this, "Registration failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }
}