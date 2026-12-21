package com.bloodbank.ui.donor;

import com.bloodbank.controller.DonorController;
import com.bloodbank.enums.BloodGroup;
import com.bloodbank.model.Donor;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * DonorRegistrationPanel - UC-05 Register as Donor.
 * Owner: Sama
 *
 * Used in two ways:
 *  - new DonorRegistrationPanel()  : the dashboard's "My Profile" item. A logged-in donor sees the profile screen.
 *  - new DonorRegistrationPanel(r) : the registration form (for a "Register" button on the login screen);
 *                                    r runs after the account is created. See showDialog(...) for a ready-made popup.
 */
public class DonorRegistrationPanel extends JPanel {
    private static final String UNKNOWN = "Unknown";

    private final JTextField name = new JTextField(20), email = new JTextField(20), phone = new JTextField(20),
            dob = new JTextField("yyyy-MM-dd"), weight = new JTextField(), city = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JComboBox<String> gender = new JComboBox<>(new String[]{"Male", "Female"});
    private final JComboBox<Object> bloodGroup = new JComboBox<>();

    /** Dashboard item "My Profile". */
    public DonorRegistrationPanel() {
        setLayout(new BorderLayout());
        Donor d = FormUtil.currentDonor();
        if (d != null) add(new DonorProfilePanel(d), BorderLayout.CENTER);
        else buildForm(null);
    }

    /** Registration form. */
    public DonorRegistrationPanel(Runnable onRegistered) {
        setLayout(new BorderLayout());
        buildForm(onRegistered);
    }

    /** Opens the registration form in a popup (call this from the login screen's Register button). */
    public static void showDialog(Component parent) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), "Register as Donor", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setContentPane(new DonorRegistrationPanel(dialog::dispose));
        dialog.setSize(460, 520);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    private void buildForm(Runnable onRegistered) {
        bloodGroup.addItem(UNKNOWN);
        for (BloodGroup g : BloodGroup.values()) bloodGroup.addItem(g);
        add(FormUtil.title("Register as a Donor"), BorderLayout.NORTH);
        JPanel f = FormUtil.form();
        FormUtil.row(f, 0, "Full name", name);
        FormUtil.row(f, 1, "Email", email);
        FormUtil.row(f, 2, "Phone (11 digits)", phone);
        FormUtil.row(f, 3, "Password (8+, letters and numbers)", password);
        FormUtil.row(f, 4, "Date of birth", dob);
        FormUtil.row(f, 5, "Gender", gender);
        FormUtil.row(f, 6, "Weight (kg)", weight);
        FormUtil.row(f, 7, "City", city);
        FormUtil.row(f, 8, "Blood group", bloodGroup);
        add(f, BorderLayout.CENTER);

        JButton submit = new JButton("Create account");
        submit.addActionListener(e -> {
            try {
                double w = weight.getText().trim().isEmpty() ? 0 : Double.parseDouble(weight.getText().trim());
                LocalDate birth = LocalDate.parse(dob.getText().trim());
                Object chosen = bloodGroup.getSelectedItem();
                BloodGroup group = chosen instanceof BloodGroup ? (BloodGroup) chosen : null; // null = Unknown
                Donor d = DonorController.getInstance().register(name.getText(), email.getText(), phone.getText(),
                        new String(password.getPassword()), birth, (String) gender.getSelectedItem(), w, city.getText(), group);
                FormUtil.info(this, "Account created for " + d.getName() + ". You can now log in.");
                if (onRegistered != null) onRegistered.run();
            } catch (NumberFormatException ex) {
                FormUtil.error(this, new Exception("Weight must be a number."));
            } catch (DateTimeParseException ex) {
                FormUtil.error(this, new Exception("Date of birth must look like 2001-05-24."));
            } catch (RuntimeException ex) {
                FormUtil.error(this, ex); // validation / duplicate messages; the entered data stays in the form
            }
        });
        JPanel south = new JPanel(); south.add(submit);
        add(south, BorderLayout.SOUTH);
    }
}
