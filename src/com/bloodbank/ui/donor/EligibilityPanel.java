package com.bloodbank.ui.donor;

import com.bloodbank.controller.DonorController;
import com.bloodbank.model.Donor;
import com.bloodbank.model.EligibilityResult;

import javax.swing.*;
import java.awt.*;

/**
 * EligibilityPanel - UC-06 Check Eligibility: shows eligible, or the reason and the next eligible date.
 * Owner: Sama
 */
public class EligibilityPanel extends JPanel {
    public EligibilityPanel() { this(FormUtil.currentDonor()); }

    public EligibilityPanel(Donor donor) {
        if (donor == null) { FormUtil.showNeedLogin(this); return; }
        setLayout(new BorderLayout());
        add(FormUtil.title("Check My Eligibility"), BorderLayout.NORTH);
        JLabel result = new JLabel("Press the button to check.", SwingConstants.CENTER);
        result.setFont(result.getFont().deriveFont(15f));
        add(result, BorderLayout.CENTER);
        JButton check = new JButton("Check eligibility");
        check.addActionListener(e -> {
            EligibilityResult r = DonorController.getInstance().checkEligibility(donor);
            String color = r.isEligible() ? "#1b7f3b" : "#b3261e";
            result.setText("<html><div style='text-align:center;width:420px;color:" + color + "'><b>"
                    + (r.isEligible() ? "ELIGIBLE" : "NOT ELIGIBLE") + "</b><br>" + r.getReason()
                    + (r.getNextEligibleDate() != null ? "<br><br>You can donate again on <b>" + r.getNextEligibleDate() + "</b>." : "")
                    + "</div></html>");
        });
        JPanel south = new JPanel(); south.add(check);
        add(south, BorderLayout.SOUTH);
    }
}
