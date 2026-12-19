package com.bloodbank.ui.hospital;

import com.bloodbank.ui.UiHelper;

import javax.swing.*;
import java.awt.*;

/** UC-12: hospital registration form. The hospital stays PENDING until the administrator verifies it. */
public class HospitalRegisterPanel extends JPanel {

    /** Implemented by Nour's side (creates the Hospital with PENDING_VERIFICATION status). */
    public interface RegistrationHandler {
        /** @return message to show the user. Throw IllegalArgumentException for invalid data. */
        String register(String name, String address, String licenseNo);
    }

    private final JTextField nameField = new JTextField(25);
    private final JTextField addressField = new JTextField(25);
    private final JTextField licenseField = new JTextField(25);

    public HospitalRegisterPanel(RegistrationHandler handler) {
        setLayout(new BorderLayout(10, 10));
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Hospital name:"));    form.add(nameField);
        form.add(new JLabel("Address (with city):")); form.add(addressField);
        form.add(new JLabel("License number:"));   form.add(licenseField);

        JButton register = new JButton("Register hospital");
        register.addActionListener(e -> {
            try {
                if (nameField.getText().trim().isEmpty() || addressField.getText().trim().isEmpty()
                        || licenseField.getText().trim().isEmpty())
                    throw new IllegalArgumentException("All fields are required.");
                String msg = handler.register(nameField.getText().trim(), addressField.getText().trim(),
                        licenseField.getText().trim());
                UiHelper.info(this, msg);
                nameField.setText(""); addressField.setText(""); licenseField.setText("");
            } catch (RuntimeException ex) {
                UiHelper.error(this, ex.getMessage());
            }
        });

        JLabel note = new JLabel("Your account stays inactive until an administrator verifies your license.");
        JPanel top = new JPanel(new BorderLayout(5, 5));
        top.add(new JLabel("Register your hospital"), BorderLayout.NORTH);
        top.add(form, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(register);
        bottom.add(note);
        add(bottom, BorderLayout.CENTER);
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
    }
}
