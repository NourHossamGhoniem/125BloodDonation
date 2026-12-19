package com.bloodbank.ui.admin;

import com.bloodbank.controller.AdminController;
import com.bloodbank.enums.UserRole;
import com.bloodbank.model.BloodBank;
import com.bloodbank.model.User;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * ManageUsersPanel - admin creates, edits, deactivates / reactivates accounts
 * and unlocks locked ones (FR-42, UC-33).
 * Owner: Nour
 */
public class ManageUsersPanel extends JPanel {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final AdminController controller = new AdminController();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Name", "Email", "Phone", "Role", "Active", "Locked", "Failed Logins"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JTextField searchField = new JTextField(18);
    private List<User> shown = new ArrayList<>();

    public ManageUsersPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Manage Users");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        JButton searchButton = new JButton("Search");
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        searchPanel.add(new JLabel("Name / email:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        JPanel top = new JPanel(new BorderLayout());
        top.add(title, BorderLayout.WEST);
        top.add(searchPanel, BorderLayout.EAST);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JButton createButton = new JButton("Create Account");
        JButton editButton = new JButton("Edit");
        JButton activateButton = new JButton("Activate");
        JButton deactivateButton = new JButton("Deactivate");
        JButton unlockButton = new JButton("Unlock Account");
        JButton refreshButton = new JButton("Refresh");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(createButton);
        buttons.add(editButton);
        buttons.add(activateButton);
        buttons.add(deactivateButton);
        buttons.add(unlockButton);
        buttons.add(refreshButton);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        searchButton.addActionListener(e -> refresh());
        searchField.addActionListener(e -> refresh()); // Enter key
        createButton.addActionListener(e -> createAccount());
        editButton.addActionListener(e -> editSelected());
        activateButton.addActionListener(e -> changeActive(true));
        deactivateButton.addActionListener(e -> changeActive(false));
        unlockButton.addActionListener(e -> unlockSelected());
        refreshButton.addActionListener(e -> refresh());

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refresh();
            }
        });
        refresh();
    }

    private void refresh() {
        shown = controller.searchUsers(searchField.getText());
        model.setRowCount(0);
        for (User u : shown) {
            model.addRow(new Object[]{
                    u.getUserId(), u.getName(), u.getEmail(), u.getPhone(), u.getRole(),
                    u.isActive() ? "Yes" : "No",
                    u.isLocked() ? "until " + u.getLockedUntil().format(TIME) : "",
                    u.getFailedAttempts()
            });
        }
    }

    private User getSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a user first.");
            return null;
        }
        return shown.get(row);
    }

    private void createAccount() {
        JTextField nameField = new JTextField(20);
        JTextField emailField = new JTextField(20);
        JTextField phoneField = new JTextField(20);
        JPasswordField passwordField = new JPasswordField(20);
        JComboBox<UserRole> roleBox = new JComboBox<>(AdminController.CREATABLE_ROLES);
        JComboBox<BloodBank> bankBox = new JComboBox<>(controller.getBloodBanks().toArray(new BloodBank[0]));
        roleBox.addActionListener(e -> bankBox.setEnabled(roleBox.getSelectedItem() == UserRole.BLOOD_BANK_STAFF));

        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel("Name:"));
        form.add(nameField);
        form.add(new JLabel("Email:"));
        form.add(emailField);
        form.add(new JLabel("Phone (11 digits):"));
        form.add(phoneField);
        form.add(new JLabel("Temporary password:"));
        form.add(passwordField);
        form.add(new JLabel("Role:"));
        form.add(roleBox);
        form.add(new JLabel("Blood bank:"));
        form.add(bankBox);

        int answer = JOptionPane.showConfirmDialog(this, form, "Create Account", JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            UserRole role = (UserRole) roleBox.getSelectedItem();
            BloodBank bank = role == UserRole.BLOOD_BANK_STAFF ? (BloodBank) bankBox.getSelectedItem() : null;
            User u = controller.createAccount(nameField.getText(), emailField.getText(), phoneField.getText(),
                    new String(passwordField.getPassword()), role, bank);
            JOptionPane.showMessageDialog(this, "Account created for " + u.getName() + ".");
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    private void editSelected() {
        User u = getSelected();
        if (u == null) {
            return;
        }
        JTextField nameField = new JTextField(u.getName(), 20);
        JTextField phoneField = new JTextField(u.getPhone(), 20);
        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel("Name:"));
        form.add(nameField);
        form.add(new JLabel("Phone (11 digits):"));
        form.add(phoneField);

        int answer = JOptionPane.showConfirmDialog(this, form, "Edit " + u.getEmail(), JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            controller.editAccount(u, nameField.getText(), phoneField.getText());
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    private void changeActive(boolean active) {
        User u = getSelected();
        if (u == null) {
            return;
        }
        try {
            controller.setUserActive(u, active);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    private void unlockSelected() {
        User u = getSelected();
        if (u == null) {
            return;
        }
        try {
            controller.unlockUser(u);
            JOptionPane.showMessageDialog(this, u.getName() + " has been unlocked and notified.");
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }
}
