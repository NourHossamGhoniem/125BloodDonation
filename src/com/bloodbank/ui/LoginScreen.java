package com.bloodbank.ui;

import com.bloodbank.model.User;
import com.bloodbank.service.AuthService;
import com.bloodbank.ui.donor.DonorRegistrationPanel;

import javax.swing.*;
import java.awt.*;


public class LoginScreen extends JFrame {

    private final JTextField emailField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JLabel messageLabel = new JLabel(" ");

    public LoginScreen() {
        super("Blood Bank System - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Blood Bank Management System", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        form.add(title, c);

        c.gridwidth = 1;
        c.gridy = 1;
        c.gridx = 0;
        form.add(new JLabel("Email:"), c);
        c.gridx = 1;
        form.add(emailField, c);

        c.gridy = 2;
        c.gridx = 0;
        form.add(new JLabel("Password:"), c);
        c.gridx = 1;
        form.add(passwordField, c);

        JButton loginButton = new JButton("Login");
        c.gridy = 3;
        c.gridx = 0;
        c.gridwidth = 2;
        form.add(loginButton, c);

        JButton forgotButton = new JButton("Forgot password?");
        forgotButton.setBorderPainted(false);
        forgotButton.setContentAreaFilled(false);
        forgotButton.setForeground(Color.BLUE);
        c.gridy = 4;
        form.add(forgotButton, c);

        JButton registerButton = new JButton("New donor? Register here");
        c.gridy = 5;
        form.add(registerButton, c);

        messageLabel.setForeground(Color.RED);
        c.gridy = 6;
        form.add(messageLabel, c);

        JLabel hint = new JLabel("<html><small>Demo logins are listed in README.md<br>"
                + "(e.g. admin@bloodbank.com / Admin@123)</small></html>");
        hint.setForeground(Color.GRAY);
        c.gridy = 7;
        form.add(hint, c);

        loginButton.addActionListener(e -> doLogin());
        forgotButton.addActionListener(e -> forgotPassword());
        registerButton.addActionListener(e -> DonorRegistrationPanel.showDialog(this));
        getRootPane().setDefaultButton(loginButton); // Enter key logs in

        add(form);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void doLogin() {
        String email = emailField.getText();
        String password = new String(passwordField.getPassword());
        try {
            User user = AuthService.getInstance().login(email, password);
            new DashboardShell(user).setVisible(true);
            dispose();
        } catch (AuthService.LoginException ex) {
            messageLabel.setText("<html><div style='width:260px'>" + ex.getMessage() + "</div></html>");
            passwordField.setText("");
            pack();
        }
    }

    private void forgotPassword() {
        String email = JOptionPane.showInputDialog(this, "Enter your account email:", emailField.getText());
        if (email == null || email.trim().isEmpty()) {
            return;
        }
        AuthService auth = AuthService.getInstance();
        auth.requestPasswordReset(email);
        JOptionPane.showMessageDialog(this,
                "If this email has an account, a 6-digit reset code was sent to it.\n"
                        + "(Demo: the email is printed in the console.)");

        JTextField codeField = new JTextField(10);
        JPasswordField newField = new JPasswordField(15);
        JPasswordField confirmField = new JPasswordField(15);
        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel("Reset code:"));
        form.add(codeField);
        form.add(new JLabel("New password:"));
        form.add(newField);
        form.add(new JLabel("Confirm password:"));
        form.add(confirmField);

        int answer = JOptionPane.showConfirmDialog(this, form, "Reset Password", JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        String newPassword = new String(newField.getPassword());
        if (!newPassword.equals(new String(confirmField.getPassword()))) {
            JOptionPane.showMessageDialog(this, "The two passwords do not match.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            auth.resetPassword(email, codeField.getText(), newPassword);
            JOptionPane.showMessageDialog(this, "Password changed. You can log in now.");
            emailField.setText(email.trim());
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
