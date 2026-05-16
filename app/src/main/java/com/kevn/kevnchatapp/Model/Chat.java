package com.kevn.kevnchatapp.Model;

public class Chat {

    private String sender;
    private String receiver;
    private String message;
    private String messageId;
    private long timestamp; // NEW

    public Chat(String sender, String receiver, String message) {
        this.sender = sender;
        this.receiver = receiver;
        this.message = message;
    }

    public Chat() {
    }

    public String getSender() { return sender; }
    public void setSender(String sender) { this.sender = sender; }
    public String getReceiver() { return receiver; }
    public void setReceiver(String receiver) { this.receiver = receiver; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public long getTimestamp() { return timestamp; } // NEW
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; } // NEW
}