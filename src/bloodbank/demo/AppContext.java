package bloodbank.demo;

import bloodbank.controller.DonationController;
import bloodbank.controller.InventoryController;
import bloodbank.integration.AppointmentHook;
import bloodbank.integration.AuditLog;
import bloodbank.integration.NotificationService;
import bloodbank.repo.BloodBankRepository;
import bloodbank.repo.BloodUnitRepository;
import bloodbank.repo.DonationRepository;
import bloodbank.shared.SystemConfig;

/**
 * Wires Kareem's module together (repositories -> controllers). Nour's Main will do the same
 * wiring for the whole system, using the same constructors.
 */
public class AppContext {
    public final SystemConfig config = new SystemConfig();
    public final AuditLog audit = new AuditLog();
    public final NotificationService notifications = new NotificationService();
    public final BloodBankRepository banks = new BloodBankRepository();
    public final BloodUnitRepository units = new BloodUnitRepository();
    public final DonationRepository donations = new DonationRepository();
    public final DonationController donationController;
    public final InventoryController inventoryController;

    public AppContext(AppointmentHook appointmentHook) {
        donationController = new DonationController(donations, units, banks, config, audit, notifications, appointmentHook);
        inventoryController = new InventoryController(units, banks, config, audit, notifications);
    }

    public AppContext() {
        this(null);
    }
}
