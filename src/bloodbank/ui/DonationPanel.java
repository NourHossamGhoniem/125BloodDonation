package bloodbank.ui;

import bloodbank.controller.DonationController;
import bloodbank.integration.Donor;
import bloodbank.model.BloodBank;
import bloodbank.model.BloodUnit;
import bloodbank.model.Donation;
import bloodbank.model.HealthScreening;
import bloodbank.shared.BloodGroup;
import bloodbank.shared.ComponentType;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Blood bank staff screens for UC-20 (screening), UC-21 (record donation) and UC-22 (lab results).
 * A plain JPanel, so Nour can put it into the role-based dashboard.
 */
public class DonationPanel extends JPanel {
    private final DonationController controller;
    private final BloodBank bank;
    private final String staffId;
    private final List<Donor> donors;
    private Runnable onDataChanged = () -> { };

    private final JComboBox<Donor> donorBox = new JComboBox<>();
    private final JTextField weight = new JTextField("70", 8);
    private final JTextField hemoglobin = new JTextField("14.0", 8);
    private final JTextField bloodPressure = new JTextField("120/80", 8);
    private final JTextField temperature = new JTextField("36.6", 8);
    private final JTextField volume = new JTextField("450", 8);
    private final JComboBox<Object> groupIfUnknown = new JComboBox<>();
    private final Map<ComponentType, JCheckBox> componentBoxes = new EnumMap<>(ComponentType.class);
    private final JLabel screeningStatus = new JLabel("Screening not evaluated yet");
    private final JButton evaluateButton = new JButton("1. Evaluate screening");
    private final JButton recordButton = new JButton("2. Record donation");

    private final JComboBox<Donation> pendingBox = new JComboBox<>();
    private final JTextField resultText = new JTextField("All tests negative", 24);
    private final JCheckBox safeBox = new JCheckBox("Results are safe", true);
    private final JButton resultButton = new JButton("Submit test results");

    private final JTextArea log = new JTextArea(8, 50);
    private HealthScreening lastScreening;
    private Donor lastScreenedDonor;

    public DonationPanel(DonationController controller, BloodBank bank, String staffId, List<Donor> donors) {
        this.controller = controller;
        this.bank = bank;
        this.staffId = staffId;
        this.donors = donors;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Screening & donation", buildDonationTab());
        tabs.addTab("Lab results", buildResultsTab());
        add(tabs, BorderLayout.CENTER);

        log.setEditable(false);
        log.setLineWrap(true);
        log.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(log);
        scroll.setBorder(BorderFactory.createTitledBorder("Messages"));
        add(scroll, BorderLayout.SOUTH);

        reloadDonors();
        refreshPending();
    }

    public void setOnDataChanged(Runnable r) {
        this.onDataChanged = r;
    }

    public void reloadDonors() {
        donorBox.removeAllItems();
        for (Donor d : donors) donorBox.addItem(d);
    }

    private JPanel buildDonationTab() {
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Donor"));
        form.add(donorBox);
        form.add(new JLabel("Weight (kg)"));
        form.add(weight);
        form.add(new JLabel("Hemoglobin (g/dL)"));
        form.add(hemoglobin);
        form.add(new JLabel("Blood pressure (e.g. 120/80)"));
        form.add(bloodPressure);
        form.add(new JLabel("Temperature (C)"));
        form.add(temperature);
        form.add(new JLabel("Collected volume (ml)"));
        form.add(volume);

        groupIfUnknown.addItem("(donor's group is known)");
        for (BloodGroup g : BloodGroup.values()) groupIfUnknown.addItem(g);
        form.add(new JLabel("Blood group (only if donor's is Unknown)"));
        form.add(groupIfUnknown);

        JPanel comps = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        for (ComponentType c : ComponentType.values()) {
            JCheckBox box = new JCheckBox(c.name(), c == ComponentType.RED_CELLS);
            componentBoxes.put(c, box);
            comps.add(box);
        }
        form.add(new JLabel("Components to produce"));
        form.add(comps);

        recordButton.setEnabled(false);
        evaluateButton.addActionListener(e -> evaluate());
        recordButton.addActionListener(e -> record());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(evaluateButton);
        buttons.add(recordButton);
        buttons.add(screeningStatus);

        JPanel tab = new JPanel(new BorderLayout(6, 6));
        tab.add(form, BorderLayout.NORTH);
        tab.add(buttons, BorderLayout.CENTER);
        return tab;
    }

