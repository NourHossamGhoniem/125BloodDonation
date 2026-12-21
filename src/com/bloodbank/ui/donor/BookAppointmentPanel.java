package com.bloodbank.ui.donor;

import com.bloodbank.controller.AppointmentController;
import com.bloodbank.controller.DonorController;
import com.bloodbank.model.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * BookAppointmentPanel - UC-07 Book, UC-08 Cancel / Reschedule.
 * Owner: Sama. Top: pick a place, date and slot. Bottom: my appointments.
 */
public class BookAppointmentPanel extends JPanel {
    /** Combo item: a blood bank itself, or a donation drive. */
    private static class Place {
        final BloodBank bank; final DonationDrive drive;
        Place(BloodBank b, DonationDrive d) { bank = b; drive = d; }
        @Override public String toString() { return drive != null ? drive.toString() : "Blood bank: " + bank.getName(); }
    }

    private Donor donor;
    private final AppointmentController ac = AppointmentController.getInstance();
    private final JTextField city = new JTextField(10), date = new JTextField(LocalDate.now().plusDays(1).toString(), 9);
    private final JComboBox<Place> places = new JComboBox<>();
    private final DefaultListModel<TimeSlot> slotModel = new DefaultListModel<>();
    private final JList<TimeSlot> slots = new JList<>(slotModel);
    private final DefaultTableModel apptModel = new DefaultTableModel(new String[]{"ID", "Date & time", "Place", "Status", "Urgent"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable apptTable = new JTable(apptModel);

    public BookAppointmentPanel() { this(FormUtil.currentDonor()); }

    public BookAppointmentPanel(Donor donor) {
        this.donor = donor;
        if (donor == null) { FormUtil.showNeedLogin(this); return; }
        setLayout(new BorderLayout(0, 6));
        add(FormUtil.title("Book / Manage Appointments"), BorderLayout.NORTH);
        city.setText(donor.getCity());

        JPanel pick = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton find = new JButton("Find places"), showSlots = new JButton("Show free slots");
        pick.add(new JLabel("City:")); pick.add(city); pick.add(find);
        pick.add(places); pick.add(new JLabel("Date (yyyy-MM-dd):")); pick.add(date); pick.add(showSlots);

        slots.setVisibleRowCount(5);
        JButton book = new JButton("Book selected slot"), resched = new JButton("Reschedule selected appointment to selected slot");
        JPanel slotBtns = new JPanel(new FlowLayout(FlowLayout.LEFT)); slotBtns.add(book); slotBtns.add(resched);
        JPanel top = new JPanel(new BorderLayout());
        top.add(pick, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(slots); sp.setBorder(BorderFactory.createTitledBorder("Free slots"));
        top.add(sp, BorderLayout.CENTER); top.add(slotBtns, BorderLayout.SOUTH);

        JScrollPane ap = new JScrollPane(apptTable); ap.setBorder(BorderFactory.createTitledBorder("My appointments"));
        JButton cancel = new JButton("Cancel selected appointment"), reload = new JButton("Refresh");
        JPanel bottom = new JPanel(new BorderLayout()); bottom.add(ap, BorderLayout.CENTER);
        JPanel cb = new JPanel(new FlowLayout(FlowLayout.LEFT)); cb.add(cancel); cb.add(reload); bottom.add(cb, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, top, bottom);
        split.setResizeWeight(0.5);
        add(split, BorderLayout.CENTER);

        find.addActionListener(e -> findPlaces());
        showSlots.addActionListener(e -> loadSlots());
        book.addActionListener(e -> doBook());
        resched.addActionListener(e -> doReschedule());
        cancel.addActionListener(e -> doCancel());
        reload.addActionListener(e -> loadAppointments());
        findPlaces(); loadAppointments();
    }

    private void findPlaces() {
        places.removeAllItems();
        DonorController dc = DonorController.getInstance();
        for (BloodBank b : dc.findBloodBanksByCity(city.getText())) places.addItem(new Place(b, null));
        for (DonationDrive d : dc.findDrivesByCity(city.getText())) places.addItem(new Place(d.getBloodBank(), d));
        slotModel.clear();
    }

    private void loadSlots() {
        slotModel.clear();
        Place p = (Place) places.getSelectedItem();
        if (p == null) { FormUtil.error(this, new Exception("No blood bank or drive found in this city.")); return; }
        try {
            LocalDate day = LocalDate.parse(date.getText().trim());
            List<TimeSlot> free;
            if (p.drive != null) {
                free = new ArrayList<>();
                for (TimeSlot s : ac.getFreeDriveSlots(p.drive)) if (s.getDateTime().toLocalDate().equals(day)) free.add(s);
            } else free = ac.getFreeSlots(p.bank, day);
            free.forEach(slotModel::addElement);
            if (free.isEmpty()) FormUtil.info(this, "No free slots on " + day + ". Try another date.");
        } catch (DateTimeParseException ex) { FormUtil.error(this, new Exception("Date must look like 2026-12-28.")); }
    }

    private void doBook() {
        Place p = (Place) places.getSelectedItem(); TimeSlot s = slots.getSelectedValue();
        if (p == null || s == null) { FormUtil.error(this, new Exception("Pick a place and a free slot first.")); return; }
        try {
            Appointment a = ac.book(donor, p.bank, p.drive, s.getDateTime());
            FormUtil.info(this, "Appointment #" + a.getAppointmentId() + " booked. A confirmation was sent.");
        } catch (RuntimeException ex) { FormUtil.error(this, ex); }
        loadSlots(); loadAppointments();
    }

    private void doReschedule() {
        Integer id = selectedAppointmentId(); Place p = (Place) places.getSelectedItem(); TimeSlot s = slots.getSelectedValue();
        if (id == null || p == null || s == null) { FormUtil.error(this, new Exception("Select an appointment, a place and a new free slot.")); return; }
        try {
            ac.reschedule(donor, id, p.bank, p.drive, s.getDateTime());
            FormUtil.info(this, "Appointment #" + id + " rescheduled.");
        } catch (RuntimeException ex) { FormUtil.error(this, ex); }
        loadSlots(); loadAppointments();
    }

    private void doCancel() {
        Integer id = selectedAppointmentId();
        if (id == null) { FormUtil.error(this, new Exception("Select an appointment first.")); return; }
        if (JOptionPane.showConfirmDialog(this, "Cancel appointment #" + id + "?", "Confirm", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try { ac.cancel(donor, id); } catch (RuntimeException ex) { FormUtil.error(this, ex); }
        loadSlots(); loadAppointments();
    }

    private Integer selectedAppointmentId() {
        int row = apptTable.getSelectedRow();
        return row < 0 ? null : (Integer) apptModel.getValueAt(row, 0);
    }

    private void loadAppointments() {
        apptModel.setRowCount(0);
        for (Appointment a : ac.getAppointmentsOf(donor)) {
            LocalDateTime t = a.getDateTime();
            apptModel.addRow(new Object[]{a.getAppointmentId(), t.toLocalDate() + " " + t.toLocalTime(), a.getPlaceName(),
                    a.getStatus(), a.isUrgent() ? "Yes" : ""});
        }
    }
}
