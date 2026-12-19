package com.bloodbank.controller;


@FunctionalInterface
public interface Notifier {
    void send(String audience, String message);

    Notifier CONSOLE = (audience, message) -> System.out.println("[NOTIFY -> " + audience + "] " + message);
}
