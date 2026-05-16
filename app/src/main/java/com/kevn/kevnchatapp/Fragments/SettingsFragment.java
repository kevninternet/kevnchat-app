package com.kevn.kevnchatapp.Fragments;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.StyleSpan;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.kevn.kevnchatapp.R;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class SettingsFragment extends PreferenceFragmentCompat {

    private DatabaseReference userCipherRef;
    private FirebaseUser fuser;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences, rootKey);

        fuser = FirebaseAuth.getInstance().getCurrentUser();
        if (fuser == null) {
            Toast.makeText(getContext(), "You must be logged in to change settings.", Toast.LENGTH_SHORT).show();
            if (getActivity() != null) {
                getActivity().finish();
            }
            return;
        }
        userCipherRef = FirebaseDatabase.getInstance().getReference("Users").child(fuser.getUid()).child("letterShift");

        loadCipherFromFirebase();

        Preference submitButton = findPreference("submit_cipher");
        if (submitButton != null) {
            submitButton.setOnPreferenceClickListener(preference -> {
                validateAndSaveChanges();
                return true;
            });
        }
    }

    private void setupPreferenceListeners() {
        for (char c = 'a'; c <= 'z'; c++) {
            EditTextPreference pref = findPreference("cipher_" + c);
            if (pref != null) {
                pref.setOnPreferenceChangeListener((preference, newValue) -> {
                    updateSummary(pref, (String) newValue);
                    return true; // Return true to update the preference's internal state
                });
            }
        }
    }

    private void loadCipherFromFirebase() {
        userCipherRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                Map<Character, Character> savedMap = new HashMap<>();
                if (dataSnapshot.exists()) {
                    String json = dataSnapshot.getValue(String.class);
                    Gson gson = new Gson();
                    Type type = new TypeToken<HashMap<Character, Character>>() {}.getType();
                    savedMap = gson.fromJson(json, type);
                }

                for (char c = 'a'; c <= 'z'; c++) {
                    EditTextPreference pref = findPreference("cipher_" + c);
                    if (pref != null) {
                        // If a mapping exists in our saved map, use it. Otherwise, default to the letter itself.
                        char mappedChar = savedMap.getOrDefault(c, c);
                        pref.setText(String.valueOf(mappedChar));
                        updateSummary(pref, String.valueOf(mappedChar));
                    }
                }
                // After loading initial values, set up listeners to handle user changes
                setupPreferenceListeners();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {}
        });
    }

    private void updateSummary(Preference preference, String value) {
        char originalChar = preference.getKey().charAt(preference.getKey().length() - 1);
        String summaryText = "Mapped to: " + value;

        if (value.equals(String.valueOf(originalChar))) {
            // Default value, style normally
            preference.setSummary(summaryText);
        } else {
            // Changed value, make it bold
            Spannable summary = new SpannableString(summaryText);
            summary.setSpan(new StyleSpan(Typeface.BOLD), 0, summary.length(), 0);
            preference.setSummary(summary);
        }
    }

    private void validateAndSaveChanges() {
        Map<Character, Character> cipherMap = new HashMap<>();
        Set<Character> usedValues = new HashSet<>();
        boolean isValid = true;

        for (char c = 'a'; c <= 'z'; c++) {
            EditTextPreference pref = findPreference("cipher_" + c);
            if (pref == null) continue;

            String value = pref.getText();
            if (value == null || value.length() != 1 || !Character.isLowerCase(value.charAt(0))) {
                Toast.makeText(getContext(), "Invalid input for '" + c + "'. Must be a single lowercase letter.", Toast.LENGTH_LONG).show();
                isValid = false;
                break;
            }

            char mappedChar = value.charAt(0);
            if (usedValues.contains(mappedChar)) {
                Toast.makeText(getContext(), "The letter '" + mappedChar + "' is used more than once.", Toast.LENGTH_LONG).show();
                isValid = false;
                break;
            }

            usedValues.add(mappedChar);
            // We save the full mapping now, not just the changes
            cipherMap.put(c, mappedChar);
        }

        if (isValid) {
            saveCipherMapToFirebase(cipherMap);
        }
    }

    private void saveCipherMapToFirebase(Map<Character, Character> map) {
        // Create a map containing only the shifted values to save space
        Map<Character, Character> shiftedMap = new HashMap<>();
        for(Map.Entry<Character, Character> entry : map.entrySet()){
            if(entry.getKey() != entry.getValue()){
                shiftedMap.put(entry.getKey(), entry.getValue());
            }
        }

        Gson gson = new Gson();
        String json = gson.toJson(shiftedMap);
        userCipherRef.setValue(json).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(getContext(), "Cipher saved successfully!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "Failed to save cipher.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}