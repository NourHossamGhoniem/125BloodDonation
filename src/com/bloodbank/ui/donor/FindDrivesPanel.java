package com.bloodbank.ui.donor;

import com.bloodbank.controller.DonorController;
import com.bloodbank.model.BloodBank;
import com.bloodbank.model.Donor;
import com.bloodbank.model.DonationDrive;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * FindDrivesPanel - UC-10 Find blood banks and upcoming donation drives by city.
 * Owner: Sama
 */
public class FindDrivesPanel extends JPanel {
    private final DefaultTableModel banks = new DefaultTableModel(new String[]{"Blood bank", "Address", "Phone", "Working hours"}, 0);
    private final DefaultTableModel drives = new DefaultTableModel(new String[]{"Location", "Date", "Capacity"}, 0);

    public FindDrivesPanel() { this(defaultCity()); }

    private static String defaultCity() { Donor d = FormUtil.currentDonor(); return d == null ? "" : d.getCity(); }

    public FindDrivesPanel(String defaultCity) {
        setLayout(new BorderLayout());
        JTextField city = new JTextField(defaultCity == null ? "" : defaultCity, 15);
        JButton search = new JButton("Search");
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("City:")); top.add(city); top.add(search);
        JPanel north = new JPanel(new BorderLayout());
        north.add(FormUtil.title("Find Blood Banks and Drives"), BorderLayout.NORTH);
        north.add(top, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(2, 1, 0, 8));
        center.add(wrap("Blood banks", new JTable(banks)));
        center.add(wrap("Upcoming donation drives", new JTable(drives)));
        add(center, BorderLayout.CENTER);

        search.addActionListener(e -> {
            banks.setRowCount(0); drives.setRowCount(0);
            for (BloodBank b : DonorController.getInstance().findBloodBanksByCity(city.getText()))
                banks.addRow(new Object[]{b.getName(), b.getAddress(), b.getPhone(), b.getWorkingHours()});
            for (DonationDrive d : DonorController.getInstance().findDrivesByCity(city.getText()))
                drives.addRow(new Object[]{d.getLocation(), d.getDate(), d.getCapacity()});
        });
        search.doClick();
    }

    private static JComponent wrap(String title, JTable t) {
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(BorderFactory.createTitledBorder(title));
        return sp;
    }
}
