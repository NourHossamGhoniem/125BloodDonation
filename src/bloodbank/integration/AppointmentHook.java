package bloodbank.integration;

/**
 * Contract with Sama (UC-21 step 6): after a donation is recorded, the appointment
 * must be marked COMPLETED. Sama's AppointmentController implements this interface
 * and passes itself to Kareem's DonationController. Walk-in donors have no appointment (pass null).
 */
public interface AppointmentHook {
    void markCompleted(int appointmentId);
}
