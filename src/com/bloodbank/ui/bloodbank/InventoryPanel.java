package com.bloodbank.ui.bloodbank;

import com.bloodbank.controller.InventoryController;
import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;
import com.bloodbank.enums.UnitStatus;
import com.bloodbank.model.BloodBank;
import com.bloodbank.model.BloodUnit;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Vector;
import java.util.function.Supplier;

/**
 * UC-23 (stock and unit status), UC-24 (discard) and UC-25 (alerts).
 * Low stock and expiring units are highlighted (NFR-15).
 */
public class InventoryPanel extends JPanel {

    private static final Color LOW = new Color(255, 205, 205);
    private static final Color SOON = new Color(255, 232, 190);
    private static final Color GREY = new Color(225, 225, 225);
    private static final Color QUAR = new Color(215, 230, 255);

    private final InventoryController controller = InventoryController.getInstance();
    private final Supplier<BloodBank> bank;

    private final JLabel banner = new JLabel(" ");
    private final DefaultTableModel stockModel;
    private final DefaultTableModel unitsModel;
    private final JTable unitsTable;
    private final JTextField search = new JTextField(14);
    private final JComboBox<UnitStatus> statusBox = new JComboBox<>();
    private final JTextField reason = new JTextField(18);
    private final JLabel message = new JLabel(" ");

