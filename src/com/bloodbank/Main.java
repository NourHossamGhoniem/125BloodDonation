package com.bloodbank;

import com.bloodbank.controller.AppointmentController;
import com.bloodbank.controller.InventoryController;
import com.bloodbank.repository.DataStore;
import com.bloodbank.repository.DonorDemoData;
import com.bloodbank.ui.LoginScreen;
import com.bloodbank.ui.ModuleWiring;

import javax.swing.SwingUtilities;


public class Main {

    public static void main(String[] args) {
        DataStore.getInstance().seedDemoData();
        DonorDemoData.seed();
        ModuleWiring.connect();
        InventoryController.getInstance().runDailyCheck();
        AppointmentController.getInstance().startReminderScheduler();
        SwingUtilities.invokeLater(() -> new LoginScreen().setVisible(true));
    }
}
