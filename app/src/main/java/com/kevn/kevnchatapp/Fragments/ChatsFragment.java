package com.kevn.kevnchatapp.Fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.kevn.kevnchatapp.Adapter.UserAdapter;
import com.kevn.kevnchatapp.Model.Chat;
import com.kevn.kevnchatapp.Model.User;
import com.kevn.kevnchatapp.R;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatsFragment extends Fragment {

    private RecyclerView recyclerView;
    private UserAdapter userAdapter;
    private List<User> mUsers;
    private Map<String, Long> userLastMessageTimes;

    FirebaseUser fuser;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chats, container, false);

        recyclerView = view.findViewById(R.id.recycler_view);
        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        fuser = FirebaseAuth.getInstance().getCurrentUser();
        mUsers = new ArrayList<>();
        userLastMessageTimes = new HashMap<>();

        DatabaseReference chatsRef = FirebaseDatabase.getInstance().getReference("Chats");
        chatsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                userLastMessageTimes.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Chat chat = snapshot.getValue(Chat.class);
                    if (chat == null || fuser == null) continue;

                    String chatPartnerId = "";
                    if (chat.getSender().equals(fuser.getUid())) {
                        chatPartnerId = chat.getReceiver();
                    } else if (chat.getReceiver().equals(fuser.getUid())) {
                        chatPartnerId = chat.getSender();
                    }

                    if (!chatPartnerId.isEmpty()) {
                        long timestamp = chat.getTimestamp();
                        if (!userLastMessageTimes.containsKey(chatPartnerId) || timestamp > userLastMessageTimes.get(chatPartnerId)) {
                            userLastMessageTimes.put(chatPartnerId, timestamp);
                        }
                    }
                }
                readChats();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {}
        });

        return view;
    }

    private void readChats() {
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("Users");
        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (getContext() == null) return;
                mUsers.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    User user = snapshot.getValue(User.class);
                    if (user != null && userLastMessageTimes.containsKey(user.getId())) {
                        mUsers.add(user);
                    }
                }

                // Sort users based on the timestamp of their last message
                Collections.sort(mUsers, (u1, u2) ->
                        userLastMessageTimes.get(u2.getId()).compareTo(userLastMessageTimes.get(u1.getId()))
                );

                userAdapter = new UserAdapter(getContext(), mUsers, false, true);
                recyclerView.setAdapter(userAdapter);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {}
        });
    }
}