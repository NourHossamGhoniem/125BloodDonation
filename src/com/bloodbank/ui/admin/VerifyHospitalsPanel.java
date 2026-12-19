package com.bloodbank.ui.admin;

import com.bloodbank.controller.AdminController;
import com.bloodbank.enums.HospitalStatus;
import com.bloodbank.model.Hospital;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * VerifyHospitalsPanel - admin approves or rejects newly registered hospitals.
 * Owner: Nour
 */
public class VerifyHospitalsPanel extends JPanel {

    private final AdminController controller = new AdminController();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Name", "License No.", "Address", "Status", "Registered", "Rejection Reason"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JComboBox<String> filterBox = new JComboBox<>(new String[]{"Pending only", "All hospitals"});
    private List<Hospital> shown = new ArrayList<>();

    public VerifyHospitalsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Hospital Verification");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        filterPanel.add(new JLabel("Show:"));
        filterPanel.add(filterBox);
        JPanel top = new JPanel(new BorderLayout());
        top.add(title, BorderLayout.WEST);
        top.add(filterPanel, BorderLayout.EAST);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JButton verifyButton = new JButton("Verify");
        JButton rejectButton = new JButton("Reject");
        JButton refreshButton = new JButton("Refresh");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(verifyButton);
        buttons.add(rejectButton);
        buttons.add(refreshButton);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        filterBox.addActionListener(e -> refresh());
        verifyButton.addActionListener(e -> verifySelected());
        rejectButton.addActionListener(e -> rejectSelected());
        refreshButton.addActionListener(e -> refresh());

        // reload the table every time this screen is opened
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refresh();
            }
        });
        refresh();
    }

    private void refresh() {
        HospitalStatus filter = filterBox.getSelectedIndex() == 0 ? HospitalStatus.PENDING_VERIFICATION : null;
        shown = controller.getHospitals(filter);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        model.setRowCount(0);
        for (Hospital h : shown) {
            model.addRow(new Object[]{
                    h.getHospitalId(), h.getName(), h.getLicenseNumber(), h.getAddress(), h.getStatus(),
                    h.getRegisteredAt().format(fmt), h.getRejectionReason() == null ? "" : h.getRejectionReason()
            });
        }
    }

    private Hospital getSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a hospital first.");
            return null;
        }
        return shown.get(row);
    }

    private void verifySelected() {
        Hospital h = getSelected();
        if (h == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Verify \"" + h.getName() + "\" (license " + h.getLicenseNumber() + ")?",
                "Confirm verification", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.verifyHospital(h);
            JOptionPane.showMessageDialog(this, "Hospital verified. Its staff have been notified.");
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    private void rejectSelected() {
        Hospital h = getSelected();
        if (h == null) {
            return;
        }
        String reason = JOptionPane.showInputDialog(this, "Reason for rejecting \"" + h.getName() + "\":");
        if (reason == null) {
            return; // cancelled
        }
        try {
            controller.rejectHospital(h, reason);
            JOptionPane.showMessageDialog(this, "Hospital rejected. Its staff have been notified.");
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }
}
