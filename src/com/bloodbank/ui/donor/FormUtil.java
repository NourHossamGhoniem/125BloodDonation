package com.bloodbank.ui.donor;

import com.bloodbank.model.Donor;
import com.bloodbank.model.User;
import com.bloodbank.service.AuthService;

import javax.swing.*;
import java.awt.*;

/** Small Swing helpers shared by the donor screens. Owner: Sama */
final class FormUtil {
    private FormUtil() {}

    /** The logged-in donor, or null when nobody (or a non-donor) is logged in. */
    static Donor currentDonor() {
        User u = AuthService.getInstance().getCurrentUser();
        return u instanceof Donor ? (Donor) u : null;
    }

    /** Shown instead of a screen when no donor is logged in. */
    static void showNeedLogin(JPanel panel) {
        panel.setLayout(new BorderLayout());
        panel.add(new JLabel("Please log in as a donor to use this screen.", SwingConstants.CENTER), BorderLayout.CENTER);
    }

    static JPanel form() { JPanel p = new JPanel(new GridBagLayout()); p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12)); return p; }

    static void row(JPanel p, int y, String label, JComponent c) {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4); g.gridy = y; g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; p.add(new JLabel(label), g);
        g.gridx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1; p.add(c, g);
    }

    static JLabel title(String text) {
        JLabel l = new JLabel(text); l.setFont(l.getFont().deriveFont(Font.BOLD, 18f));
        l.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 12)); return l;
    }

    static void error(Component parent, Exception e) {
        JOptionPane.showMessageDialog(parent, e.getMessage(), "Cannot complete action", JOptionPane.WARNING_MESSAGE);
    }
    static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Done", JOptionPane.INFORMATION_MESSAGE);
    }
}
