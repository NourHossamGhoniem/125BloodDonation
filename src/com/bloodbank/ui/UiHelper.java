package com.bloodbank.ui;

import com.bloodbank.model.BloodBank;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.event.HierarchyEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class UiHelper {
    public static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private UiHelper() {}

    public static void error(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Info", JOptionPane.INFORMATION_MESSAGE);
    }

    public static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    public static LocalDateTime parseDateTime(String text) {
        return LocalDateTime.parse(text.trim(), DT);
    }

    public static JComboBox<BloodBank> bankCombo(List<BloodBank> banks) {
        JComboBox<BloodBank> cb = new JComboBox<>(banks.toArray(new BloodBank[0]));
        cb.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                super.getListCellRendererComponent(l, v, i, s, f);
                if (v instanceof BloodBank) setText(((BloodBank) v).getName());
                return this;
            }
        });
        return cb;
    }

    public static void onShow(JComponent c, Runnable action) {
        c.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && c.isShowing()) action.run();
        });
    }
}
