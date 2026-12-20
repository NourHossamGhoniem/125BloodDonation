package com.bloodbank.ui.hospital;

import com.bloodbank.controller.RequestController;
import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;
import com.bloodbank.enums.UrgencyLevel;
import com.bloodbank.model.BloodBank;
import com.bloodbank.model.BloodRequest;
import com.bloodbank.model.HospitalStaff;
import com.bloodbank.model.RequestItem;
import com.bloodbank.ui.RequestsModule;
import com.bloodbank.ui.UiHelper;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class NewRequestPanel extends JPanel {
    private final RequestController controller;
    private final Supplier<HospitalStaff> staffSupplier;
    private final Supplier<List<BloodBank>> banks;

    private final JComboBox<BloodBank> bankBox = UiHelper.bankCombo(new ArrayList<>());
    private final JTextField patientField = new JTextField(15);
    private final JComboBox<UrgencyLevel> urgencyBox = new JComboBox<>(UrgencyLevel.values());
    private final JTextField requiredByField =
            new JTextField(LocalDateTime.now().plusHours(6).format(UiHelper.DT), 15);
    private final JTextField reasonField = new JTextField(20);
    private final JLabel emergencyBanner = new JLabel(" ");
    private final JComboBox<BloodGroup> groupBox = new JComboBox<>(BloodGroup.values());
    private final JComboBox<ComponentType> componentBox = new JComboBox<>(ComponentType.values());
    private final JSpinner qtySpinner = new JSpinner(new SpinnerNumberModel(1, 0, 50, 1));
    private final DefaultListModel<RequestItem> itemModel = new DefaultListModel<>();
    private final JList<RequestItem> itemList = new JList<>(itemModel);

    public NewRequestPanel() {
        this(RequestsModule.requests(), RequestsModule::getCurrentStaff, RequestsModule::getBanks);
    }

    public NewRequestPanel(RequestController controller, Supplier<HospitalStaff> staffSupplier,
                           Supplier<List<BloodBank>> banks) {
        this.controller = controller;
        this.staffSupplier = staffSupplier;
        this.banks = banks;

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Blood bank:"));                     form.add(bankBox);
        form.add(new JLabel("Patient reference:"));              form.add(patientField);
        form.add(new JLabel("Urgency:"));                        form.add(urgencyBox);
        form.add(new JLabel("Required by (yyyy-MM-dd HH:mm):")); form.add(requiredByField);
        form.add(new JLabel("Emergency reason:"));               form.add(reasonField);
        reasonField.setEnabled(false);

        emergencyBanner.setOpaque(true);
        urgencyBox.addActionListener(e -> {
            boolean emergency = urgencyBox.getSelectedItem() == UrgencyLevel.EMERGENCY;
            reasonField.setEnabled(emergency);
            emergencyBanner.setText(emergency ? "  EMERGENCY - this request goes to the top of the queue  " : " ");
            emergencyBanner.setBackground(emergency ? new Color(220, 40, 40) : getBackground());
            emergencyBanner.setForeground(Color.WHITE);
        });

        JPanel itemRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        itemRow.add(groupBox); itemRow.add(componentBox); itemRow.add(new JLabel("Qty:")); itemRow.add(qtySpinner);
        JButton addItem = new JButton("Add item");
        addItem.addActionListener(e -> itemModel.addElement(new RequestItem(
                (BloodGroup) groupBox.getSelectedItem(), (ComponentType) componentBox.getSelectedItem(),
                (Integer) qtySpinner.getValue())));
        JButton removeItem = new JButton("Remove selected");
        removeItem.addActionListener(e -> {
            int i = itemList.getSelectedIndex();
            if (i >= 0) itemModel.remove(i);
        });
        itemRow.add(addItem); itemRow.add(removeItem);

        JPanel itemsPanel = new JPanel(new BorderLayout());
        itemsPanel.add(itemRow, BorderLayout.NORTH);
        itemsPanel.add(new JScrollPane(itemList), BorderLayout.CENTER);
        itemsPanel.setBorder(BorderFactory.createTitledBorder("Blood items"));

        JButton submit = new JButton("Submit request");
        submit.addActionListener(e -> submit());

        JPanel north = new JPanel(new BorderLayout(4, 4));
        north.add(emergencyBanner, BorderLayout.NORTH);
        north.add(form, BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);
        add(itemsPanel, BorderLayout.CENTER);
        add(submit, BorderLayout.SOUTH);

        reloadBanks();
        UiHelper.onShow(this, this::reloadBanks);
    }

    private void reloadBanks() {
        Object keep = bankBox.getSelectedItem();
        bankBox.setModel(new DefaultComboBoxModel<>(banks.get().toArray(new BloodBank[0])));
        if (keep != null) bankBox.setSelectedItem(keep);
    }

    private void submit() {
        try {
            HospitalStaff staff = staffSupplier.get();
            if (staff == null) throw new IllegalStateException("No hospital staff user is logged in.");
            List<RequestItem> items = new ArrayList<>();
            for (int i = 0; i < itemModel.size(); i++) items.add(itemModel.get(i));
            BloodRequest req = controller.submitRequest(staff, (BloodBank) bankBox.getSelectedItem(),
                    patientField.getText(), (UrgencyLevel) urgencyBox.getSelectedItem(),
                    UiHelper.parseDateTime(requiredByField.getText()), items, reasonField.getText());
            UiHelper.info(this, "Request submitted. Your request number is #" + req.getRequestId()
                    + " (status " + req.getStatus() + ").");
            patientField.setText(""); reasonField.setText(""); itemModel.clear();
            urgencyBox.setSelectedItem(UrgencyLevel.ROUTINE);
        } catch (DateTimeParseException ex) {
            UiHelper.error(this, "Please write the date like 2026-12-25 14:30");
        } catch (RuntimeException ex) {
            UiHelper.error(this, ex.getMessage());
        }
    }
}
