package bloodbank.ui;

import bloodbank.demo.AppContext;
import bloodbank.demo.DemoData;

import javax.swing.*;

/**
 * Standalone launcher for Kareem's screens (blood bank staff view).
 * Nour's dashboard will host the same two panels after login.
 * Run: java -cp out bloodbank.ui.StaffApp
 */
public class StaffApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AppContext ctx = new AppContext();
            ctx.notifications.setEchoToConsole(false);
            DemoData data = DemoData.seed(ctx);

            DonationPanel donationPanel = new DonationPanel(ctx.donationController, data.bank, "staff-kareem", data.donors);
            InventoryPanel inventoryPanel = new InventoryPanel(ctx.inventoryController, data.bank, "staff-kareem");
            donationPanel.setOnDataChanged(inventoryPanel::refresh);

            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Donation & lab", donationPanel);
            tabs.addTab("Inventory", inventoryPanel);
            tabs.addChangeListener(e -> inventoryPanel.refresh());

            JFrame frame = new JFrame("Blood Bank - Staff: " + data.bank.getName());
            frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            frame.setContentPane(tabs);
            frame.setSize(950, 650);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
