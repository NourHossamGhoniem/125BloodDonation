package bloodbank.demo;

import bloodbank.integration.Donor;
import bloodbank.model.BloodBank;
import bloodbank.model.BloodUnit;
import bloodbank.model.Donation;
import bloodbank.model.HealthScreening;
import bloodbank.shared.BloodGroup;
import bloodbank.shared.ComponentType;
import bloodbank.shared.SystemConfig;
import bloodbank.shared.UnitStatus;

import java.time.LocalDate;
import java.util.*;

/** Plain-Java checks of the rules in Phase 1. Run: java -cp out bloodbank.demo.SelfTest */
public class SelfTest {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean ok, String what) {
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL: " + what);
        }
    }

    private static boolean throwsIllegalState(Runnable r) {
        try {
            r.run();
            return false;
        } catch (IllegalStateException | IllegalArgumentException e) {
            return true;
        }
    }

    public static void main(String[] args) {
        compatibilityTable();
        plasmaRule();
        screeningRules();
        flowRules();
        stockRules();
        System.out.println(passed + " checks passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    /** The table in Phase 1 section 2.3, written out by hand and compared with the code for all 64 pairs. */
    private static void compatibilityTable() {
        Map<BloodGroup, Set<BloodGroup>> table = new EnumMap<>(BloodGroup.class);
        table.put(BloodGroup.O_NEG, EnumSet.of(BloodGroup.O_NEG));
        table.put(BloodGroup.O_POS, EnumSet.of(BloodGroup.O_POS, BloodGroup.O_NEG));
        table.put(BloodGroup.A_NEG, EnumSet.of(BloodGroup.A_NEG, BloodGroup.O_NEG));
        table.put(BloodGroup.A_POS, EnumSet.of(BloodGroup.A_POS, BloodGroup.A_NEG, BloodGroup.O_POS, BloodGroup.O_NEG));
        table.put(BloodGroup.B_NEG, EnumSet.of(BloodGroup.B_NEG, BloodGroup.O_NEG));
        table.put(BloodGroup.B_POS, EnumSet.of(BloodGroup.B_POS, BloodGroup.B_NEG, BloodGroup.O_POS, BloodGroup.O_NEG));
        table.put(BloodGroup.AB_NEG, EnumSet.of(BloodGroup.AB_NEG, BloodGroup.A_NEG, BloodGroup.B_NEG, BloodGroup.O_NEG));
        table.put(BloodGroup.AB_POS, EnumSet.allOf(BloodGroup.class));
        for (BloodGroup patient : BloodGroup.values()) {
            for (BloodGroup donor : BloodGroup.values()) {
                boolean expected = table.get(patient).contains(donor);
                BloodUnit u = unit("T", donor, ComponentType.RED_CELLS, 10, UnitStatus.AVAILABLE);
                check(u.isCompatible(patient) == expected, "red cells " + donor + " -> " + patient);
            }
        }
    }

    private static void plasmaRule() {
        for (BloodGroup patient : BloodGroup.values()) {
            check(unit("P", BloodGroup.AB_POS, ComponentType.PLASMA, 10, UnitStatus.AVAILABLE).isCompatible(patient),
                    "AB plasma can be given to every group (" + patient + ")");
        }
        check(!unit("P", BloodGroup.O_POS, ComponentType.PLASMA, 10, UnitStatus.AVAILABLE).isCompatible(BloodGroup.A_POS),
                "O plasma must not go to an A patient");
        check(unit("P", BloodGroup.A_NEG, ComponentType.PLASMA, 10, UnitStatus.AVAILABLE).isCompatible(BloodGroup.O_POS),
                "A plasma can go to an O patient");
    }

    private static void screeningRules() {
        SystemConfig cfg = new SystemConfig();
        check(new HealthScreening(70, 14, "120/80", 36.6).evaluate(cfg), "normal values pass");
        check(!new HealthScreening(49, 14, "120/80", 36.6).evaluate(cfg), "weight under 50 kg fails");
        check(!new HealthScreening(70, 12.4, "120/80", 36.6).evaluate(cfg), "hemoglobin under 12.5 fails");
        check(new HealthScreening(70, 12.5, "120/80", 36.6).evaluate(cfg), "hemoglobin exactly 12.5 passes");
        check(!new HealthScreening(70, 14, "abc", 36.6).evaluate(cfg), "bad blood pressure text fails");
        HealthScreening f = new HealthScreening(40, 10, "120/80", 36.6);
        f.evaluate(cfg);
        check(f.getDeferralReason().contains("weight") && f.getDeferralReason().contains("hemoglobin"),
                "deferral reason lists every problem");
    }

    private static void flowRules() {
        AppContext ctx = new AppContext();
        ctx.notifications.setEchoToConsole(false);
        DemoData data = DemoData.seed(ctx);
        BloodBank bank = data.bank;
        Donor donor = data.donors.get(0);
        LocalDate today = LocalDate.now();

        HealthScreening bad = ctx.donationController.screenDonor("s", donor, 80, 10, "120/80", 36.6);
        check(throwsIllegalState(() -> ctx.donationController.recordDonation("s", donor, bank, bad, 450,
                Arrays.asList(ComponentType.RED_CELLS), null, null)), "failed screening blocks donation");
        check(ctx.donations.getDeferrals(donor.getDonorId()).size() == 1, "deferral stored");

        HealthScreening good = ctx.donationController.screenDonor("s", donor, 80, 14, "120/80", 36.6);
        Donation d = ctx.donationController.recordDonation("s", donor, bank, good, 450,
                Arrays.asList(ComponentType.RED_CELLS, ComponentType.PLATELETS, ComponentType.PLASMA), null, null);
        check(d.getUnits().size() == 3, "one unit per component");
        check(d.getUnits().stream().allMatch(u -> u.getStatus() == UnitStatus.QUARANTINED), "new units are QUARANTINED");
        Map<ComponentType, Integer> days = new EnumMap<>(ComponentType.class);
        for (BloodUnit u : d.getUnits()) {
            days.put(u.getComponent(), (int) java.time.temporal.ChronoUnit.DAYS.between(u.getCollectionDate(), u.getExpiryDate()));
        }
        check(days.get(ComponentType.RED_CELLS) == 42, "red cells shelf life 42 days");
        check(days.get(ComponentType.PLATELETS) == 5, "platelets shelf life 5 days");
        check(days.get(ComponentType.PLASMA) == 365, "plasma shelf life 1 year");
        check(new HashSet<>(codes(d.getUnits())).size() == 3, "unit codes are unique");
        check(donor.getLastDonationDate().equals(today), "last donation date updated (FR-22)");
        check(bank.getAvailableUnits(today).stream().noneMatch(u -> d.getUnits().contains(u)),
                "quarantined units are not in available stock");

        HealthScreening again = ctx.donationController.screenDonor("s", donor, 80, 14, "120/80", 36.6);
        check(throwsIllegalState(() -> ctx.donationController.recordDonation("s", donor, bank, again, 450,
                Arrays.asList(ComponentType.RED_CELLS), null, null)), "second donation within 90 days is refused");

        ctx.donationController.recordTestResult("s", d.getDonationId(), "negative", true);
        check(d.getUnits().stream().allMatch(u -> u.getStatus() == UnitStatus.AVAILABLE), "safe result -> AVAILABLE");
        check(throwsIllegalState(() -> ctx.donationController.recordTestResult("s", d.getDonationId(), "again", true)),
                "test results can only be entered once");

        Donor unknown = data.donors.get(2);
        HealthScreening g2 = ctx.donationController.screenDonor("s", unknown, 75, 14, "120/80", 36.6);
        check(throwsIllegalState(() -> ctx.donationController.recordDonation("s", unknown, bank, g2, 450,
                Arrays.asList(ComponentType.RED_CELLS), null, null)), "unknown blood group must be entered by staff");
        Donation d2 = ctx.donationController.recordDonation("s", unknown, bank, g2, 450,
                Arrays.asList(ComponentType.RED_CELLS), BloodGroup.A_NEG, null);
        ctx.donationController.recordTestResult("s", d2.getDonationId(), "positive", false);
        check(d2.getUnits().get(0).getStatus() == UnitStatus.DISCARDED, "unsafe result -> DISCARDED");
        check(throwsIllegalState(() -> d2.getUnits().get(0).updateStatus(UnitStatus.AVAILABLE)),
                "a discarded unit can never come back");

        check(!ctx.audit.getEntries().isEmpty(), "audit log has entries");
    }

    private static void stockRules() {
        AppContext ctx = new AppContext();
        ctx.notifications.setEchoToConsole(false);
        DemoData data = DemoData.seed(ctx);
        BloodBank bank = data.bank;
        LocalDate today = LocalDate.now();

        check(bank.getLowStockGroups(5, today).equals(Collections.singletonList(BloodGroup.O_NEG)), "only O- is low in the demo data");

        List<BloodUnit> expiredBefore = new ArrayList<>();
        for (BloodUnit u : bank.getAllUnits()) if (u.isExpired(today)) expiredBefore.add(u);
        check(expiredBefore.size() == 1, "demo data has one expired unit");
        check(!bank.getAvailableUnits(today).contains(expiredBefore.get(0)), "expired unit never counts as available (NFR-17)");
        BloodUnit exp = expiredBefore.get(0);
        check(ctx.inventoryController.findCompatibleUnits(bank, BloodGroup.AB_POS, ComponentType.PLATELETS)
                .stream().noneMatch(u -> u == exp), "expired unit is never suggested");
        ctx.inventoryController.runExpiryCheck("system", bank);
        check(exp.getStatus() == UnitStatus.EXPIRED, "expiry check marks the unit EXPIRED (FR-25)");

        List<BloodUnit> found = ctx.inventoryController.findCompatibleUnits(bank, BloodGroup.A_NEG, ComponentType.RED_CELLS);
        boolean sorted = true;
        for (int i = 1; i < found.size(); i++) {
            if (found.get(i).getExpiryDate().isBefore(found.get(i - 1).getExpiryDate())) sorted = false;
        }
        check(!found.isEmpty() && sorted, "suggestions sorted earliest expiry first (BR-04)");
        check(found.stream().allMatch(u -> u.getBloodGroup() == BloodGroup.A_NEG || u.getBloodGroup() == BloodGroup.O_NEG),
                "A- patient only gets A- or O- red cells");

        String code = found.get(0).getUnitCode();
        ctx.inventoryController.reserveUnit("sara", code, 1);
        check(throwsIllegalState(() -> ctx.inventoryController.reserveUnit("sara", code, 2)), "one unit, one request (NFR-16)");
        check(throwsIllegalState(() -> ctx.inventoryController.changeStatus("kareem", code, UnitStatus.AVAILABLE, "x")),
                "reserved unit cannot be set AVAILABLE by hand (UC-23 4b)");
        check(throwsIllegalState(() -> ctx.inventoryController.changeStatus("kareem", code, UnitStatus.USED, "x")),
                "RESERVED -> USED is not allowed");
        ctx.inventoryController.releaseUnit("sara", code);
        check(ctx.inventoryController.findUnit(code).getStatus() == UnitStatus.AVAILABLE, "release returns unit to stock");
        ctx.inventoryController.reserveUnit("sara", code, 3);
        ctx.inventoryController.markDispatched("sara", code);
        ctx.inventoryController.markUsed("sara", code);
        check(ctx.inventoryController.findUnit(code).getStatus() == UnitStatus.USED, "RESERVED -> DISPATCHED -> USED");

        check(throwsIllegalState(() -> ctx.inventoryController.discardUnit("kareem", found.get(1).getUnitCode(), " ")),
                "discard needs a reason");
        ctx.inventoryController.discardUnit("kareem", found.get(1).getUnitCode(), "bag damaged");
        check(found.get(1).getStatus() == UnitStatus.DISCARDED, "discard with reason works");

        // every pair (from, to) must agree with UnitStatus.next()
        for (UnitStatus from : UnitStatus.values()) {
            for (UnitStatus to : UnitStatus.values()) {
                check(from.canMoveTo(to) == from.next().contains(to), "transition table is consistent " + from + "->" + to);
            }
        }
        check(UnitStatus.USED.isFinal() && UnitStatus.DISCARDED.isFinal() && UnitStatus.EXPIRED.isFinal(), "final states");
    }

    private static List<String> codes(List<BloodUnit> units) {
        List<String> c = new ArrayList<>();
        for (BloodUnit u : units) c.add(u.getUnitCode());
        return c;
    }

    private static BloodUnit unit(String code, BloodGroup g, ComponentType c, int daysLeft, UnitStatus s) {
        LocalDate today = LocalDate.now();
        return new BloodUnit(code, g, c, today.minusDays(1), today.plusDays(daysLeft), s, 1, 0);
    }
}
