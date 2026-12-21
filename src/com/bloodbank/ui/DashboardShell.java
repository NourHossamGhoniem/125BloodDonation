package com.bloodbank.ui;

import com.bloodbank.model.BloodBank;
import com.bloodbank.model.BloodBankStaff;
import com.bloodbank.model.HospitalStaff;
import com.bloodbank.model.Notification;
import com.bloodbank.model.User;
import com.bloodbank.repository.DataStore;
import com.bloodbank.service.AuthService;
import com.bloodbank.service.NotificationService;
import com.bloodbank.ui.admin.*;
import com.bloodbank.ui.bloodbank.*;
import com.bloodbank.ui.donor.*;
import com.bloodbank.ui.hospital.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.AWTEventListener;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Supplier;


public class DashboardShell extends JFrame {

    private final User user;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel menu = new JPanel(new GridLayout(0, 1, 5, 5));
    private final JButton notificationsButton = new JButton();
    private final Timer sessionTimer;
    private final AWTEventListener activityListener;

    public DashboardShell(User user) {
        super("Blood Bank System - " + user.getRole());
        this.user = user;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1050, 650);
        setLocationRelativeTo(null);

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JLabel welcome = new JLabel("Welcome, " + user.getName() + "  (" + user.getRole() + ")");
        welcome.setFont(welcome.getFont().deriveFont(Font.BOLD, 14f));
        JButton accountButton = new JButton("My Account");
        JButton logoutButton = new JButton("Logout");
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        right.add(notificationsButton);
        right.add(accountButton);
        right.add(logoutButton);
        accountButton.addActionListener(e -> showMyAccount());
        top.add(welcome, BorderLayout.WEST);
        top.add(right, BorderLayout.EAST);

        JPanel menuWrapper = new JPanel(new BorderLayout());
        menuWrapper.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        menuWrapper.add(menu, BorderLayout.NORTH);
        buildMenu();

        add(top, BorderLayout.NORTH);
        add(menuWrapper, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);

        notificationsButton.addActionListener(e -> showNotifications());
        logoutButton.addActionListener(e -> logout(false));
        updateNotificationCount();

