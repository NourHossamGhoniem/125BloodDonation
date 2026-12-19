package bloodbank.demo;

import bloodbank.integration.Donor;
import bloodbank.model.BloodBank;
import bloodbank.model.BloodUnit;
import bloodbank.model.Donation;
import bloodbank.model.HealthScreening;
import bloodbank.shared.BloodGroup;
import bloodbank.shared.ComponentType;
import bloodbank.shared.UnitStatus;

import java.util.Arrays;
import java.util.List;

/** Console walk-through of Kareem's whole module. Run this if the GUI is not available. */
public class Demo {
    public static void main(String[] args) {
        AppContext ctx = new AppContext();
        DemoData data = DemoData.seed(ctx);
        BloodBank bank = data.bank;
        Donor ahmed = data.donors.get(0);
        Donor mona = data.donors.get(1);
        Donor youssef = data.donors.get(2);
        String staff = "staff-kareem";

        step("1. Stock before anything happens");
        System.out.println("Low stock groups: " + ctx.inventoryController.getLowStockGroups(bank));

        step("2. Screening FAILS (low hemoglobin) -> donation is blocked, reason stored");
        HealthScreening bad = ctx.donationController.screenDonor(staff, ahmed, 80, 11.0, "120/80", 36.6);
        System.out.println("passed=" + bad.isPassed() + " reason=" + bad.getDeferralReason());
        try {
            ctx.donationController.recordDonation(staff, ahmed, bank, bad, 450, Arrays.asList(ComponentType.RED_CELLS), null, null);
        } catch (IllegalStateException e) {
            System.out.println("Blocked: " + e.getMessage());
        }

        step("3. Donor donated 30 days ago -> not eligible");
        HealthScreening okForMona = ctx.donationController.screenDonor(staff, mona, 62, 13.5, "118/76", 36.7);
        try {
            ctx.donationController.recordDonation(staff, mona, bank, okForMona, 450, Arrays.asList(ComponentType.RED_CELLS), null, null);
        } catch (IllegalStateException e) {
            System.out.println("Blocked: " + e.getMessage());
        }

        step("4. Screening PASSES -> donation recorded, units are QUARANTINED");
        HealthScreening good = ctx.donationController.screenDonor(staff, ahmed, 80, 14.2, "120/80", 36.6);
        Donation d = ctx.donationController.recordDonation(staff, ahmed, bank, good, 450,
                Arrays.asList(ComponentType.RED_CELLS, ComponentType.PLASMA, ComponentType.PLATELETS), null, null);
        d.getUnits().forEach(u -> System.out.println("  " + u));
        System.out.println("O- red cells in stock now (quarantined units do not count): "
                + bank.getStockLevel(BloodGroup.O_NEG, ComponentType.RED_CELLS));
        System.out.println("Ahmed's last donation date is now " + ahmed.getLastDonationDate());

        step("5. Unknown blood group: staff enter it at the first donation");
        HealthScreening goodY = ctx.donationController.screenDonor(staff, youssef, 75, 13.8, "125/82", 36.5);
        Donation dy = ctx.donationController.recordDonation(staff, youssef, bank, goodY, 450,
                Arrays.asList(ComponentType.RED_CELLS), BloodGroup.B_NEG, null);
        System.out.println("Youssef is now " + youssef.getBloodGroup() + ", unit " + dy.getUnits().get(0));

        step("6. Lab results: donation 1 SAFE (units AVAILABLE), donation 2 UNSAFE (units DISCARDED)");
        ctx.donationController.recordTestResult(staff, d.getDonationId(), "All tests negative", true);
        ctx.donationController.recordTestResult(staff, dy.getDonationId(), "Positive screening test", false);
        d.getUnits().forEach(u -> System.out.println("  " + u));
        dy.getUnits().forEach(u -> System.out.println("  " + u));

        step("7. Daily check: expired unit removed, expiry + low stock alerts");
        ctx.inventoryController.runExpiryCheck("system", bank);

        step("8. Sara's flow: find compatible units for an A- patient, reserve, dispatch, use");
        List<BloodUnit> found = ctx.inventoryController.findCompatibleUnits(bank, BloodGroup.A_NEG, ComponentType.RED_CELLS);
        System.out.println("First 3 suggestions (earliest expiry first):");
        found.stream().limit(3).forEach(u -> System.out.println("  " + u));
        String code = found.get(0).getUnitCode();
        ctx.inventoryController.reserveUnit("staff-sara", code, 501);
        try {
            ctx.inventoryController.reserveUnit("staff-sara", code, 502);
        } catch (IllegalStateException e) {
            System.out.println("Second request cannot take it: " + e.getMessage());
        }
        ctx.inventoryController.markDispatched("staff-sara", code);
        ctx.inventoryController.markUsed("staff-sara", code);
        System.out.println("Final: " + ctx.inventoryController.findUnit(code));

        step("9. Invalid manual change is refused (state diagram)");
        try {
            ctx.inventoryController.changeStatus(staff, d.getUnits().get(0).getUnitCode(), UnitStatus.USED, "test");
        } catch (IllegalStateException e) {
            System.out.println("Refused: " + e.getMessage());
        }

        step("10. Audit log");
        ctx.audit.getEntries().forEach(e -> System.out.println("  " + e));
    }

    private static void step(String title) {
        System.out.println();
        System.out.println("=== " + title + " ===");
    }
}
