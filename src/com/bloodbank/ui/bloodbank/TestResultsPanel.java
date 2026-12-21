package com.bloodbank.ui.bloodbank;

import com.bloodbank.controller.DonationController;
import com.bloodbank.model.BloodBank;
import com.bloodbank.model.BloodUnit;
import com.bloodbank.model.Donation;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;
import java.util.function.Supplier;

/** UC-22: enter lab results. Safe units become AVAILABLE, unsafe units are DISCARDED. */
public class TestResultsPanel extends JPanel {

    private final DonationController controller = DonationController.getInstance();
    private final Supplier<BloodBank> bank;

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Donation", "Donor", "Date", "Volume (ml)", "Units"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JTextField resultText = new JTextField("All tests negative", 24);
    private final JCheckBox safeBox = new JCheckBox("Results are safe", true);
    private final JLabel message = new JLabel(" ");
    private List<Donation> pending;

    public TestResultsPanel(Supplier<BloodBank> bank) {
        this.bank = bank;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Lab Test Results (donations waiting for results)");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        add(title, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton submit = new JButton("Submit results");
        JButton refresh = new JButton("Refresh");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(new JLabel("Result notes:"));
        actions.add(resultText);
        actions.add(safeBox);
        actions.add(submit);
        actions.add(refresh);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(actions, BorderLayout.NORTH);
        bottom.add(message, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        submit.addActionListener(e -> submit());
        refresh.addActionListener(e -> refresh());
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refresh();
            }
        });
        refresh();
    }

    private void refresh() {
        model.setRowCount(0);
        pending = controller.getDonationsAwaitingResults(bank.get());
        for (Donation d : pending) {
            StringBuilder codes = new StringBuilder();
            for (BloodUnit u : d.getUnits()) {
                codes.append(u.getUnitCode()).append(' ');
            }
            model.addRow(new Object[]{"#" + d.getDonationId(), d.getDonor().getName(), d.getDonationDate(),
                    d.getVolumeMl(), codes.toString().trim()});
        }
    }

    private void submit() {
        int row = table.getSelectedRow();
        if (row < 0) {
            show("Select a donation in the table first.", true);
            return;
        }
        if (!safeBox.isSelected()) {
            int answer = JOptionPane.showConfirmDialog(this,
                    "Mark this donation as UNSAFE? All its units will be discarded.",
                    "Confirm", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            Donation d = pending.get(row);
            controller.recordTestResult(d.getDonationId(), resultText.getText().trim(), safeBox.isSelected());
            show("Results saved for donation #" + d.getDonationId() + ": units are now "
                    + d.getUnits().get(0).getStatus() + ".", !safeBox.isSelected());
        } catch (RuntimeException ex) {
            show(ex.getMessage(), true);
        }
        refresh();
    }

    private void show(String text, boolean warning) {
        message.setForeground(warning ? Color.RED : new Color(0, 100, 0));
        message.setText(text);
    }
}
