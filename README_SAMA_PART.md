# Sama's part - Donor Services (what was added)

New or filled files (all marked "Owner: Sama"):
- `model/`: Donor, Appointment, DonationDrive, TimeSlot, EligibilityResult
- `controller/`: DonorController, AppointmentController, AlertResponseListener
- `repository/`: DonorRepository, AppointmentRepository, DonorDemoData
- `ui/donor/`: DonorRegistrationPanel, DonorProfilePanel, EligibilityPanel, BookAppointmentPanel, DonationHistoryPanel, FindDrivesPanel, AlertResponsePanel, FormUtil
- `docs/`: sama_design_to_code_mapping.md, diagrams/seq_book_appointment, state_appointment, class_diagram_sama_part
- `tests/DonorModuleTest.java` (optional checks, see below)

No file of a teammate was changed. The dashboard menu works as is (it calls my panels with no arguments and they use the logged-in donor).

## One-line hooks for teammates
| Who | Line | Why |
|---|---|---|
| Nour (`Main`) | `DonorDemoData.seed();` after `seedDemoData()` | demo donation drives |
| Nour (`Main`) | `AppointmentController.getInstance().startReminderScheduler();` | appointment reminders (FR-11) |
| Nour (`LoginScreen`) | `DonorRegistrationPanel.showDialog(this);` in a "Register as donor" button | donors register themselves (UC-05) |
| Kareem | `DonorController.getInstance().setHistoryProvider(donor -> ...)` returning `new DonorController.HistoryEntry(date, bankName, units)` rows | donation history screen |
| Kareem (after a donation) | `donor.setLastDonationDate(date);` and `AppointmentController.getInstance().markCompleted(appointmentId);` | eligibility and appointment status |
| Sara | implement `AlertResponseListener` and call `DonorController.getInstance().setAlertResponseListener(...)` | donor sees and answers alerts |

## Run my checks
```
javac -d out $(find src -name "*.java") tests/DonorModuleTest.java
java -Djava.awt.headless=true -cp out DonorModuleTest
```
