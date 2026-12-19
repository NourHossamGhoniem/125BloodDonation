package com.bloodbank.ui.donor;

import com.bloodbank.controller.AlertResponseListener;
import com.bloodbank.controller.AlertResponseListener.AlertInfo;
import com.bloodbank.controller.DonorController;
import com.bloodbank.controller.DonorController.AlertReply;
import com.bloodbank.model.Donor;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * AlertResponsePanel - UC-11 Respond to Emergency Alert.
 * Owner: Sama. Lists the open alerts that Sara's alert module sent to this donor
 * (through AlertResponseListener.openAlertsFor) and lets the donor accept or decline.
 */
public class AlertResponsePanel extends JPanel {
    private final DefaultListModel<AlertInfo> model = new DefaultListModel<>();
    private final JList<AlertInfo> list = new JList<>(model);
    private final JLabel status = new JLabel(" ", SwingConstants.CENTER);

    public AlertResponsePanel() { this(FormUtil.currentDonor()); }

    public AlertResponsePanel(Donor donor) {
        if (donor == null) { FormUtil.showNeedLogin(this); return; }
        setLayout(new BorderLayout());
        add(FormUtil.title("Emergency Blood Alerts"), BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(list);
        sp.setBorder(BorderFactory.createTitledBorder("Open alerts sent to you"));
        add(sp, BorderLayout.CENTER);

        JButton refresh = new JButton("Refresh"), yes = new JButton("I can donate"), no = new JButton("I can't donate");
        refresh.addActionListener(e -> load(donor));
        yes.addActionListener(e -> answer(donor, true));
        no.addActionListener(e -> answer(donor, false));
        JPanel buttons = new JPanel(); buttons.add(refresh); buttons.add(yes); buttons.add(no);
        JPanel south = new JPanel(new BorderLayout()); south.add(status, BorderLayout.NORTH); south.add(buttons, BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);
        load(donor);
    }

    private void load(Donor donor) {
        model.clear();
        AlertResponseListener l = DonorController.getInstance().getAlertResponseListener();
        List<AlertInfo> alerts = l == null ? List.of() : l.openAlertsFor(donor);
        alerts.forEach(model::addElement);
        status.setText(alerts.isEmpty() ? "No open emergency alerts right now." : " ");
    }

    private void answer(Donor donor, boolean accept) {
        AlertInfo a = list.getSelectedValue();
        if (a == null) { FormUtil.error(this, new Exception("Select an alert first.")); return; }
        try {
            AlertReply r = DonorController.getInstance().respondToAlert(donor, a.getAlertId(), a.getBank(), accept);
            switch (r) {
                case ACCEPTED_AND_BOOKED: status.setText("Thank you! An urgent appointment was booked at " + a.getBank().getName() + "."); break;
                case DECLINED: status.setText("Your answer was recorded. Thank you."); break;
                case NOT_ELIGIBLE: status.setText("Thank you - you are not eligible to donate right now."); break;
                default: status.setText("This alert is closed - the need has been covered. Thank you!");
            }
            load(donor);
        } catch (RuntimeException ex) { FormUtil.error(this, ex); }
    }
}