    private JPanel buildResultsTab() {
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Donation waiting for lab results"));
        form.add(pendingBox);
        form.add(new JLabel("Result notes"));
        form.add(resultText);
        form.add(new JLabel(""));
        form.add(safeBox);
        resultButton.addActionListener(e -> submitResults());
        JPanel tab = new JPanel(new BorderLayout(6, 6));
        tab.add(form, BorderLayout.NORTH);
        JPanel b = new JPanel(new FlowLayout(FlowLayout.LEFT));
        b.add(resultButton);
        tab.add(b, BorderLayout.CENTER);
        return tab;
    }

    private void evaluate() {
        try {
            Donor donor = (Donor) donorBox.getSelectedItem();
            if (donor == null) throw new IllegalArgumentException("Choose a donor");
            lastScreening = controller.screenDonor(staffId, donor,
                    Double.parseDouble(weight.getText().trim()),
                    Double.parseDouble(hemoglobin.getText().trim()),
                    bloodPressure.getText().trim(),
                    Double.parseDouble(temperature.getText().trim()));
            lastScreenedDonor = donor;
            if (lastScreening.isPassed()) {
                screeningStatus.setForeground(new Color(0, 120, 0));
                screeningStatus.setText("PASSED");
                log("Screening passed for " + donor.getName() + ". You can record the donation.");
            } else {
                screeningStatus.setForeground(Color.RED);
                screeningStatus.setText("FAILED - donor deferred");
                log("Screening FAILED for " + donor.getName() + ": " + lastScreening.getDeferralReason());
            }
            recordButton.setEnabled(lastScreening.isPassed());
        } catch (NumberFormatException ex) {
            log("Please enter numbers in weight, hemoglobin and temperature.");
        } catch (RuntimeException ex) {
            log("Error: " + ex.getMessage());
        }
    }

    private void record() {
        try {
            Donor donor = (Donor) donorBox.getSelectedItem();
            if (donor == null || donor != lastScreenedDonor) {
                throw new IllegalStateException("Evaluate the screening for this donor first");
            }
            List<ComponentType> chosen = new ArrayList<>();
            for (Map.Entry<ComponentType, JCheckBox> e : componentBoxes.entrySet()) {
                if (e.getValue().isSelected()) chosen.add(e.getKey());
            }
            Object g = groupIfUnknown.getSelectedItem();
            BloodGroup group = g instanceof BloodGroup ? (BloodGroup) g : null;
            Donation d = controller.recordDonation(staffId, donor, bank, lastScreening,
                    Integer.parseInt(volume.getText().trim()), chosen, group, null);
            StringBuilder sb = new StringBuilder("Donation #" + d.getDonationId() + " recorded. Units (QUARANTINED until lab results): ");
            for (BloodUnit u : d.getUnits()) sb.append(u.getUnitCode()).append(' ');
            log(sb.toString());
            lastScreening = null;
            lastScreenedDonor = null;
            recordButton.setEnabled(false);
            screeningStatus.setForeground(Color.DARK_GRAY);
            screeningStatus.setText("Screening not evaluated yet");
            refreshPending();
            onDataChanged.run();
        } catch (NumberFormatException ex) {
            log("Please enter the collected volume as a whole number.");
        } catch (RuntimeException ex) {
            log("Error: " + ex.getMessage());
        }
    }

    private void submitResults() {
        try {
            Donation d = (Donation) pendingBox.getSelectedItem();
            if (d == null) throw new IllegalStateException("No donation is waiting for results");
            controller.recordTestResult(staffId, d.getDonationId(), resultText.getText().trim(), safeBox.isSelected());
            log("Results saved for donation #" + d.getDonationId() + ": units are now "
                    + d.getUnits().get(0).getStatus() + (safeBox.isSelected() ? "." : " (unsafe)."));
            refreshPending();
            onDataChanged.run();
        } catch (RuntimeException ex) {
            log("Error: " + ex.getMessage());
        }
    }

    public void refreshPending() {
        pendingBox.removeAllItems();
        for (Donation d : controller.getDonationsAwaitingResults(bank.getBankId())) pendingBox.addItem(d);
    }

    private void log(String message) {
        log.append(message + "\n");
        log.setCaretPosition(log.getDocument().getLength());
    }

    /** Used by tests to read what the user would see. */
    public String getLogText() {
        return log.getText();
    }

    /** Used by tests: drives the same code path as the "Evaluate screening" button. */
    public void clickEvaluate() {
        evaluateButton.doClick();
    }

    public void clickRecord() {
        recordButton.doClick();
    }

    public void clickSubmitResults() {
        resultButton.doClick();
    }
}
