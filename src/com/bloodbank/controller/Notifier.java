package com.bloodbank.controller;

/**
 * Tiny bridge to Nour's NotificationService.
 * audience examples: "BANK_STAFF:3", "HOSPITAL:2", "DONOR:17".
 * Wiring example:  Notifier n = (aud, msg) -> notificationService.send(aud, msg);
 */
@FunctionalInterface
public interface Notifier {
    void send(String audience, String message);

    /** Default: just print (used until NotificationService is connected). */
    Notifier CONSOLE = (audience, message) -> System.out.println("[NOTIFY -> " + audience + "] " + message);
}
