package bloodbank.demo;

import bloodbank.integration.Donor;
import bloodbank.model.BloodBank;
import bloodbank.model.BloodUnit;
import bloodbank.shared.BloodGroup;
import bloodbank.shared.ComponentType;
import bloodbank.shared.UnitStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Sample data so the demo starts with stock, low stock, expiring units and one already-expired unit. */
public class DemoData {
    public final BloodBank bank;
    public final List<Donor> donors = new ArrayList<>();

    private DemoData(BloodBank bank) {
        this.bank = bank;
    }

    public static DemoData seed(AppContext ctx) {
        LocalDate today = LocalDate.now();
        BloodBank bank = new BloodBank(1, "Cairo Central Blood Bank", "12 Tahrir St", "Cairo", "02-1234567", "08:00-20:00");
        ctx.banks.save(bank);
        DemoData data = new DemoData(bank);

        // red cells: O- is LOW on purpose (2 units, minimum is 5)
        int[] counts = {8, 6, 7, 5, 6, 5, 9, 2}; // same order as BloodGroup.values()
        BloodGroup[] groups = BloodGroup.values();
        for (int g = 0; g < groups.length; g++) {
            for (int i = 0; i < counts[g]; i++) {
                int daysLeft = 3 + i * 4 + g; // different expiry dates, some expiring soon
                addUnit(ctx, bank, groups[g], ComponentType.RED_CELLS, today.minusDays(42 - daysLeft),
                        today.plusDays(daysLeft), UnitStatus.AVAILABLE);
            }
        }
        // platelets expiring in 2 days, plasma, one quarantined and one already expired unit
        addUnit(ctx, bank, BloodGroup.A_POS, ComponentType.PLATELETS, today.minusDays(3), today.plusDays(2), UnitStatus.AVAILABLE);
        addUnit(ctx, bank, BloodGroup.AB_POS, ComponentType.PLASMA, today.minusDays(20), today.plusDays(345), UnitStatus.AVAILABLE);
        addUnit(ctx, bank, BloodGroup.B_POS, ComponentType.RED_CELLS, today.minusDays(1), today.plusDays(41), UnitStatus.QUARANTINED);
        addUnit(ctx, bank, BloodGroup.O_POS, ComponentType.PLATELETS, today.minusDays(7), today.minusDays(2), UnitStatus.AVAILABLE);

        data.donors.add(new Donor(1, "Ahmed Ali", BloodGroup.O_NEG, null));
        data.donors.add(new Donor(2, "Mona Samir", BloodGroup.A_POS, today.minusDays(30)));  // not eligible yet
        data.donors.add(new Donor(3, "Youssef Hany", null, today.minusDays(200)));           // blood group unknown
        return data;
    }

    private static void addUnit(AppContext ctx, BloodBank bank, BloodGroup g, ComponentType c,
                                LocalDate collected, LocalDate expiry, UnitStatus status) {
        BloodUnit u = new BloodUnit(ctx.units.nextUnitCode(bank.getBankId(), collected), g, c,
                collected, expiry, status, bank.getBankId(), 0);
        ctx.units.save(u);
        bank.addUnit(u);
    }
}
