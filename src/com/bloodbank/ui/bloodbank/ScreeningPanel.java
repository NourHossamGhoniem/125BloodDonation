package com.bloodbank.ui.bloodbank;

import com.bloodbank.controller.DonationController;
import com.bloodbank.model.Donor;
import com.bloodbank.model.EligibilityResult;
import com.bloodbank.model.HealthScreening;
import com.bloodbank.repository.DonorRepository;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;

/** UC-20: blood bank staff screen a donor before the donation. */
public class ScreeningPanel extends JPanel {

    private final DonationController controller = DonationController.getInstance();

    private final JComboBox<Donor> donorBox = new JComboBox<>();
    private final JLabel donorInfo = new JLabel(" ");
    private final JTextField weight = new JTextField("70", 8);
    private final JTextField hemoglobin = new JTextField("14.0", 8);
    private final JTextField bloodPressure = new JTextField("120/80", 8);
    private final JTextField temperature = new JTextField("36.6", 8);
    private final JLabel result = new JLabel("Screening not evaluated yet");
    private final JTextArea log = new JTextArea(8, 50);

    public ScreeningPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Donor Health Screening");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Donor"));
        form.add(donorBox);
        form.add(new JLabel("Eligibility"));
        form.add(donorInfo);
        form.add(new JLabel("Weight (kg)"));
        form.add(weight);
        form.add(new JLabel("Hemoglobin (g/dL)"));
        form.add(hemoglobin);
        form.add(new JLabel("Blood pressure (e.g. 120/80)"));
        form.add(bloodPressure);
        form.add(new JLabel("Temperature (C)"));
        form.add(temperature);

        JButton evaluate = new JButton("Evaluate screening");
        JButton reload = new JButton("Reload donors");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(evaluate);
        buttons.add(reload);
        buttons.add(result);

        JPanel north = new JPanel(new BorderLayout(6, 6));
        north.add(title, BorderLayout.NORTH);
        north.add(form, BorderLayout.CENTER);
        north.add(buttons, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        log.setEditable(false);
        log.setLineWrap(true);
        log.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(log);
        scroll.setBorder(BorderFactory.createTitledBorder("Messages"));
        add(scroll, BorderLayout.CENTER);

        evaluate.addActionListener(e -> evaluate());
        reload.addActionListener(e -> reloadDonors());
        donorBox.addActionListener(e -> showDonorInfo());
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                reloadDonors();
            }
        });
        reloadDonors();
    }

    private void reloadDonors() {
        Object selected = donorBox.getSelectedItem();
        donorBox.removeAllItems();
        for (Donor d : DonorRepository.getInstance().findAll()) {
            donorBox.addItem(d);
        }
        if (selected != null) {
            donorBox.setSelectedItem(selected);
        }
        showDonorInfo();
    }

    private void showDonorInfo() {
        Donor d = (Donor) donorBox.getSelectedItem();
        if (d == null) {
            donorInfo.setText("No donors registered");
            return;
        }
        EligibilityResult e = d.evaluateEligibility(LocalDate.now());
        String group = d.getBloodGroup() == null ? "unknown" : d.getBloodGroup().getLabel();
        donorInfo.setForeground(e.isEligible() ? new Color(0, 120, 0) : Color.RED);
        donorInfo.setText("Group " + group + " - " + (e.isEligible() ? "eligible" : e.getReason()));
    }

    private void evaluate() {
        try {
            Donor donor = (Donor) donorBox.getSelectedItem();
            HealthScreening s = controller.screenDonor(donor,
                    Double.parseDouble(weight.getText().trim()),
                    Double.parseDouble(hemoglobin.getText().trim()),
                    bloodPressure.getText().trim(),
                    Double.parseDouble(temperature.getText().trim()));
            if (s.isPassed()) {
                result.setForeground(new Color(0, 120, 0));
                result.setText("PASSED");
                log("Screening passed for " + donor.getName() + ". Open \"Record Donation\" to continue.");
            } else {
                result.setForeground(Color.RED);
                result.setText("FAILED - donor deferred");
                log("Screening FAILED for " + donor.getName() + ": " + s.getDeferralReason());
            }
        } catch (NumberFormatException ex) {
            log("Please enter numbers for weight, hemoglobin and temperature.");
        } catch (RuntimeException ex) {
            log("Error: " + ex.getMessage());
        }
    }

    private void log(String message) {
        log.append(message + "\n");
    }
}
