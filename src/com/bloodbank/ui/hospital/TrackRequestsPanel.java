package com.bloodbank.ui.hospital;

import com.bloodbank.controller.RequestController;
import com.bloodbank.model.BloodRequest;
import com.bloodbank.model.HospitalStaff;
import com.bloodbank.model.RequestItem;
import com.bloodbank.ui.UiHelper;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** UC-16/17/18: follow my requests, cancel (before dispatch) and confirm receipt. */
public class TrackRequestsPanel extends JPanel {
    private final RequestController controller;
    private final HospitalStaff staff;
    private final DefaultTableModel model = UiHelper.model("#", "Blood bank", "Urgency", "Status", "Required by", "Items");
    private final JTable table = new JTable(model);
    private List<BloodRequest> current = new ArrayList<>();

    public TrackRequestsPanel(RequestController controller, HospitalStaff staff) {
        this.controller = controller;
        this.staff = staff;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JButton refresh = new JButton("Refresh");
        JButton cancel = new JButton("Cancel selected");
        JButton confirm = new JButton("Confirm receipt");
        refresh.addActionListener(e -> refresh());
        cancel.addActionListener(e -> act(true));
        confirm.addActionListener(e -> act(false));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(refresh); buttons.add(cancel); buttons.add(confirm);
        add(buttons, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        model.setRowCount(0);
        current = controller.getRequestsOfHospital(staff.getHospital());
        for (BloodRequest r : current) {
            StringBuilder items = new StringBuilder();
            for (RequestItem i : r.getItems()) { if (items.length() > 0) items.append("; "); items.append(i); }
            model.addRow(new Object[]{r.getRequestId(), r.getBloodBank().getName(), r.getUrgency(),
                    r.getStatus(), r.getRequiredBy().format(UiHelper.DT), items});
        }
    }

    private void act(boolean cancel) {
        int row = table.getSelectedRow();
        if (row < 0) { UiHelper.error(this, "Select a request first."); return; }
        try {
            BloodRequest r = current.get(row);
            if (cancel) controller.cancelRequest(r); else controller.confirmReceipt(r);
            refresh();
        } catch (RuntimeException ex) {
            UiHelper.error(this, ex.getMessage());
        }
    }
}
