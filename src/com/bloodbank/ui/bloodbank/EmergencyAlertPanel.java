package com.bloodbank.ui.bloodbank;

import com.bloodbank.controller.AlertController;
import com.bloodbank.controller.RequestController;
import com.bloodbank.enums.UrgencyLevel;
import com.bloodbank.model.BloodBank;
import com.bloodbank.model.BloodRequest;
import com.bloodbank.model.Donor;
import com.bloodbank.model.EmergencyAlert;
import com.bloodbank.ui.RequestsModule;
import com.bloodbank.ui.UiHelper;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class EmergencyAlertPanel extends JPanel {
    private final AlertController alerts;
    private final RequestController requests;
    private final Supplier<BloodBank> bankSupplier;
    private final Supplier<List<Donor>> donorSupplier;

    private final JComboBox<BloodRequest> requestBox = new JComboBox<>();
    private final JSpinner radius = new JSpinner(new SpinnerNumberModel(10, 1, 200, 1));
    private final JLabel foundLabel = new JLabel("Donors found: -");
    private final JTextArea preview = new JTextArea(4, 40);
    private final JLabel liveLabel = new JLabel("Alert not sent yet.");
    private final JButton sendBtn = new JButton("Confirm and send alert");
    private final JButton closeBtn = new JButton("Close alert");
    private List<Donor> found = new ArrayList<>();
    private EmergencyAlert currentAlert;

    public EmergencyAlertPanel() {
        this(RequestsModule.alerts(), RequestsModule.requests(),
                RequestsModule::getCurrentBank, RequestsModule::getDonors);
    }

    public EmergencyAlertPanel(AlertController alerts, RequestController requests,
                               Supplier<BloodBank> bankSupplier, Supplier<List<Donor>> donorSupplier) {
        this.alerts = alerts;
        this.requests = requests;
        this.bankSupplier = bankSupplier;
        this.donorSupplier = donorSupplier;

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        requestBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                super.getListCellRendererComponent(l, v, i, s, f);
                if (v instanceof BloodRequest) {
                    BloodRequest r = (BloodRequest) v;
                    setText("#" + r.getRequestId() + " " + r.getHospital().getName() + " - patient " + r.getPatientRef());
                }
                return this;
            }
        });

        JButton reload = new JButton("Reload emergencies");
        JButton find = new JButton("Find donors");
        reload.addActionListener(e -> loadEmergencies());
        find.addActionListener(e -> findDonors());
        sendBtn.addActionListener(e -> send());
        closeBtn.addActionListener(e -> closeAlert());
        sendBtn.setEnabled(false);
        closeBtn.setEnabled(false);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Emergency request:")); top.add(requestBox); top.add(reload);
        top.add(new JLabel("Distance (km):")); top.add(radius); top.add(find);

        preview.setLineWrap(true); preview.setWrapStyleWord(true); preview.setEditable(false);
        JPanel center = new JPanel(new BorderLayout(4, 4));
        center.add(foundLabel, BorderLayout.NORTH);
        center.add(new JScrollPane(preview), BorderLayout.CENTER);
        center.setBorder(BorderFactory.createTitledBorder("Message preview"));

        liveLabel.setFont(liveLabel.getFont().deriveFont(Font.BOLD, 15f));
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(sendBtn); bottom.add(closeBtn); bottom.add(liveLabel);

        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        new Timer(2000, e -> updateLive()).start();
        loadEmergencies();
        UiHelper.onShow(this, this::loadEmergencies);
    }

    private void loadEmergencies() {
        requestBox.removeAllItems();
        BloodBank bank = bankSupplier.get();
        if (bank == null) return;
        for (BloodRequest r : requests.getQueue(bank))
            if (r.getUrgency() == UrgencyLevel.EMERGENCY) requestBox.addItem(r);
    }

    private void findDonors() {
        BloodRequest r = (BloodRequest) requestBox.getSelectedItem();
        if (r == null) { UiHelper.error(this, "No emergency request selected."); return; }
        found = alerts.findTargetDonors(r, donorSupplier.get());
        foundLabel.setText("Donors found: " + found.size());
        preview.setText(alerts.previewMessage(r));
        sendBtn.setEnabled(!found.isEmpty());
        if (found.isEmpty())
            UiHelper.info(this, "No donors found. Try a bigger distance or contact other blood banks.");
    }

    private void send() {
        BloodRequest r = (BloodRequest) requestBox.getSelectedItem();
        if (r == null) return;
        try {
            currentAlert = alerts.sendAlert(r, found, (Integer) radius.getValue());
            sendBtn.setEnabled(false);
            closeBtn.setEnabled(true);
            updateLive();
            UiHelper.info(this, "Alert sent to " + found.size() + " donors.");
        } catch (RuntimeException ex) { UiHelper.error(this, ex.getMessage()); }
    }

    private void updateLive() {
        if (currentAlert == null) return;
        alerts.closeIfCovered(currentAlert);
        liveLabel.setText("  Accepted: " + currentAlert.acceptedCount() + "   Declined: "
                + currentAlert.declinedCount() + (currentAlert.isOpen() ? "" : "   (CLOSED)"));
        closeBtn.setEnabled(currentAlert.isOpen());
    }

    private void closeAlert() {
        if (currentAlert == null) return;
        alerts.closeAlert(currentAlert);
        updateLive();
    }
}
