package com.kevn.kevnchatapp.Fragments;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.kevn.kevnchatapp.Model.User;
import com.kevn.kevnchatapp.R;
import com.kevn.kevnchatapp.SettingsActivity;
import com.kevn.kevnchatapp.StartActivity;

import de.hdodenhof.circleimageview.CircleImageView;

public class ProfileFragment extends Fragment {

    CircleImageView image_profile;
    TextView username;
    Button btn_logout, btn_change_cipher, btn_change_passcode;
    FirebaseUser fuser;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        image_profile = view.findViewById(R.id.profile_image);
        username = view.findViewById(R.id.username);
        btn_logout = view.findViewById(R.id.btn_logout);
        btn_change_cipher = view.findViewById(R.id.btn_change_cipher);
        btn_change_passcode = view.findViewById(R.id.btn_change_passcode);

        fuser = FirebaseAuth.getInstance().getCurrentUser();
        DatabaseReference reference = FirebaseDatabase.getInstance().getReference("Users").child(fuser.getUid());

        reference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (getContext() == null) return;
                User user = dataSnapshot.getValue(User.class);
                if (user == null) return;
                username.setText(user.getUsername());
                if (user.getImageURL().equals("boy_avatar")) {
                    image_profile.setImageDrawable(ContextCompat.getDrawable(getContext(), R.drawable.ic_avatar_boy));
                } else if (user.getImageURL().equals("girl_avatar")) {
                    image_profile.setImageDrawable(ContextCompat.getDrawable(getContext(), R.drawable.ic_avatar_girl));
                } else {
                    image_profile.setImageResource(R.mipmap.ic_launcher);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {}
        });

        btn_logout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(getContext(), StartActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        });

        btn_change_cipher.setOnClickListener(v -> startActivity(new Intent(getContext(), SettingsActivity.class)));
        btn_change_passcode.setOnClickListener(v -> showChangePasscodeDialog());

        image_profile.setOnClickListener(null);
        return view;
    }

    private void showChangePasscodeDialog() {
        if (getContext() == null) return;
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Change Passcode");

        View viewInflated = LayoutInflater.from(getContext()).inflate(R.layout.dialog_passcode, null);
        final EditText oldPasscodeInput = viewInflated.findViewById(R.id.passcode_input);
        oldPasscodeInput.setHint("Enter Old 4-Digit Passcode");
        builder.setView(viewInflated);

        builder.setPositiveButton("Next", (dialog, which) -> {
            String oldPass = oldPasscodeInput.getText().toString();
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getContext());
            String savedPass = prefs.getString("chat_passcode", "");
            if (savedPass.equals(oldPass)) {
                showSetNewPasscodeDialog("Set New Passcode");
            } else {
                Toast.makeText(getContext(), "Old passcode is incorrect", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        // NEW: Forgot Passcode button
        builder.setNeutralButton("Forgot Passcode?", (dialog, which) -> showForgotPasswordReauthDialog());
        builder.show();
    }

    private void showForgotPasswordReauthDialog() {
        if (getContext() == null) return;
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Verify Your Identity");
        builder.setMessage("Please enter your account password to reset your 4-digit passcode.");

        final EditText passwordInput = new EditText(getContext());
        passwordInput.setHint("Account Password");
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        builder.setView(passwordInput);

        builder.setPositiveButton("Verify", (dialog, which) -> {
            String password = passwordInput.getText().toString();
            if (password.isEmpty()) {
                Toast.makeText(getContext(), "Password cannot be empty.", Toast.LENGTH_SHORT).show();
                return;
            }
            AuthCredential credential = EmailAuthProvider.getCredential(fuser.getEmail(), password);
            fuser.reauthenticate(credential).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(getContext(), "Verification successful. Please set a new passcode.", Toast.LENGTH_SHORT).show();
                    showSetNewPasscodeDialog("Set New Passcode");
                } else {
                    Toast.makeText(getContext(), "Verification failed. Incorrect password.", Toast.LENGTH_SHORT).show();
                }
            });
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showSetNewPasscodeDialog(String title) {
        if (getContext() == null) return;
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle(title);

        View viewInflated = LayoutInflater.from(getContext()).inflate(R.layout.dialog_passcode, null);
        final EditText newPasscodeInput = viewInflated.findViewById(R.id.passcode_input);
        newPasscodeInput.setHint("Enter New 4-Digit Passcode");
        builder.setView(viewInflated);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String newPass = newPasscodeInput.getText().toString();
            if (newPass.length() == 4) {
                SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getContext());
                prefs.edit().putString("chat_passcode", newPass).apply();
                Toast.makeText(getContext(), "Passcode changed successfully", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "New passcode must be 4 digits", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }
}