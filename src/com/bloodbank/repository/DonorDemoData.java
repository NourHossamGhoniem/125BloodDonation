package com.bloodbank.repository;

import com.bloodbank.controller.AppointmentController;
import com.bloodbank.model.BloodBank;
import com.bloodbank.model.DonationDrive;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * DonorDemoData - demo donation drives so "Find Drives" and "Book Appointment" have something to show.
 * Owner: Sama. Call DonorDemoData.seed() once after DataStore.seedDemoData() (see README_SAMA_PART.md).
 */
public class DonorDemoData {
    private DonorDemoData() {}

    public static void seed() {
        List<BloodBank> banks = DataStore.getInstance().getBloodBanks();
        if (banks.size() < 2 || !AppointmentRepository.getInstance().findAllDrives().isEmpty()) return;
        AppointmentController ac = AppointmentController.getInstance();
        DonationDrive giza = ac.createDrive(banks.get(1), "Zewail City Campus", "Giza", LocalDate.now().plusDays(7), 20);
        for (int h = 10; h <= 13; h++) giza.addSlot(LocalTime.of(h, 0), 5);
        DonationDrive cairo = ac.createDrive(banks.get(0), "Cairo University Hall", "Cairo", LocalDate.now().plusDays(10), 30);
        for (int h = 9; h <= 12; h++) cairo.addSlot(LocalTime.of(h, 0), 8);
    }
}
