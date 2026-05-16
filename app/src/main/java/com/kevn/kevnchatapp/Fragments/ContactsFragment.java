package com.kevn.kevnchatapp.Fragments;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.kevn.kevnchatapp.Adapter.UserAdapter;
import com.kevn.kevnchatapp.Model.User;
import com.kevn.kevnchatapp.R;

import java.util.ArrayList;
import java.util.List;

public class ContactsFragment extends Fragment {

    private RecyclerView recyclerView;
    private UserAdapter userAdapter;
    private List<User> mContacts;
    private List<String> mContactIds;

    private Button addContactButton;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_contacts, container, false);

        recyclerView = view.findViewById(R.id.recycler_view);
        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        mContacts = new ArrayList<>();
        mContactIds = new ArrayList<>();

        // Correctly initialize UserAdapter: isContactList=true, isChatList=false
        userAdapter = new UserAdapter(getContext(), mContacts, true, false);
        recyclerView.setAdapter(userAdapter);

        readContactIds();

        addContactButton = view.findViewById(R.id.add_contact_button);
        addContactButton.setOnClickListener(v -> showAddContactDialog());

        return view;
    }

    private void readContactIds() {
        FirebaseUser fuser = FirebaseAuth.getInstance().getCurrentUser();
        if (fuser == null) return;

        DatabaseReference reference = FirebaseDatabase.getInstance().getReference("Contacts").child(fuser.getUid());
        reference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (getContext() == null) {
                    return;
                }
                mContactIds.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    mContactIds.add(snapshot.getKey());
                }
                readContacts();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {}
        });
    }

    private void readContacts() {
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("Users");
        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (getContext() == null) {
                    return;
                }
                mContacts.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    User user = snapshot.getValue(User.class);
                    if (user != null && mContactIds.contains(user.getId())) {
                        mContacts.add(user);
                    }
                }
                userAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {}
        });
    }

    private void showAddContactDialog() {
        if (getContext() == null) return;
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Add Contact by Username");

        View viewInflated = LayoutInflater.from(getContext()).inflate(R.layout.fragment_add_contact, (ViewGroup) getView(), false);
        final EditText input = viewInflated.findViewById(R.id.username_input);
        Button dialogAddButton = viewInflated.findViewById(R.id.add_button);
        dialogAddButton.setVisibility(View.GONE);

        builder.setView(viewInflated);

        builder.setPositiveButton("Add", (dialog, which) -> {
            String username = input.getText().toString().trim();
            if (!username.isEmpty()) {
                searchAndAddUser(username);
            } else {
                Toast.makeText(getContext(), "Username cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void searchAndAddUser(final String username) {
        final FirebaseUser fuser = FirebaseAuth.getInstance().getCurrentUser();
        if (fuser == null) return;
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("Users");
        Query query = usersRef.orderByChild("username").equalTo(username);

        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (!dataSnapshot.exists()) {
                    Toast.makeText(getContext(), "User not found.", Toast.LENGTH_SHORT).show();
                    return;
                }

                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    final User userToAdd = snapshot.getValue(User.class);
                    if (userToAdd != null) {
                        if (userToAdd.getId().equals(fuser.getUid())) {
                            Toast.makeText(getContext(), "You cannot add yourself.", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        DatabaseReference contactRef = FirebaseDatabase.getInstance().getReference("Contacts")
                                .child(fuser.getUid()).child(userToAdd.getId());
                        contactRef.setValue(true).addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                Toast.makeText(getContext(), userToAdd.getUsername() + " added to contacts.", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(getContext(), "Failed to add contact.", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(getContext(), "Database error: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
