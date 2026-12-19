package com.bloodbank.ui;

import com.bloodbank.model.User;
import com.bloodbank.service.AuthService;

import javax.swing.*;
import java.awt.*;

/**
 * LoginScreen - first window of the app.
 * Owner: Nour
 */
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

        messageLabel.setForeground(Color.RED);
        c.gridy = 4;
        form.add(messageLabel, c);

        JLabel hint = new JLabel("<html><small>Demo logins are listed in README.md<br>"
                + "(e.g. admin@bloodbank.com / Admin@123)</small></html>");
        hint.setForeground(Color.GRAY);
        c.gridy = 5;
        form.add(hint, c);

        loginButton.addActionListener(e -> doLogin());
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
}
