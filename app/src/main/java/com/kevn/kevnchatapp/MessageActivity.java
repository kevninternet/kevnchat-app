package com.kevn.kevnchatapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.kevn.kevnchatapp.Adapter.MessageAdapter;
import com.kevn.kevnchatapp.Model.Chat;
import com.kevn.kevnchatapp.Model.User;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

public class MessageActivity extends AppCompatActivity {

    CircleImageView profile_image;
    TextView username;
    ImageButton btn_send;
    EditText text_send;
    MessageAdapter messageAdapter;
    List<Chat> mchat;
    RecyclerView recyclerView;
    FirebaseUser fuser;
    DatabaseReference reference;
    Intent intent;

    // We only need the current user's cipher map
    private Map<Character, Character> myCipherMap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_message);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle("");
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(view -> finish());

        recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setHasFixedSize(true);
        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(getApplicationContext());
        linearLayoutManager.setStackFromEnd(true);
        recyclerView.setLayoutManager(linearLayoutManager);

        profile_image = findViewById(R.id.profile_image);
        username = findViewById(R.id.username);
        btn_send = findViewById(R.id.btn_send);
        text_send = findViewById(R.id.text_send);

        intent = getIntent();
        final String theirUserid = intent.getStringExtra("userid");
        fuser = FirebaseAuth.getInstance().getCurrentUser();

        // Load only the current user's cipher map
        loadMyCipherMap();

        btn_send.setOnClickListener(view -> {
            String msg = text_send.getText().toString();
            if (!msg.equals("")){
                // Send the original, unencrypted message
                sendMessage(fuser.getUid(), theirUserid, msg);
            } else {
                Toast.makeText(MessageActivity.this, "You can't send empty message", Toast.LENGTH_SHORT).show();
            }
            text_send.setText("");
        });

        reference = FirebaseDatabase.getInstance().getReference("Users").child(theirUserid);
        reference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                User user = dataSnapshot.getValue(User.class);
                if (user == null) return;
                username.setText(user.getUsername());
                if (user.getImageURL().equals("boy_avatar")) {
                    profile_image.setImageDrawable(ContextCompat.getDrawable(MessageActivity.this, R.drawable.ic_avatar_boy));
                } else if (user.getImageURL().equals("girl_avatar")) {
                    profile_image.setImageDrawable(ContextCompat.getDrawable(MessageActivity.this, R.drawable.ic_avatar_girl));
                } else {
                    profile_image.setImageResource(R.mipmap.ic_launcher);
                }
                readMessages(fuser.getUid(), theirUserid, user.getImageURL());
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {}
        });
    }

    private void sendMessage(String sender, final String receiver, String originalMessage){
        DatabaseReference reference = FirebaseDatabase.getInstance().getReference();

        HashMap<String, Object> hashMap = new HashMap<>();
        hashMap.put("sender", sender);
        hashMap.put("receiver", receiver);
        hashMap.put("message", originalMessage); // Save the original message
        hashMap.put("timestamp", ServerValue.TIMESTAMP); // Add timestamp for sorting

        String messageId = reference.child("Chats").push().getKey();
        hashMap.put("messageId", messageId);

        if (messageId != null) {
            reference.child("Chats").child(messageId).setValue(hashMap);
        }
    }

    private void readMessages(final String myid, final String theirId, final String imageurl){
        mchat = new ArrayList<>();
        reference = FirebaseDatabase.getInstance().getReference("Chats");
        reference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                mchat.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()){
                    Chat chat = snapshot.getValue(Chat.class);
                    if (chat != null && chat.getReceiver() != null && chat.getSender() != null &&
                            (chat.getReceiver().equals(myid) && chat.getSender().equals(theirId) ||
                                    chat.getReceiver().equals(theirId) && chat.getSender().equals(myid))){
                        mchat.add(chat);
                    }
                }
                // Pass only the current user's cipher map to the adapter
                messageAdapter = new MessageAdapter(MessageActivity.this, mchat, imageurl, myCipherMap);
                recyclerView.setAdapter(messageAdapter);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {}
        });
    }

    private void loadMyCipherMap() {
        DatabaseReference cipherRef = FirebaseDatabase.getInstance().getReference("Users").child(fuser.getUid()).child("letterShift");
        cipherRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                myCipherMap = parseCipherJson(dataSnapshot);
                // If adapter already exists, update it with the new map
                if (messageAdapter != null) {
                    messageAdapter.updateCipherMap(myCipherMap);
                    messageAdapter.notifyDataSetChanged();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                myCipherMap = new HashMap<>();
            }
        });
    }

    private Map<Character, Character> parseCipherJson(DataSnapshot dataSnapshot) {
        Map<Character, Character> map = new HashMap<>();
        if (dataSnapshot.exists()) {
            String json = dataSnapshot.getValue(String.class);
            Gson gson = new Gson();
            Type type = new TypeToken<HashMap<Character, Character>>() {}.getType();
            map = gson.fromJson(json, type);
        }
        return map != null ? map : new HashMap<>();
    }
}
