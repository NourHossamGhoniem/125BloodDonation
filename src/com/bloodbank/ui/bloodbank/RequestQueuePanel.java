package com.bloodbank.ui.bloodbank;

import com.bloodbank.controller.RequestController;
import com.bloodbank.enums.RequestStatus;
import com.bloodbank.model.BloodBank;
import com.bloodbank.model.BloodRequest;
import com.bloodbank.model.BloodUnit;
import com.bloodbank.model.RequestItem;
import com.bloodbank.ui.RequestsModule;
import com.bloodbank.ui.UiHelper;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class RequestQueuePanel extends JPanel {
    private final RequestController controller;
    private final Supplier<BloodBank> bankSupplier;
    private final Supplier<List<BloodUnit>> stockSupplier;

    private final DefaultTableModel model = UiHelper.model("#", "Urgency", "Hospital", "Patient", "Required by", "Status", "Items");
    private final JTable table = new JTable(model);
    private final DefaultListModel<BloodUnit> unitModel = new DefaultListModel<>();
    private final JList<BloodUnit> unitList = new JList<>(unitModel);
    private final JLabel detail = new JLabel("Select a request");
    private List<BloodRequest> current = new ArrayList<>();

    public RequestQueuePanel() {
        this(RequestsModule.requests(), RequestsModule::getCurrentBank, RequestsModule::getUnits);
    }

    public RequestQueuePanel(RequestController controller, Supplier<BloodBank> bankSupplier,
                             Supplier<List<BloodUnit>> stockSupplier) {
        this.controller = controller;
        this.bankSupplier = bankSupplier;
        this.stockSupplier = stockSupplier;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                if (!sel) comp.setBackground("EMERGENCY".equals(String.valueOf(t.getValueAt(r, 1)))
                        ? new Color(255, 200, 200) : Color.WHITE);
                return comp;
            }
        });
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showDetails(); });

        unitList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                super.getListCellRendererComponent(l, v, i, s, f);
                if (v instanceof BloodUnit) {
                    BloodUnit u = (BloodUnit) v;
                    setText(u.getUnitCode() + " | " + u.getBloodGroup() + " " + u.getComponent()
                            + " | expires " + u.getExpiryDate());
                }
                return this;
            }
        });

        JButton refresh = new JButton("Refresh");
        JButton approve = new JButton("Approve with selected units");
        JButton reject = new JButton("Reject...");
        JButton dispatch = new JButton("Dispatch");
        refresh.addActionListener(e -> refresh());
        approve.addActionListener(e -> approve());
        reject.addActionListener(e -> reject());
        dispatch.addActionListener(e -> dispatch());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(refresh); buttons.add(approve); buttons.add(reject); buttons.add(dispatch);

        JPanel right = new JPanel(new BorderLayout(4, 4));
        right.add(detail, BorderLayout.NORTH);
        right.add(new JScrollPane(unitList), BorderLayout.CENTER);
        right.setBorder(BorderFactory.createTitledBorder("Compatible units (earliest expiry first)"));
        right.setPreferredSize(new Dimension(360, 100));

        add(buttons, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
        refresh();
        UiHelper.onShow(this, this::refresh);
    }

    public void refresh() {
        model.setRowCount(0);
        unitModel.clear();
        detail.setText("Select a request");
        BloodBank bank = bankSupplier.get();
        current = (bank == null) ? new ArrayList<>() : controller.getQueue(bank);
        for (BloodRequest r : current) {
            StringBuilder items = new StringBuilder();
            for (RequestItem i : r.getItems()) { if (items.length() > 0) items.append("; "); items.append(i); }
            model.addRow(new Object[]{r.getRequestId(), r.getUrgency(), r.getHospital().getName(), r.getPatientRef(),
                    r.getRequiredBy().format(UiHelper.DT), r.getStatus(), items});
        }
    }

    private BloodRequest selected() {
        int row = table.getSelectedRow();
        if (row < 0) { UiHelper.error(this, "Select a request first."); return null; }
        return current.get(row);
    }

    private void showDetails() {
        int row = table.getSelectedRow();
        unitModel.clear();
        if (row < 0 || row >= current.size()) return;
        BloodRequest r = current.get(row);
        detail.setText("<html>Request #" + r.getRequestId() + " - " + r.getStatus()
                + (r.getEmergencyReason() != null ? "<br>Reason: " + r.getEmergencyReason() : "") + "</html>");
        if (r.getStatus() == RequestStatus.PENDING)
            for (BloodUnit u : controller.getCompatibleUnits(r, stockSupplier.get())) unitModel.addElement(u);
    }

    private void approve() {
        BloodRequest r = selected();
        if (r == null) return;
        try {
            controller.approveRequest(r, unitList.getSelectedValuesList());
            UiHelper.info(this, "Request #" + r.getRequestId() + " is now " + r.getStatus() + ".");
            refresh();
        } catch (RuntimeException ex) { UiHelper.error(this, ex.getMessage()); }
    }

    private void reject() {
        BloodRequest r = selected();
        if (r == null) return;
        String reason = JOptionPane.showInputDialog(this, "Reason for rejection:");
        if (reason == null) return;
        try { controller.rejectRequest(r, reason); refresh(); }
        catch (RuntimeException ex) { UiHelper.error(this, ex.getMessage()); }
    }

    private void dispatch() {
        BloodRequest r = selected();
        if (r == null) return;
        try {
            controller.dispatch(r);
            UiHelper.info(this, "Units dispatched at " + r.getDelivery().getDispatchTime().format(UiHelper.DT));
            refresh();
        } catch (RuntimeException ex) { UiHelper.error(this, ex.getMessage()); }
    }
}
