# Sara's module - what my code expects from teammates

My code compiles against these names (all from the Phase 1 class diagram).
If yours differ, change YOUR side or tell me - it is a one-line fix.

**Nour**
- `User(int userId, String name, String email, String phone, String password)` constructor (protected/public)
- `Hospital`: `getHospitalId()`, `getName()`, `isVerified()`
- Wiring: `Notifier n = (audience, msg) -> notificationService.send(...)`
  (audiences: `BANK_STAFF:<bankId>`, `HOSPITAL:<hospitalId>`, `DONOR:<userId>`)
- `HospitalRegisterPanel.RegistrationHandler` -> create Hospital as PENDING_VERIFICATION

**Kareem**
- `BloodUnit`: `getUnitCode()`, `getBloodGroup()`, `getComponent()`, `getExpiryDate()` (**LocalDate**),
  `getStatus()`, `setStatus(UnitStatus)`, `isExpired()`, `isCompatible(BloodGroup patientGroup)`
- `BloodBank`: `getBankId()`, `getName()`, `getAddress()` (address contains the city), `getAvailableUnits()`

**Sama**
- `Donor`: `getUserId()`, `isAvailable()`, `checkEligibility()`, `getCity()`, `getBloodGroup()`
- Optional: `alertController.setUrgentBooker((donor, request) -> ...)` books the urgent appointment.
- Donor's alert screen calls `alertController.respond(alert, donor, true/false)`.

**Enums** (plain constants, same as class diagram): BloodGroup, ComponentType, UnitStatus, RequestStatus, UrgencyLevel.
