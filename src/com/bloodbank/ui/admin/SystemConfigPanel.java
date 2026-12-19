package com.bloodbank.ui.admin;

import com.bloodbank.controller.AdminController;
import com.bloodbank.model.SystemConfig;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.Map;

/**
 * SystemConfigPanel - admin edits business rules (eligibility, expiry, security...).
 * Owner: Nour
 *
 * Only the "Value" column can be edited. Values are validated on Save.
 */
public class SystemConfigPanel extends JPanel {

    private final AdminController controller = new AdminController();
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Setting", "Description", "Value"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return col == 2;
        }
    };
    private final JTable table = new JTable(model);

    public SystemConfigPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("System Configuration (double-click a value to edit)");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));

        table.getColumnModel().getColumn(0).setPreferredWidth(200);
        table.getColumnModel().getColumn(1).setPreferredWidth(330);

        JButton saveButton = new JButton("Save Changes");
        JButton reloadButton = new JButton("Discard Changes");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(saveButton);
        buttons.add(reloadButton);

        add(title, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        saveButton.addActionListener(e -> save());
        reloadButton.addActionListener(e -> refresh());

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refresh();
            }
        });
        refresh();
    }

    private void refresh() {
        SystemConfig config = controller.getConfig();
        model.setRowCount(0);
        for (Map.Entry<String, String> e : config.getAll().entrySet()) {
            model.addRow(new Object[]{e.getKey(), config.getDescription(e.getKey()), e.getValue()});
        }
    }

    private void save() {
        // finish the cell the admin is still typing in
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }

        Map<String, String> current = controller.getConfig().getAll();
        int changed = 0;
        StringBuilder errors = new StringBuilder();

        for (int row = 0; row < model.getRowCount(); row++) {
            String key = (String) model.getValueAt(row, 0);
            String value = String.valueOf(model.getValueAt(row, 2)).trim();
            if (!value.equals(current.get(key))) {
                try {
                    controller.updateConfig(key, value);
                    changed++;
                } catch (RuntimeException ex) {
                    errors.append("- ").append(ex.getMessage()).append("\n");
                }
            }
        }

        if (errors.length() > 0) {
            JOptionPane.showMessageDialog(this, "Saved " + changed + " setting(s). These were NOT saved:\n" + errors,
                    "Some values are invalid", JOptionPane.WARNING_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Saved " + changed + " setting(s).");
        }
        refresh();
    }
}
