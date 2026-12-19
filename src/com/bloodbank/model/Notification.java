package com.bloodbank.model;

import com.bloodbank.enums.NotificationChannel;

import java.time.LocalDateTime;

/**
 * Notification - one message sent to a user.
 * Owner: Nour
 *
 * channel = SMS if the SMS went through, IN_APP if all SMS attempts failed
 * (see NotificationService).
 */
public class Notification {

    private static int nextId = 1;

    private int notificationId;
    private User recipient;
    private String message;
    private NotificationChannel channel;
    private LocalDateTime sentAt;
    private int smsAttempts;
    private boolean isRead = false;

    public Notification(User recipient, String message, NotificationChannel channel, int smsAttempts) {
        this.notificationId = nextId++;
        this.recipient = recipient;
        this.message = message;
        this.channel = channel;
        this.smsAttempts = smsAttempts;
        this.sentAt = LocalDateTime.now();
    }

    public void markRead() {
        isRead = true;
    }

    public int getNotificationId() { return notificationId; }
    public User getRecipient() { return recipient; }
    public String getMessage() { return message; }
    public NotificationChannel getChannel() { return channel; }
    public LocalDateTime getSentAt() { return sentAt; }
    public int getSmsAttempts() { return smsAttempts; }
    public boolean isRead() { return isRead; }
}
