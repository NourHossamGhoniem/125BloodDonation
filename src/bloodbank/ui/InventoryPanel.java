package bloodbank.ui;

import bloodbank.controller.InventoryController;
import bloodbank.model.BloodBank;
import bloodbank.model.BloodUnit;
import bloodbank.shared.BloodGroup;
import bloodbank.shared.ComponentType;
import bloodbank.shared.UnitStatus;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Vector;

/**
 * Blood bank staff inventory screen: UC-23 (stock + unit status), UC-24 (discard), UC-25 (alerts).
 * Low stock and expiring units are highlighted (NFR-15).
 */
public class InventoryPanel extends JPanel {
    private static final Color LOW = new Color(255, 205, 205);
    private static final Color SOON = new Color(255, 232, 190);
    private static final Color GREY = new Color(225, 225, 225);
    private static final Color QUAR = new Color(215, 230, 255);

    private final InventoryController controller;
    private final BloodBank bank;
    private final String staffId;

    private final JLabel banner = new JLabel(" ");
    private final DefaultTableModel stockModel;
    private final DefaultTableModel unitsModel;
    private final JTable stockTable;
    private final JTable unitsTable;
    private final JTextField search = new JTextField(14);
    private final JComboBox<UnitStatus> statusBox = new JComboBox<>();
    private final JTextField reason = new JTextField(18);
    private final JLabel message = new JLabel(" ");

    public InventoryPanel(InventoryController controller, BloodBank bank, String staffId) {
        this.controller = controller;
        this.bank = bank;
        this.staffId = staffId;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // ---- top: banner and buttons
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

        // ---- center: stock summary + units table
        List<ComponentType> comps = java.util.Arrays.asList(ComponentType.values());
        Vector<String> stockCols = new Vector<>();
        stockCols.add("Blood group");
        for (ComponentType c : comps) stockCols.add(c.name());
        stockCols.add("Total");
        stockModel = new DefaultTableModel(stockCols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        stockTable = new JTable(stockModel);
        stockTable.setDefaultRenderer(Object.class, new StockRenderer());
        stockTable.setRowHeight(22);

        unitsModel = new DefaultTableModel(new Object[]{"Unit code", "Group", "Component", "Collected", "Expires", "Days left", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        unitsTable = new JTable(unitsModel);
        unitsTable.setDefaultRenderer(Object.class, new UnitRenderer());
        unitsTable.setAutoCreateRowSorter(true);
        unitsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane stockScroll = new JScrollPane(stockTable);
        stockScroll.setBorder(BorderFactory.createTitledBorder("Stock (available, unexpired units)"));
        stockScroll.setPreferredSize(new Dimension(600, 210));

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchBar.add(new JLabel("Search unit code:"));
        searchBar.add(search);
        JButton go = new JButton("Search");
        go.addActionListener(e -> refresh());
        search.addActionListener(e -> refresh());
        searchBar.add(go);

        JPanel unitsPanel = new JPanel(new BorderLayout());
        unitsPanel.setBorder(BorderFactory.createTitledBorder("Units (red = expired/low, orange = expires soon, blue = quarantined)"));
        unitsPanel.add(searchBar, BorderLayout.NORTH);
        unitsPanel.add(new JScrollPane(unitsTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, stockScroll, unitsPanel);
        split.setResizeWeight(0.35);
        add(split, BorderLayout.CENTER);

        // ---- bottom: change status / discard
        for (UnitStatus s : UnitStatus.values()) {
            if (s != UnitStatus.RESERVED) statusBox.addItem(s); // reserved only by a blood request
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

        refresh();
    }

    /** Reload everything from the controller. */
    public void refresh() {
        // low stock banner
        List<BloodGroup> low = controller.getLowStockGroups(bank);
        if (low.isEmpty()) {
            banner.setForeground(new Color(0, 120, 0));
            banner.setText("Stock levels OK (minimum " + controller.getMinStockPerGroup() + " per blood group)");
        } else {
            banner.setForeground(Color.RED);
            banner.setText("LOW STOCK: " + low + " (minimum " + controller.getMinStockPerGroup() + " per group)");
        }
        // stock table
        stockModel.setRowCount(0);
        Map<BloodGroup, Map<ComponentType, Integer>> summary = controller.getStockSummary(bank);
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
        // units table
        unitsModel.setRowCount(0);
        LocalDate today = LocalDate.now();
        for (BloodUnit u : controller.searchUnits(bank, search.getText())) {
            long daysLeft = ChronoUnit.DAYS.between(today, u.getExpiryDate());
            unitsModel.addRow(new Object[]{u.getUnitCode(), u.getBloodGroup(), u.getComponent(),
                    u.getCollectionDate(), u.getExpiryDate(), daysLeft, u.getStatus()});
        }
    }

    private String selectedCode() {
        int viewRow = unitsTable.getSelectedRow();
        if (viewRow < 0) throw new IllegalStateException("Select a unit in the table first");
        return (String) unitsModel.getValueAt(unitsTable.convertRowIndexToModel(viewRow), 0);
    }

    private void changeStatus() {
        try {
            String code = selectedCode();
            controller.changeStatus(staffId, code, (UnitStatus) statusBox.getSelectedItem(), reason.getText().trim());
            show("Unit " + code + " is now " + statusBox.getSelectedItem(), false);
        } catch (RuntimeException ex) {
            show(ex.getMessage(), true);
        }
        refresh();
    }

    private void discardSelected() {
        try {
            String code = selectedCode();
            controller.discardUnit(staffId, code, reason.getText());
            show("Unit " + code + " discarded.", false);
        } catch (RuntimeException ex) {
            show(ex.getMessage(), true);
        }
        refresh();
    }

    private void runExpiryCheck() {
        InventoryController.ExpiryCheckResult r = controller.runExpiryCheck(staffId, bank);
        show(r.newlyExpired.size() + " unit(s) expired, " + r.expiringSoon.size() + " expiring within "
                + controller.getExpiryAlertDays() + " days, low stock groups: " + r.lowStockGroups, !r.lowStockGroups.isEmpty());
        refresh();
    }

    private void show(String text, boolean warning) {
        message.setForeground(warning ? Color.RED : new Color(0, 100, 0));
        message.setText(text);
    }

    // ---------- test helpers ----------
    public String getBannerText() { return banner.getText(); }
    public int getUnitRowCount() { return unitsModel.getRowCount(); }
    public String getMessageText() { return message.getText(); }

    // ---------- renderers ----------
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
                if (status == UnitStatus.EXPIRED || (daysLeft < 0 && !status.isFinal())) bg = LOW;
                else if (status.isFinal()) bg = GREY;
                else if (status == UnitStatus.QUARANTINED) bg = QUAR;
                else if (daysLeft <= controller.getExpiryAlertDays()) bg = SOON;
                c.setBackground(bg);
            }
            return c;
        }
    }
}
