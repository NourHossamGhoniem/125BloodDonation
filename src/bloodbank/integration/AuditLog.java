package bloodbank.integration;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * STUB of Nour's AuditLog (FR-46, NFR-18). Everyone calls record(actor, action, details).
 * Nour keeps this method signature when replacing the class.
 */
public class AuditLog {

    public static class Entry {
        private final LocalDateTime time;
        private final String actor;
        private final String action;
        private final String details;

        public Entry(String actor, String action, String details) {
            this.time = LocalDateTime.now();
            this.actor = actor;
            this.action = action;
            this.details = details;
        }

        public LocalDateTime getTime() { return time; }
        public String getActor() { return actor; }
        public String getAction() { return action; }
        public String getDetails() { return details; }

        @Override
        public String toString() {
            return time.withNano(0) + " | " + actor + " | " + action + " | " + details;
        }
    }

    private final List<Entry> entries = new ArrayList<>();

    public synchronized void record(String actor, String action, String details) {
        entries.add(new Entry(actor, action, details));
    }

    public synchronized List<Entry> getEntries() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }
}
