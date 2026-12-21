package com.bloodbank.ui.donor;

import com.bloodbank.controller.DonorController;
import com.bloodbank.model.Donor;

import javax.swing.*;
import java.awt.*;

/**
 * DonorProfilePanel - donor profile (view/edit) and the availability toggle for emergency alerts (FR-14).
 * Owner: Sama
 */
public class DonorProfilePanel extends JPanel {
    public DonorProfilePanel() { this(FormUtil.currentDonor()); }

    public DonorProfilePanel(Donor donor) {
        if (donor == null) { FormUtil.showNeedLogin(this); return; }
        setLayout(new BorderLayout());
        add(FormUtil.title("My Profile"), BorderLayout.NORTH);
        JTextField name = new JTextField(donor.getName(), 20), phone = new JTextField(donor.getPhone()),
                weight = new JTextField(String.valueOf(donor.getWeight())), city = new JTextField(donor.getCity());
        JComboBox<String> gender = new JComboBox<>(new String[]{"Male", "Female"});
        gender.setSelectedItem(donor.getGender());
        JCheckBox available = new JCheckBox("I am available for emergency alerts", donor.isAvailable());

        JPanel f = FormUtil.form();
        FormUtil.row(f, 0, "Email", new JLabel(donor.getEmail()));
        FormUtil.row(f, 1, "Blood group", new JLabel(donor.getBloodGroupText()));
        FormUtil.row(f, 2, "Date of birth", new JLabel(String.valueOf(donor.getDateOfBirth())));
        FormUtil.row(f, 3, "Last donation", new JLabel(donor.getLastDonationDate() == null ? "None yet" : donor.getLastDonationDate().toString()));
        FormUtil.row(f, 4, "Full name", name);
        FormUtil.row(f, 5, "Phone (11 digits)", phone);
        FormUtil.row(f, 6, "Gender", gender);
        FormUtil.row(f, 7, "Weight (kg)", weight);
        FormUtil.row(f, 8, "City", city);
        FormUtil.row(f, 9, "Emergency alerts", available);
        add(f, BorderLayout.CENTER);

        available.addActionListener(e -> DonorController.getInstance().setAvailability(donor, available.isSelected()));
        JButton save = new JButton("Save changes");
        save.addActionListener(e -> {
            try {
                DonorController.getInstance().updateProfile(donor, name.getText(), phone.getText(),
                        (String) gender.getSelectedItem(), Double.parseDouble(weight.getText().trim()), city.getText());
                FormUtil.info(this, "Profile updated.");
            } catch (NumberFormatException ex) { FormUtil.error(this, new Exception("Weight must be a number."));
            } catch (RuntimeException ex) { FormUtil.error(this, ex); }
        });
        JPanel south = new JPanel(); south.add(save);
        add(south, BorderLayout.SOUTH);
    }
}