        activityListener = event -> AuthService.getInstance().touch();
        Toolkit.getDefaultToolkit().addAWTEventListener(activityListener,
                AWTEvent.MOUSE_EVENT_MASK | AWTEvent.KEY_EVENT_MASK);
        sessionTimer = new Timer(30 * 1000, e -> {
            if (AuthService.getInstance().isSessionExpired()) {
                logout(true);
            } else {
                updateNotificationCount();
            }
        });
        sessionTimer.start();
    }

    private void buildMenu() {
        switch (user.getRole()) {
            case ADMIN:
                addScreen("Verify Hospitals", new VerifyHospitalsPanel());
                addScreen("Manage Users", new ManageUsersPanel());
                addScreen("Manage Blood Banks", new ManageBloodBanksPanel());
                addScreen("System Config", new SystemConfigPanel());
                addScreen("Audit Log", new AuditLogPanel());
                addScreen("Reports", new ReportsPanel());
                break;
            case DONOR:
                addScreen("My Profile", new DonorProfilePanel());
                addScreen("Eligibility", new EligibilityPanel());
                addScreen("Book Appointment", new BookAppointmentPanel());
                addScreen("Donation History", new DonationHistoryPanel());
                addScreen("Find Drives", new FindDrivesPanel());
                addScreen("Emergency Alerts", new AlertResponsePanel());
                break;
            case BLOOD_BANK_STAFF:
                Supplier<BloodBank> bank = ((BloodBankStaff) user)::getBloodBank;
                addScreen("Screening", new ScreeningPanel());
                addScreen("Record Donation", new RecordDonationPanel(bank));
                addScreen("Test Results", new TestResultsPanel(bank));
                addScreen("Inventory", new InventoryPanel(bank));
                addScreen("Request Queue", new RequestQueuePanel(ModuleWiring.REQUESTS, bank, () -> bank.get().getAvailableUnits()));
                addScreen("Emergency Alerts", new EmergencyAlertPanel(ModuleWiring.ALERTS, ModuleWiring.REQUESTS, bank, ModuleWiring::donors));
                break;
            case HOSPITAL_STAFF:
                HospitalStaff staff = (HospitalStaff) user;
                Supplier<List<BloodBank>> banks = DataStore.getInstance()::getBloodBanks;
                addScreen("Hospital Info", new HospitalRegisterPanel(ModuleWiring::registerHospital));
                addScreen("Search Stock", new SearchStockPanel(ModuleWiring.REQUESTS, banks));
                addScreen("New Request", new NewRequestPanel(ModuleWiring.REQUESTS, staff, banks));
                addScreen("Track Requests", new TrackRequestsPanel(ModuleWiring.REQUESTS, staff));
                break;
        }
    }

    private void addScreen(String title, JPanel panel) {
        content.add(panel, title);
        JButton button = new JButton(title);
        button.addActionListener(e -> cards.show(content, title));
        menu.add(button);
    }

    private void updateNotificationCount() {
        int unread = NotificationService.getInstance().countUnread(user);
        notificationsButton.setText("Notifications (" + unread + ")");
    }

    private void showNotifications() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        DefaultTableModel model = new DefaultTableModel(new String[]{"Time", "Channel", "Message", "Read"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        List<Notification> list = NotificationService.getInstance().getNotificationsFor(user);
        for (Notification n : list) {
            model.addRow(new Object[]{n.getSentAt().format(fmt), n.getChannel(), n.getMessage(), n.isRead() ? "Yes" : "No"});
        }
        JTable table = new JTable(model);
        table.getColumnModel().getColumn(2).setPreferredWidth(400);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(650, 250));

        if (list.isEmpty()) {
            JOptionPane.showMessageDialog(this, "You have no notifications.");
        } else {
            JOptionPane.showMessageDialog(this, scroll, "My Notifications", JOptionPane.PLAIN_MESSAGE);
        }
        NotificationService.getInstance().markAllRead(user);
        updateNotificationCount();
    }

    private void showMyAccount() {
        JTextField nameField = new JTextField(user.getName(), 20);
        JTextField phoneField = new JTextField(user.getPhone(), 20);
        JPasswordField oldField = new JPasswordField(20);
        JPasswordField newField = new JPasswordField(20);

        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel("Email:"));
        form.add(new JLabel(user.getEmail()));
        form.add(new JLabel("Role:"));
        form.add(new JLabel(user.getRole().toString()));
        form.add(new JLabel("Name:"));
        form.add(nameField);
        form.add(new JLabel("Phone (11 digits):"));
        form.add(phoneField);
        form.add(new JLabel("Current password:"));
        form.add(oldField);
        form.add(new JLabel("New password (optional):"));
        form.add(newField);

        int answer = JOptionPane.showConfirmDialog(this, form, "My Account", JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            AuthService auth = AuthService.getInstance();
            auth.updateProfile(nameField.getText(), phoneField.getText());
            String newPassword = new String(newField.getPassword());
            if (!newPassword.isEmpty()) {
                auth.changePassword(new String(oldField.getPassword()), newPassword);
            }
            JOptionPane.showMessageDialog(this, "Your account was updated.");
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void logout(boolean expired) {
        sessionTimer.stop();
        Toolkit.getDefaultToolkit().removeAWTEventListener(activityListener);
        AuthService.getInstance().logout(expired);
        if (expired) {
            int minutes = DataStore.getInstance().getConfig().getInt("auth.sessionTimeoutMinutes");
            JOptionPane.showMessageDialog(this,
                    "Your session expired after " + minutes + " minutes of inactivity. Please log in again.",
                    "Session expired", JOptionPane.WARNING_MESSAGE);
        }
        dispose();
        new LoginScreen().setVisible(true);
    }
}
