package com.bloodbank;

import com.bloodbank.repository.DataStore;
import com.bloodbank.ui.LoginScreen;

import javax.swing.SwingUtilities;

/**
 * Main - starts the application.
 * Owner: Nour - Entry point (loads seed data & opens Login UI)
 */
public class Main {

    public static void main(String[] args) {
        DataStore.getInstance().seedDemoData();
        SwingUtilities.invokeLater(() -> new LoginScreen().setVisible(true));
    }
}
