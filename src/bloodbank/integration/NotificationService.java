package bloodbank.integration;

import bloodbank.model.BloodBank;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * STUB of Nour's NotificationService (UC-04, FR-39/40). Kareem only needs one call:
 * notifyBankStaff(bank, message) for low-stock and expiry alerts (UC-25).
 * Nour replaces the body with real in-app + simulated SMS/email delivery.
 */
public class NotificationService {
    private final List<String> sent = new ArrayList<>();
    private boolean echoToConsole = true;

    public void setEchoToConsole(boolean echo) {
        this.echoToConsole = echo;
    }

    public synchronized void notifyBankStaff(BloodBank bank, String message) {
        String line = "[ALERT -> staff of " + bank.getName() + "] " + message;
        sent.add(line);
        if (echoToConsole) System.out.println(line);
    }

    public synchronized List<String> getSent() {
        return Collections.unmodifiableList(new ArrayList<>(sent));
    }
}
