package com.bloodbank.ui.admin;

import com.bloodbank.controller.AdminController;
import com.bloodbank.model.BloodBank;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

/**
 * ManageBloodBanksPanel - admin adds, edits and removes blood banks.
 * Owner: Nour
 */
public class ManageBloodBanksPanel extends JPanel {

    private final AdminController controller = new AdminController();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Name", "Address", "Phone", "Working Hours"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JTextField nameField = new JTextField(20);
    private final JTextField addressField = new JTextField(20);
    private final JTextField phoneField = new JTextField(20);
    private final JTextField hoursField = new JTextField(20);

    public ManageBloodBanksPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Manage Blood Banks");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> fillFormFromSelection());

        // form under the table
        JPanel form = new JPanel(new GridLayout(4, 2, 5, 5));
        form.add(new JLabel("Name:"));
        form.add(nameField);
        form.add(new JLabel("Address:"));
        form.add(addressField);
        form.add(new JLabel("Phone:"));
        form.add(phoneField);
        form.add(new JLabel("Working hours:"));
        form.add(hoursField);

        JButton addButton = new JButton("Add New");
        JButton updateButton = new JButton("Update Selected");
        JButton deleteButton = new JButton("Delete Selected");
        JButton clearButton = new JButton("Clear Form");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(deleteButton);
        buttons.add(clearButton);

        JPanel bottom = new JPanel(new BorderLayout(5, 5));
        bottom.add(form, BorderLayout.CENTER);
        bottom.add(buttons, BorderLayout.SOUTH);

        add(title, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        addButton.addActionListener(e -> addBank());
        updateButton.addActionListener(e -> updateBank());
        deleteButton.addActionListener(e -> deleteBank());
        clearButton.addActionListener(e -> clearForm());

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
        for (BloodBank b : controller.getBloodBanks()) {
            model.addRow(new Object[]{b.getBankId(), b.getName(), b.getAddress(), b.getPhone(), b.getWorkingHours()});
        }
    }

    private BloodBank getSelected() {
        int row = table.getSelectedRow();
        List<BloodBank> banks = controller.getBloodBanks();
        if (row < 0 || row >= banks.size()) {
            return null;
        }
        return banks.get(row);
    }

    private void fillFormFromSelection() {
        BloodBank b = getSelected();
        if (b != null) {
            nameField.setText(b.getName());
            addressField.setText(b.getAddress());
            phoneField.setText(b.getPhone());
            hoursField.setText(b.getWorkingHours());
        }
    }

    private void clearForm() {
        table.clearSelection();
        nameField.setText("");
        addressField.setText("");
        phoneField.setText("");
        hoursField.setText("");
    }

    private void addBank() {
        try {
            controller.addBloodBank(nameField.getText(), addressField.getText(), phoneField.getText(), hoursField.getText());
            refresh();
            clearForm();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateBank() {
        BloodBank b = getSelected();
        if (b == null) {
            JOptionPane.showMessageDialog(this, "Please select a blood bank first.");
            return;
        }
        try {
            controller.updateBloodBank(b, nameField.getText(), addressField.getText(), phoneField.getText(), hoursField.getText());
            refresh();
            clearForm();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteBank() {
        BloodBank b = getSelected();
        if (b == null) {
            JOptionPane.showMessageDialog(this, "Please select a blood bank first.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Delete \"" + b.getName() + "\"?",
                "Confirm delete", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            controller.removeBloodBank(b);
            refresh();
            clearForm();
        }
    }
}
