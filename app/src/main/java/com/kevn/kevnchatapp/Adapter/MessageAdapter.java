package com.kevn.kevnchatapp.Adapter;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.kevn.kevnchatapp.Model.Chat;
import com.kevn.kevnchatapp.R;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.ViewHolder> {

    public static final int MSG_TYPE_LEFT = 0;
    public static final int MSG_TYPE_RIGHT = 1;

    private Context mContext;
    private List<Chat> mChat;
    private String imageurl;
    private Map<Character, Character> cipherMap;
    FirebaseUser fuser;

    public MessageAdapter(Context mContext, List<Chat> mChat, String imageurl, Map<Character, Character> cipherMap){
        this.mContext = mContext;
        this.mChat = mChat;
        this.imageurl = imageurl;
        this.cipherMap = cipherMap != null ? cipherMap : new HashMap<>();
        this.fuser = FirebaseAuth.getInstance().getCurrentUser();
    }

    public void updateCipherMap(Map<Character, Character> newCipherMap) {
        this.cipherMap = newCipherMap != null ? newCipherMap : new HashMap<>();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == MSG_TYPE_RIGHT) {
            View view = LayoutInflater.from(mContext).inflate(R.layout.chat_item_right, parent, false);
            return new ViewHolder(view);
        } else {
            View view = LayoutInflater.from(mContext).inflate(R.layout.chat_item_left, parent, false);
            return new ViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Chat chat = mChat.get(position);
        String originalMessage = chat.getMessage();
        String displayText = applyCipher(originalMessage, cipherMap);
        holder.show_message.setText(displayText);

        if (imageurl.equals("boy_avatar")) {
            holder.profile_image.setImageDrawable(ContextCompat.getDrawable(mContext, R.drawable.ic_avatar_boy));
        } else if (imageurl.equals("girl_avatar")) {
            holder.profile_image.setImageDrawable(ContextCompat.getDrawable(mContext, R.drawable.ic_avatar_girl));
        } else {
            holder.profile_image.setImageResource(R.mipmap.ic_launcher);
        }

        // Allow long press on ALL messages
        holder.itemView.setOnLongClickListener(v -> {
            showOptionsDialog(chat);
            return true;
        });
    }

    @Override
    public int getItemCount() { return mChat.size(); }

    @Override
    public int getItemViewType(int position) {
        return mChat.get(position).getSender().equals(fuser.getUid()) ? MSG_TYPE_RIGHT : MSG_TYPE_LEFT;
    }

    private String applyCipher(String text, Map<Character, Character> map) {
        if (map.isEmpty()) return text;
        StringBuilder result = new StringBuilder();
        for (char c : text.toCharArray()) {
            result.append(map.getOrDefault(c, c));
        }
        return result.toString();
    }

    private void showOptionsDialog(final Chat chat) {
        String[] options = {"Show Original Message", "Delete Message"};
        new AlertDialog.Builder(mContext)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) showPasscodeDialogForOriginalMessage(chat);
                    else if (which == 1) showDeleteConfirmationDialog(chat);
                }).show();
    }

    private void showPasscodeDialogForOriginalMessage(final Chat chat) {
        View viewInflated = LayoutInflater.from(mContext).inflate(R.layout.dialog_passcode, null);
        final EditText input = viewInflated.findViewById(R.id.passcode_input);
        new AlertDialog.Builder(mContext)
                .setTitle("Enter Passcode to View Original")
                .setView(viewInflated)
                .setPositiveButton("View", (dialog, which) -> {
                    String enteredPasscode = input.getText().toString();
                    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(mContext);
                    String savedPasscode = prefs.getString("chat_passcode", "");
                    if (enteredPasscode.equals(savedPasscode)) {
                        showOriginalMessage(chat.getMessage());
                    } else {
                        Toast.makeText(mContext, "Incorrect Passcode", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showOriginalMessage(String message) {
        new AlertDialog.Builder(mContext)
                .setTitle("Original Message")
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    private void showDeleteConfirmationDialog(final Chat chat) {
        new AlertDialog.Builder(mContext)
                .setTitle("Delete Message")
                .setMessage("Are you sure you want to permanently delete this message?")
                .setPositiveButton("Delete", (dialog, which) -> deleteMessageFromFirebase(chat))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteMessageFromFirebase(Chat chat) {
        if (chat.getMessageId() == null || chat.getMessageId().isEmpty()) {
            Toast.makeText(mContext, "Could not delete message. ID is missing.", Toast.LENGTH_SHORT).show();
            return;
        }
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("Chats").child(chat.getMessageId());
        ref.removeValue().addOnCompleteListener(task -> {
            if (task.isSuccessful()) Toast.makeText(mContext, "Message deleted", Toast.LENGTH_SHORT).show();
            else Toast.makeText(mContext, "Failed to delete message", Toast.LENGTH_SHORT).show();
        });
    }

    public static class ViewHolder extends RecyclerView.ViewHolder{
        public TextView show_message;
        public ImageView profile_image;
        public ViewHolder(View itemView) {
            super(itemView);
            show_message = itemView.findViewById(R.id.show_message);
            profile_image = itemView.findViewById(R.id.profile_image);
        }
    }
}