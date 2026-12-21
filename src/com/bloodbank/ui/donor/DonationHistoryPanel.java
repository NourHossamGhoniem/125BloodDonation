package com.bloodbank.ui.donor;

import com.bloodbank.controller.DonorController;
import com.bloodbank.model.Donor;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * DonationHistoryPanel - UC-09 Donation history (date, place, units produced).
 * Owner: Sama. Rows come from the history provider that Kareem's donation module registers.
 */
public class DonationHistoryPanel extends JPanel {
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Date", "Blood bank", "Units produced"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    public DonationHistoryPanel() { this(FormUtil.currentDonor()); }

    public DonationHistoryPanel(Donor donor) {
        if (donor == null) { FormUtil.showNeedLogin(this); return; }
        setLayout(new BorderLayout());
        add(FormUtil.title("My Donation History"), BorderLayout.NORTH);
        add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(e -> load(donor));
        JPanel south = new JPanel(); south.add(refresh);
        add(south, BorderLayout.SOUTH);
        load(donor);
    }

    private void load(Donor donor) {
        model.setRowCount(0);
        for (DonorController.HistoryEntry h : DonorController.getInstance().viewHistory(donor))
            model.addRow(new Object[]{h.getDate(), h.getPlace(), h.getUnits()});
    }
}
