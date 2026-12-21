package com.bloodbank.ui.bloodbank;

import com.bloodbank.controller.AppointmentController;
import com.bloodbank.controller.DonationController;
import com.bloodbank.enums.AppointmentStatus;
import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;
import com.bloodbank.model.Appointment;
import com.bloodbank.model.BloodBank;
import com.bloodbank.model.BloodUnit;
import com.bloodbank.model.Donation;
import com.bloodbank.model.Donor;
import com.bloodbank.repository.DonorRepository;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** UC-21: record a donation after a passed screening. New units start QUARANTINED. */
public class RecordDonationPanel extends JPanel {

    private static final String WALK_IN = "Walk-in (no appointment)";

    private final DonationController controller = DonationController.getInstance();
    private final Supplier<BloodBank> bank;

    private final JComboBox<Donor> donorBox = new JComboBox<>();
    private final JLabel screeningStatus = new JLabel(" ");
    private final JComboBox<Object> appointmentBox = new JComboBox<>();
    private final JTextField volume = new JTextField("450", 8);
    private final JComboBox<Object> groupIfUnknown = new JComboBox<>();
    private final Map<ComponentType, JCheckBox> componentBoxes = new EnumMap<>(ComponentType.class);
    private final JTextArea log = new JTextArea(8, 50);

    public RecordDonationPanel(Supplier<BloodBank> bank) {
        this.bank = bank;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Record Donation");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));

        groupIfUnknown.addItem("(donor's group is known)");
        for (BloodGroup g : BloodGroup.values()) {
            groupIfUnknown.addItem(g);
        }
        JPanel comps = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        for (ComponentType c : ComponentType.values()) {
            JCheckBox box = new JCheckBox(c.name(), c == ComponentType.RED_CELLS);
            componentBoxes.put(c, box);
            comps.add(box);
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Donor"));
        form.add(donorBox);
        form.add(new JLabel("Screening today"));
        form.add(screeningStatus);
        form.add(new JLabel("Appointment"));
        form.add(appointmentBox);
        form.add(new JLabel("Collected volume (ml)"));
        form.add(volume);
        form.add(new JLabel("Blood group (only if unknown)"));
        form.add(groupIfUnknown);
        form.add(new JLabel("Components to produce"));
        form.add(comps);

        JButton record = new JButton("Record donation");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(record);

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

        record.addActionListener(e -> record());
        donorBox.addActionListener(e -> showDonor());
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
        showDonor();
    }

    private void showDonor() {
        Donor d = (Donor) donorBox.getSelectedItem();
        appointmentBox.removeAllItems();
        appointmentBox.addItem(WALK_IN);
        if (d == null) {
            screeningStatus.setText(" ");
            return;
        }
        boolean passed = controller.getPassedScreening(d) != null;
        screeningStatus.setForeground(passed ? new Color(0, 120, 0) : Color.RED);
        screeningStatus.setText(passed ? "PASSED" : "No passed screening - use the Screening screen first");
        for (Appointment a : AppointmentController.getInstance().getAppointmentsOf(d)) {
            if (a.getStatus() == AppointmentStatus.BOOKED && a.getBloodBank() == bank.get()) {
                appointmentBox.addItem(new AppointmentItem(a));
            }
        }
    }

    private void record() {
        try {
            Donor donor = (Donor) donorBox.getSelectedItem();
            List<ComponentType> chosen = new ArrayList<>();
            for (Map.Entry<ComponentType, JCheckBox> e : componentBoxes.entrySet()) {
                if (e.getValue().isSelected()) {
                    chosen.add(e.getKey());
                }
            }
            Object g = groupIfUnknown.getSelectedItem();
            BloodGroup group = g instanceof BloodGroup ? (BloodGroup) g : null;
            Object a = appointmentBox.getSelectedItem();
            Integer appointmentId = a instanceof AppointmentItem ? ((AppointmentItem) a).appointment.getAppointmentId() : null;

            Donation d = controller.recordDonation(donor, bank.get(), Integer.parseInt(volume.getText().trim()),
                    chosen, group, appointmentId);
            StringBuilder sb = new StringBuilder("Donation #" + d.getDonationId()
                    + " recorded. Units (QUARANTINED until lab results): ");
            for (BloodUnit u : d.getUnits()) {
                sb.append(u.getUnitCode()).append(' ');
            }
            if (appointmentId != null) {
                sb.append("- appointment #").append(appointmentId).append(" marked COMPLETED.");
            }
            log(sb.toString());
            showDonor();
        } catch (NumberFormatException ex) {
            log("Please enter the collected volume as a whole number.");
        } catch (RuntimeException ex) {
            log("Error: " + ex.getMessage());
        }
    }

    private void log(String message) {
        log.append(message + "\n");
    }

    /** Wraps an appointment so the combo box shows readable text. */
    private static class AppointmentItem {
        final Appointment appointment;

        AppointmentItem(Appointment appointment) {
            this.appointment = appointment;
        }

        @Override
        public String toString() {
            return "#" + appointment.getAppointmentId() + " at " + appointment.getDateTime().toLocalDate()
                    + " " + appointment.getDateTime().toLocalTime() + (appointment.isUrgent() ? " (urgent)" : "");
        }
    }
}
