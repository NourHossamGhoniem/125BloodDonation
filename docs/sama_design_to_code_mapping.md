# Design-to-Code Mapping - Donor Services

**Owner:** Sama
**Scope:** donor accounts, eligibility, appointments, donation drives, donor history and search, emergency alert answers.

## 1. Design → code

| Design element | Code (`src/com/bloodbank/...`) | Notes |
|---|---|---|
| `Donor` (class diagram) | `model/Donor.java` | extends Nour's `User`; dates use `java.time.LocalDate`; `bloodGroup == null` means "Unknown" |
| `Donor.checkEligibility()` / `getNextEligibleDate()` (UC-06, FR-07, FR-08) | `Donor.checkEligibility()`, `evaluateEligibility(date)`, `getNextEligibleDate()` | rules read from `SystemConfig` keys `donor.minAge`, `donor.maxAge`, `donor.minWeightKg`, `donor.daysBetweenDonations`; returns `EligibilityResult` (reason + next date) |
| `Donor.bookAppointment()`, `cancelAppointment()`, `viewHistory()` | `AppointmentController.book/cancel/reschedule`, `DonorController.viewHistory` | moved to controllers in the refined diagram: entities keep data and rules, controllers hold the use-case flow |
| `Donor.respondToAlert(accept)` (UC-11, FR-15) | `Donor.respondToAlert` → `DonorController.respondToAlert` | re-checks eligibility, books an urgent appointment, tells Sara's module through `AlertResponseListener` |
| `Appointment` (UC-07, UC-08) | `model/Appointment.java` | `cancel()`, `reschedule()`, `markAttendance()` |
| State diagram `Appointment` | `Appointment.requireBooked()` | BOOKED → COMPLETED / CANCELLED / NO_SHOW; nothing leaves a final state |
| `DonationDrive.addSlot()` (UC-19) | `model/DonationDrive.java` | added `city`, `bloodBank`, list of `TimeSlot` |
| *(new)* `TimeSlot`, `EligibilityResult` | `model/TimeSlot.java`, `model/EligibilityResult.java` | |
| `DonorController` *(new)* | `controller/DonorController.java` | register (validation, duplicates), profile, availability, eligibility, history, search, alert answer |
| `AppointmentController` *(new)* | `controller/AppointmentController.java` | slots, drives, booking rules, cancel cutoff, reminders, attendance |
| `DonorRepository`, `AppointmentRepository` *(new)* | `repository/*.java` | implement `Repository<T, ID>`; data lives in `DataStore` lists |
| Business rule: one active appointment per donor | `AppointmentController.book()` | |
| Business rule: cancel/reschedule only before a cutoff (FR-10) | `AppointmentController.requireBeforeCutoff()` | `SystemConfig` key `appointment.cancelHoursBefore` |
| FR-11 reminder one day before | `AppointmentController.sendDueReminders()`, `startReminderScheduler()` | via `NotificationService.notifyUser()` |

## 2. Requirements → code

| ID | Where |
|---|---|
| FR-01 | `DonorRegistrationPanel` → `DonorController.register()` (validates fields, rejects duplicate email/phone, allows blood group "Unknown", stores the password hashed) |
| FR-07 / FR-08 | `EligibilityPanel` → `DonorController.checkEligibility()` |
| FR-09 / FR-10 | `BookAppointmentPanel` → `AppointmentController.book/cancel/reschedule` |
| FR-12 | `DonationHistoryPanel` → `DonorController.viewHistory()` |
| FR-13 | `FindDrivesPanel` → `DonorController.findBloodBanksByCity()`, `findDrivesByCity()` |
| FR-14 | `DonorProfilePanel` checkbox → `DonorController.setAvailability()` |
| FR-15 / FR-36 (donor side) | `AlertResponsePanel` → `DonorController.respondToAlert()` |
| NFR-18 | donor actions call `DataStore.addLog()` |

## 3. Diagrams

| Diagram | File |
|---|---|
| Sequence: Book Appointment | `diagrams/seq_book_appointment.png` |
| State: Appointment | `diagrams/state_appointment.png` |
| Class diagram, donor part | `diagrams/class_diagram_sama_part.png` (merge into the team's refined class diagram) |

## 4. Changes from Phase 1

- Controllers and repositories added (`DonorController`, `AppointmentController`, `DonorRepository`, `AppointmentRepository`).
- New classes `TimeSlot` and `EligibilityResult`; `DonationDrive` got `city`, `bloodBank` and slots.
- `Appointment` got `urgent`, `reminderSent` and a link to an optional drive.
- Booking and cancelling methods moved from `Donor` to the controllers.
- Donation history is filled through a small hook (`DonorController.setHistoryProvider`) so the donor module does not depend on how the donation module stores its data.
