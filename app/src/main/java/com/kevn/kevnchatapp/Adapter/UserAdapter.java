package com.kevn.kevnchatapp.Adapter;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.kevn.kevnchatapp.MessageActivity;
import com.kevn.kevnchatapp.Model.Chat;
import com.kevn.kevnchatapp.Model.User;
import com.kevn.kevnchatapp.R;

import java.util.List;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.ViewHolder> {

    private Context mContext;
    private List<User> mUsers;
    private boolean isContactList;
    private boolean isChatList; // NEW FLAG

    // UPDATED CONSTRUCTOR
    public UserAdapter(Context mContext, List<User> mUsers, boolean isContactList, boolean isChatList){
        this.mUsers = mUsers;
        this.mContext = mContext;
        this.isContactList = isContactList;
        this.isChatList = isChatList; // NEW
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(mContext).inflate(R.layout.user_item, parent, false);
        return new UserAdapter.ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final User user = mUsers.get(position);
        holder.username.setText(user.getUsername());

        if (user.getImageURL().equals("boy_avatar")) {
            holder.profile_image.setImageDrawable(ContextCompat.getDrawable(mContext, R.drawable.ic_avatar_boy));
        } else if (user.getImageURL().equals("girl_avatar")) {
            holder.profile_image.setImageDrawable(ContextCompat.getDrawable(mContext, R.drawable.ic_avatar_girl));
        } else {
            holder.profile_image.setImageResource(R.mipmap.ic_launcher);
        }

        holder.itemView.setOnClickListener(view -> {
            Intent intent = new Intent(mContext, MessageActivity.class);
            intent.putExtra("userid", user.getId());
            mContext.startActivity(intent);
        });

        if (isContactList) {
            holder.itemView.setOnLongClickListener(v -> {
                showDeleteContactDialog(user);
                return true;
            });
        }

        // NEW: Long click listener for deleting entire chats
        if (isChatList) {
            holder.itemView.setOnLongClickListener(v -> {
                showDeleteConversationDialog(user);
                return true;
            });
        }
    }

    private void showDeleteContactDialog(final User user) {
        AlertDialog.Builder builder = new AlertDialog.Builder(mContext);
        builder.setTitle("Delete Contact");
        builder.setMessage("Are you sure you want to delete " + user.getUsername() + " from your contacts?");
        builder.setPositiveButton("Delete", (dialog, which) -> deleteContact(user.getId()));
        builder.setNegativeButton("Cancel", null);
        builder.create().show();
    }

    private void deleteContact(String userIdToDelete) {
        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        DatabaseReference contactRef = FirebaseDatabase.getInstance().getReference("Contacts")
                .child(currentUserId).child(userIdToDelete);

        contactRef.removeValue().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(mContext, "Contact deleted.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(mContext, "Failed to delete contact.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // NEW: Method to show conversation delete confirmation
    private void showDeleteConversationDialog(final User user) {
        AlertDialog.Builder builder = new AlertDialog.Builder(mContext);
        builder.setTitle("Delete Chat");
        builder.setMessage("Are you sure you want to permanently delete your entire chat history with " + user.getUsername() + "?");
        builder.setPositiveButton("Delete", (dialog, which) -> deleteConversation(user.getId()));
        builder.setNegativeButton("Cancel", null);
        builder.create().show();
    }

    // NEW: Method to delete all messages between two users
    private void deleteConversation(String otherUserId) {
        FirebaseUser fuser = FirebaseAuth.getInstance().getCurrentUser();
        if (fuser == null) return;
        String myId = fuser.getUid();

        DatabaseReference chatsRef = FirebaseDatabase.getInstance().getReference("Chats");
        chatsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Chat chat = snapshot.getValue(Chat.class);
                    if (chat != null &&
                            (chat.getSender().equals(myId) && chat.getReceiver().equals(otherUserId) ||
                                    chat.getSender().equals(otherUserId) && chat.getReceiver().equals(myId))) {
                        snapshot.getRef().removeValue();
                    }
                }
                Toast.makeText(mContext, "Chat deleted.", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(mContext, "Failed to delete chat.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return mUsers.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder{
        public TextView username;
        public ImageView profile_image;

        public ViewHolder(View itemView) {
            super(itemView);
            username = itemView.findViewById(R.id.username);
            profile_image = itemView.findViewById(R.id.profile_image);
        }
    }
}