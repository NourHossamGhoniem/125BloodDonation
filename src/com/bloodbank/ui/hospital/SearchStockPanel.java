package com.bloodbank.ui.hospital;

import com.bloodbank.controller.RequestController;
import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;
import com.bloodbank.model.BloodBank;
import com.bloodbank.ui.RequestsModule;
import com.bloodbank.ui.UiHelper;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.function.Supplier;

public class SearchStockPanel extends JPanel {
    private final RequestController controller;
    private final Supplier<List<BloodBank>> banks;
    private final JComboBox<Object> groupBox = new JComboBox<>();
    private final JComboBox<Object> componentBox = new JComboBox<>();
    private final JTextField cityField = new JTextField(12);
    private final DefaultTableModel model = UiHelper.model("Blood bank", "Blood group", "Component", "Units", "Earliest expiry");

    public SearchStockPanel() {
        this(RequestsModule.requests(), RequestsModule::getBanks);
    }

    public SearchStockPanel(RequestController controller, Supplier<List<BloodBank>> banks) {
        this.controller = controller;
        this.banks = banks;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        groupBox.addItem("Any");
        for (BloodGroup g : BloodGroup.values()) groupBox.addItem(g);
        componentBox.addItem("Any");
        for (ComponentType c : ComponentType.values()) componentBox.addItem(c);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Blood group:")); top.add(groupBox);
        top.add(new JLabel("Component:"));   top.add(componentBox);
        top.add(new JLabel("City:"));        top.add(cityField);
        JButton search = new JButton("Search");
        search.addActionListener(e -> search());
        top.add(search);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
    }

    private void search() {
        model.setRowCount(0);
        Object g = groupBox.getSelectedItem(), c = componentBox.getSelectedItem();
        List<RequestController.StockRow> rows = controller.searchStock(banks.get(),
                g instanceof BloodGroup ? (BloodGroup) g : null,
                c instanceof ComponentType ? (ComponentType) c : null,
                cityField.getText());
        for (RequestController.StockRow r : rows)
            model.addRow(new Object[]{r.bankName, r.group, r.component, r.count, r.earliestExpiry});
        if (rows.isEmpty()) UiHelper.info(this, "No matching stock found.");
    }
}