    public InventoryPanel(Supplier<BloodBank> bank) {
        this.bank = bank;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        banner.setFont(banner.getFont().deriveFont(Font.BOLD, 14f));
        JButton refresh = new JButton("Refresh");
        JButton expiryCheck = new JButton("Run expiry check");
        refresh.addActionListener(e -> refresh());
        expiryCheck.addActionListener(e -> runExpiryCheck());
        JPanel top = new JPanel(new BorderLayout());
        top.add(banner, BorderLayout.CENTER);
        JPanel topButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        topButtons.add(refresh);
        topButtons.add(expiryCheck);
        top.add(topButtons, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        Vector<String> stockCols = new Vector<>();
        stockCols.add("Blood group");
        for (ComponentType c : ComponentType.values()) {
            stockCols.add(c.name());
        }
        stockCols.add("Total");
        stockModel = new DefaultTableModel(stockCols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable stockTable = new JTable(stockModel);
        stockTable.setDefaultRenderer(Object.class, new StockRenderer());
        stockTable.setRowHeight(20);

        unitsModel = new DefaultTableModel(new Object[]{"Unit code", "Group", "Component", "Collected",
                "Expires", "Days left", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        unitsTable = new JTable(unitsModel);
        unitsTable.setDefaultRenderer(Object.class, new UnitRenderer());
        unitsTable.setAutoCreateRowSorter(true);
        unitsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane stockScroll = new JScrollPane(stockTable);
        stockScroll.setBorder(BorderFactory.createTitledBorder("Stock (available, unexpired units)"));
        stockScroll.setPreferredSize(new Dimension(600, 200));

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchBar.add(new JLabel("Search unit code:"));
        searchBar.add(search);
        JButton go = new JButton("Search");
        go.addActionListener(e -> refresh());
        search.addActionListener(e -> refresh());
        searchBar.add(go);

        JPanel unitsPanel = new JPanel(new BorderLayout());
        unitsPanel.setBorder(BorderFactory.createTitledBorder(
                "Units (red = expired, orange = expires soon, blue = quarantined, grey = finished)"));
        unitsPanel.add(searchBar, BorderLayout.NORTH);
        unitsPanel.add(new JScrollPane(unitsTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, stockScroll, unitsPanel);
        split.setResizeWeight(0.35);
        add(split, BorderLayout.CENTER);

        for (UnitStatus s : UnitStatus.values()) {
            if (s != UnitStatus.RESERVED) { // only a blood request can reserve a unit
                statusBox.addItem(s);
            }
        }
        JButton apply = new JButton("Change status");
        JButton discard = new JButton("Discard unit");
        apply.addActionListener(e -> changeStatus());
        discard.addActionListener(e -> discardSelected());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(new JLabel("Selected unit:"));
        actions.add(statusBox);
        actions.add(apply);
        actions.add(new JLabel("Reason:"));
        actions.add(reason);
        actions.add(discard);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(actions, BorderLayout.NORTH);
        bottom.add(message, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refresh();
            }
        });
        refresh();
    }

    /** Reloads the banner and both tables. */
    public void refresh() {
        BloodBank b = bank.get();
        int min = controller.getMinStockPerGroup();
        List<BloodGroup> low = controller.getLowStockGroups(b);
        if (low.isEmpty()) {
            banner.setForeground(new Color(0, 120, 0));
            banner.setText(b.getName() + ": stock levels OK (minimum " + min + " per blood group)");
        } else {
            StringBuilder sb = new StringBuilder();
            for (BloodGroup g : low) {
                sb.append(sb.length() == 0 ? "" : ", ").append(g.getLabel());
            }
            banner.setForeground(Color.RED);
            banner.setText(b.getName() + ": LOW STOCK for " + sb + " (minimum " + min + ")");
        }

        stockModel.setRowCount(0);
        Map<BloodGroup, Map<ComponentType, Integer>> summary = controller.getStockSummary(b);
        for (BloodGroup g : BloodGroup.values()) {
            Vector<Object> row = new Vector<>();
            row.add(g.getLabel());
            int total = 0;
            for (ComponentType c : ComponentType.values()) {
                int n = summary.get(g).get(c);
                total += n;
                row.add(n);
            }
            row.add(total);
            stockModel.addRow(row);
        }

        unitsModel.setRowCount(0);
        LocalDate today = LocalDate.now();
        for (BloodUnit u : controller.searchUnits(b, search.getText())) {
            long daysLeft = ChronoUnit.DAYS.between(today, u.getExpiryDate());
            unitsModel.addRow(new Object[]{u.getUnitCode(), u.getBloodGroup().getLabel(), u.getComponent(),
                    u.getCollectionDate(), u.getExpiryDate(), daysLeft, u.getStatus()});
        }
    }

    private String selectedCode() {
        int viewRow = unitsTable.getSelectedRow();
        if (viewRow < 0) {
            throw new IllegalStateException("Select a unit in the table first");
        }
        return (String) unitsModel.getValueAt(unitsTable.convertRowIndexToModel(viewRow), 0);
    }

    private void changeStatus() {
        try {
            String code = selectedCode();
            controller.changeStatus(code, (UnitStatus) statusBox.getSelectedItem(), reason.getText().trim());
            show("Unit " + code + " is now " + statusBox.getSelectedItem(), false);
        } catch (RuntimeException ex) {
            show(ex.getMessage(), true);
        }
        refresh();
    }

    private void discardSelected() {
        try {
            String code = selectedCode();
            controller.discardUnit(code, reason.getText());
            show("Unit " + code + " discarded.", false);
        } catch (RuntimeException ex) {
            show(ex.getMessage(), true);
        }
        refresh();
    }

    private void runExpiryCheck() {
        InventoryController.ExpiryCheckResult r = controller.runExpiryCheck(bank.get());
        show(r.newlyExpired.size() + " unit(s) expired, " + r.expiringSoon.size() + " expiring within "
                + controller.getExpiryAlertDays() + " days, " + r.lowStockGroups.size() + " blood group(s) low.",
                !r.lowStockGroups.isEmpty());
        refresh();
    }

    private void show(String text, boolean warning) {
        message.setForeground(warning ? Color.RED : new Color(0, 100, 0));
        message.setText(text);
    }

    private class StockRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
            Component c = super.getTableCellRendererComponent(t, v, sel, focus, row, col);
            if (!sel) {
                int total = (Integer) stockModel.getValueAt(row, stockModel.getColumnCount() - 1);
                c.setBackground(total < controller.getMinStockPerGroup() ? LOW : Color.WHITE);
            }
            return c;
        }
    }

    private class UnitRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
            Component c = super.getTableCellRendererComponent(t, v, sel, focus, row, col);
            if (!sel) {
                int m = t.convertRowIndexToModel(row);
                UnitStatus status = (UnitStatus) unitsModel.getValueAt(m, 6);
                long daysLeft = (Long) unitsModel.getValueAt(m, 5);
                Color bg = Color.WHITE;
                if (status == UnitStatus.EXPIRED || (daysLeft < 0 && !status.isFinal())) {
                    bg = LOW;
                } else if (status.isFinal()) {
                    bg = GREY;
                } else if (status == UnitStatus.QUARANTINED) {
                    bg = QUAR;
                } else if (daysLeft <= controller.getExpiryAlertDays()) {
                    bg = SOON;
                }
                c.setBackground(bg);
            }
            return c;
        }
    }
}
