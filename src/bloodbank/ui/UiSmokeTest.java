package bloodbank.ui;

import bloodbank.demo.AppContext;
import bloodbank.demo.DemoData;

/**
 * Builds both panels without opening a window (works headless) and drives the buttons,
 * to prove the screens are wired to the controllers.
 * Run: java -Djava.awt.headless=true -cp out bloodbank.ui.UiSmokeTest
 */
public class UiSmokeTest {
    private static int failures = 0;

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "ok   " : "FAIL ") + what);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        AppContext ctx = new AppContext();
        ctx.notifications.setEchoToConsole(false);
        DemoData data = DemoData.seed(ctx);

        DonationPanel donation = new DonationPanel(ctx.donationController, data.bank, "staff-test", data.donors);
        InventoryPanel inventory = new InventoryPanel(ctx.inventoryController, data.bank, "staff-test");
        donation.setOnDataChanged(inventory::refresh);

        check(inventory.getBannerText().startsWith("LOW STOCK") && inventory.getBannerText().contains("O-"),
                "inventory banner shows LOW STOCK for O-");
        int rowsBefore = inventory.getUnitRowCount();

        donation.clickEvaluate(); // default donor = Ahmed, default values are healthy
        check(donation.getLogText().contains("Screening passed"), "screening passes with default values");
        donation.clickRecord();
        check(donation.getLogText().contains("recorded"), "donation recorded from the screen");
        check(inventory.getUnitRowCount() == rowsBefore + 1, "inventory table shows the new quarantined unit");

        donation.clickSubmitResults();
        check(donation.getLogText().contains("Results saved"), "lab results submitted from the screen");

        donation.clickEvaluate(); // Ahmed again, but screening passes and then the 90-day rule must block
        donation.clickRecord();
        check(donation.getLogText().contains("not eligible"), "second donation is refused on screen");

        System.out.println(failures == 0 ? "UI smoke test passed" : failures + " UI checks failed");
        if (failures > 0) System.exit(1);
    }
}
