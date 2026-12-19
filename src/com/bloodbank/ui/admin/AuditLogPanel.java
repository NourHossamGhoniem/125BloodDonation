package com.bloodbank.ui.admin;

import com.bloodbank.controller.AdminController;
import com.bloodbank.model.AuditLog;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.format.DateTimeFormatter;

/**
 * AuditLogPanel - read-only view of every important action in the system.
 * Owner: Nour
 */
public class AuditLogPanel extends JPanel {

    private final AdminController controller = new AdminController();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"#", "Time", "User", "Action", "Details"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JTextField searchField = new JTextField(18);
    private final JLabel countLabel = new JLabel();

    public AuditLogPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Audit Log");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        JButton searchButton = new JButton("Search");
        JButton refreshButton = new JButton("Refresh");
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        searchPanel.add(new JLabel("Filter:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(refreshButton);
        JPanel top = new JPanel(new BorderLayout());
        top.add(title, BorderLayout.WEST);
        top.add(searchPanel, BorderLayout.EAST);

        table.getColumnModel().getColumn(0).setPreferredWidth(40);
        table.getColumnModel().getColumn(1).setPreferredWidth(130);
        table.getColumnModel().getColumn(2).setPreferredWidth(160);
        table.getColumnModel().getColumn(3).setPreferredWidth(140);
        table.getColumnModel().getColumn(4).setPreferredWidth(380);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(countLabel, BorderLayout.SOUTH);

        searchButton.addActionListener(e -> refresh());
        searchField.addActionListener(e -> refresh());
        refreshButton.addActionListener(e -> {
            searchField.setText("");
            refresh();
        });

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refresh();
            }
        });
        refresh();
    }

    private void refresh() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        model.setRowCount(0);
        for (AuditLog log : controller.searchAuditLogs(searchField.getText())) {
            model.addRow(new Object[]{log.getLogId(), log.getTimestamp().format(fmt), log.getActor(), log.getAction(), log.getDetails()});
        }
        countLabel.setText(model.getRowCount() + " entries (newest first)");
    }
}
