package com.bloodbank.service;

import com.bloodbank.enums.NotificationChannel;
import com.bloodbank.model.Notification;
import com.bloodbank.model.SystemConfig;
import com.bloodbank.model.User;
import com.bloodbank.repository.DataStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * NotificationService - sends messages to users.
 * Owner: Nour
 *
 * Rule (NFR-06): try SMS up to 3 times. Every message is also kept in the app
 * (Notifications button), so if all SMS attempts fail the user still gets it.
 * channel = SMS when the SMS went through, IN_APP when only the in-app copy exists.
 *
 * SMS is simulated (printed to the console). It fails if the phone number
 * is not 11 digits, or randomly using "sms.failRate" from SystemConfig.
 *
 * Teammates use it like this:
 *   NotificationService.getInstance().notifyUser(donor, "Your appointment is confirmed");
 */
public class NotificationService {

    private static NotificationService instance;

    public static NotificationService getInstance() {
        if (instance == null) {
            instance = new NotificationService();
        }
        return instance;
    }

    private final DataStore store = DataStore.getInstance();
    private final Random random = new Random();

    private NotificationService() {
    }

    public Notification notifyUser(User user, String message) {
        SystemConfig config = store.getConfig();
        int maxAttempts = config.getInt("sms.maxAttempts");

        int attempts = 0;
        boolean sent = false;
        while (attempts < maxAttempts && !sent) {
            attempts++;
            sent = trySendSms(user.getPhone(), message);
            System.out.println("[SMS] attempt " + attempts + " to " + user.getPhone() + ": " + (sent ? "OK" : "FAILED"));
        }

        NotificationChannel channel;
        if (sent) {
            channel = NotificationChannel.SMS;
        } else {
            channel = NotificationChannel.IN_APP;
            store.addLog("SYSTEM", "SMS_FALLBACK",
                    "SMS to " + user.getEmail() + " failed " + attempts + " times, saved as in-app notification");
        }

        Notification notification = new Notification(user, message, channel, attempts);
        store.getNotifications().add(notification);
        return notification;
    }

    /**
     * Sends an email (simulated: printed to the console) and keeps a copy
     * in the user's notifications. Used for the password reset code (FR-04).
     */
    public Notification sendEmail(User user, String message) {
        System.out.println("[EMAIL] to " + user.getEmail() + ": " + message);
        Notification notification = new Notification(user, message, NotificationChannel.EMAIL, 0);
        store.getNotifications().add(notification);
        return notification;
    }

    private boolean trySendSms(String phone, String message) {
        if (phone == null || !phone.matches("\\d{11}")) {
            return false; // invalid number, can never succeed
        }
        double failRate = store.getConfig().getDouble("sms.failRate");
        return random.nextDouble() >= failRate;
    }

    /** All notifications of a user, newest first (shown in the dashboard). */
    public List<Notification> getNotificationsFor(User user) {
        List<Notification> result = new ArrayList<>();
        for (Notification n : store.getNotifications()) {
            if (n.getRecipient() == user) {
                result.add(0, n);
            }
        }
        return result;
    }

    public int countUnread(User user) {
        int count = 0;
        for (Notification n : store.getNotifications()) {
            if (n.getRecipient() == user && !n.isRead()) {
                count++;
            }
        }
        return count;
    }

    public void markAllRead(User user) {
        for (Notification n : store.getNotifications()) {
            if (n.getRecipient() == user) {
                n.markRead();
            }
        }
    }
}
