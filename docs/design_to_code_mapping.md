# Design-to-Code Mapping

**Owner:** Nour
**Scope:** Accounts and access, administration, notifications, audit log, data store and the UI shell.

This document shows where each part of our Phase 1 design is implemented in the Java code: the requirements (FR / NFR / BR), the use cases, the domain model and class diagram, and the Phase 2 diagrams `seq_verify_hospital` and `state_hospital`. It also lists what we changed while refining the design.

## 1. Requirements → code

### Functional requirements

| ID | Requirement (short) | Where in the code |
|---|---|---|
| FR-02 | Hospital stays inactive until verified | `Hospital` starts as `PENDING_VERIFICATION`; `AuthService.login()` refuses staff of a hospital that is not verified |
| FR-03 | Log in / log out | `AuthService.login()`, `AuthService.logout()`, `LoginScreen`, *Logout* button in `DashboardShell` |
| FR-04 | Reset forgotten password by email | `AuthService.requestPasswordReset()` sends a 6-digit code (valid 15 min) with `NotificationService.sendEmail()`; `AuthService.resetPassword()`; *Forgot password?* on `LoginScreen` |
| FR-05 | View / edit own profile | *My Account* dialog in `DashboardShell` → `AuthService.updateProfile()`, `AuthService.changePassword()` |
| FR-06 | Restrict pages by role | `DashboardShell.buildMenu()` adds only the screens of the logged-in role |
| FR-39 / FR-40 | In-app notifications, SMS / email | `NotificationService.notifyUser()` (SMS + in-app copy), `sendEmail()`; *Notifications* button in `DashboardShell` |
| FR-41 | Verify or reject hospitals | `VerifyHospitalsPanel` → `AdminController.verifyHospital()` / `rejectHospital()` → `Hospital.verify()` / `reject()` |
| FR-42 | Create, edit, deactivate, reactivate accounts | `ManageUsersPanel` → `AdminController.createAccount()` (blood bank staff or admin), `editAccount()`, `setUserActive()`, `unlockUser()` |
| FR-43 | Add and edit blood banks | `ManageBloodBanksPanel` → `AdminController.addBloodBank()`, `updateBloodBank()`, `removeBloodBank()` |
| FR-44 | Configure system rules | `SystemConfigPanel` → `AdminController.updateConfig()` → `SystemConfig.set()` (validated) |
| FR-45 | Reports for a date range, export | `ReportsPanel` → `AdminController.generateReport()` → `Report`; export with `Report.toCsv()` |
| FR-46 | Audit log the admin can view | `DataStore.addLog()` is called on every important action; `AuditLogPanel` shows and filters it |

### Non-functional requirements

| ID | Requirement (short) | Where in the code |
|---|---|---|
| NFR-06 | SMS retried, in-app copy always kept | `NotificationService.notifyUser()`: up to `sms.maxAttempts` (3) tries, every message is saved and visible under *Notifications* |
| NFR-07 | Passwords stored hashed | `AuthService.hashPassword()` / `checkPassword()`: random salt + SHA-256, stored as `salt:hash` |
| NFR-10 | Lock 15 min after 5 failed logins | `AuthService.login()` sets `User.lockedUntil = now + auth.lockMinutes`; lock ends by itself, or the admin unlocks early |
| NFR-11 | Auto logout after 30 min | `DashboardShell`: an AWT listener calls `AuthService.touch()` on every mouse/key event; a Swing `Timer` checks `isSessionExpired()` every 30 s |
| NFR-18 | Changes traceable in audit log | `DataStore.addLog()` is shared by all modules |
| NFR-19 | Separate modules | Packages `model`, `repository`, `service`, `controller`, `ui` and one controller per module |
| NFR-20 | Rules configurable without code changes | All limits live in `SystemConfig` (read by every module) |
| NFR-21 | New blood bank / hospital needs no code change | Blood banks are added from `ManageBloodBanksPanel`; hospitals are data in `DataStore` |

### Business rules

| ID | Where |
|---|---|
| BR-01 | `SystemConfig` defaults: `donor.minAge` 18, `donor.maxAge` 60, `donor.minWeightKg` 50, `donor.daysBetweenDonations` 90, `donor.minHemoglobin` 12.5 |
| BR-02 | `SystemConfig` defaults: `unit.expiryDays.RED_CELLS` 42, `PLATELETS` 5, `PLASMA` 365 |
| BR-06 | `AuthService.login()` blocks staff of a non-verified hospital |

## 2. Use cases → code

| Use case | Screen | Logic |
|---|---|---|
| UC-01 Log In | `LoginScreen` | `AuthService.login()` |
| UC-02 Reset Password | `LoginScreen` (*Forgot password?*) | `AuthService.requestPasswordReset()`, `resetPassword()` |
| UC-03 Manage Profile | `DashboardShell` (*My Account*) | `AuthService.updateProfile()`, `changePassword()` |
| UC-04 Receive Notification | `DashboardShell` (*Notifications*) | `NotificationService` |
| UC-31 Generate Reports | `ReportsPanel` | `AdminController.generateReport()` |
| UC-32 Verify Hospital Registration | `VerifyHospitalsPanel` | `AdminController.verifyHospital()` / `rejectHospital()` |
| UC-33 Manage User Accounts | `ManageUsersPanel` | `AdminController` (users section) |
| UC-34 Manage Blood Banks | `ManageBloodBanksPanel` | `AdminController` (blood banks section) |
| UC-35 Configure System Rules | `SystemConfigPanel` | `AdminController.updateConfig()` |
| UC-36 View Audit Log | `AuditLogPanel` | `AdminController.searchAuditLogs()` |

## 3. Classes (class diagram → Java)

| Class in diagram | Java file | Notes |
|---|---|---|
| `User` (abstract) | `model/User.java` | Abstract, protected attributes as in the diagram. `password` is stored as `passwordHash`. Added `role`, `failedAttempts`, `lockedUntil`. |
| `Administrator` | `model/Administrator.java` | Subclass of `User`. Its operations are in `AdminController` (R2). |
| `BloodBankStaff` (with Kareem) | `model/BloodBankStaff.java` | `position` as in the diagram; added `bloodBank` for "BloodBank employs BloodBankStaff". |
| `Hospital` | `model/Hospital.java` | `licenseNo` → `licenseNumber`; `isVerified` replaced by `status : HospitalStatus` (R1). `getStaff()` as in the diagram. |
| `Notification` | `model/Notification.java` | `channel : String` → `NotificationChannel` enum; added `smsAttempts`. |
| `BloodBank` (shared) | `model/BloodBank.java` | Nour added the attributes from the diagram; stock methods are Kareem's. |
| *(new)* `AuditLog` | `model/AuditLog.java` | Needed for FR-46. |
| *(new)* `SystemConfig` | `model/SystemConfig.java` | Needed for FR-44 / NFR-20. |
| *(new)* `Report` | `model/Report.java` | Return type of `generateReport()` in the diagram; now a real class. |
| *(new)* `HospitalStatus`, `UserRole`, `NotificationChannel` | `enums/` | Same reason we used enums in Phase 1: consistent values. |
| *(new, Phase 2)* `AuthService`, `NotificationService` | `service/` | Shared services (R3). |
| *(new, Phase 2)* `AdminController` | `controller/` | Phase 1 said: "Controller and database classes will be added in the next phase." |
| *(new, Phase 2)* `Repository<T, ID>`, `DataStore` | `repository/` | The "database" classes, kept in memory for the prototype. |

## 4. Operations (class diagram → Java)

| Operation in diagram | Implemented in |
|---|---|
| `User.login()` / `logout()` | `AuthService.login()` / `logout()` (R3) |
| `User.updateProfile()` | `User.updateProfile(name, phone)`, called by `AuthService.updateProfile()` |
| `User.resetPassword()` | `AuthService.requestPasswordReset()` + `resetPassword()` |
| `Administrator.verifyHospital()` | `AdminController.verifyHospital()` / `rejectHospital()` |
| `Administrator.manageUsers()` | `AdminController.createAccount()`, `editAccount()`, `setUserActive()`, `unlockUser()` |
| `Administrator.configureRules()` | `AdminController.updateConfig()` |
| `Administrator.generateReport(): Report` | `AdminController.generateReport()` |
| `Hospital.getStaff()` | `Hospital.getStaff()` |
| `Notification.send()` | `NotificationService.notifyUser()` / `sendEmail()` |

## 5. Sequence diagram → code (`seq_verify_hospital`)

| Message in diagram | Code |
|---|---|
| open screen → `getHospitals(PENDING_VERIFICATION)` | `VerifyHospitalsPanel.refresh()` → `AdminController.getHospitals()` |
| `verifyHospital(h)` | `VerifyHospitalsPanel.verifySelected()` → `AdminController.verifyHospital()` |
| `rejectHospital(h, reason)` | `VerifyHospitalsPanel.rejectSelected()` → `AdminController.rejectHospital()` |
| `h.verify()` / `h.reject(reason)` | `Hospital.verify()` / `Hospital.reject()` |
| `addLog(...)` | `DataStore.addLog()` |
| `notifyUser(staff, msg)` with retry loop | `NotificationService.notifyUser()` |

## 6. State diagram → code (`state_hospital`)

| Transition | Method | Guard in code |
|---|---|---|
| `[*] → PENDING_VERIFICATION` | `new Hospital(...)` | — |
| `PENDING_VERIFICATION → VERIFIED` | `Hospital.verify()` | `IllegalStateException` if not pending |
| `PENDING_VERIFICATION → REJECTED` | `Hospital.reject(reason)` | not pending → exception; empty reason → refused in `AdminController` |
| `REJECTED → PENDING_VERIFICATION` | `Hospital.resubmit()` | `IllegalStateException` if not rejected |

How the state affects the rest of the system: `AuthService.login()` only lets hospital staff in when their hospital is `VERIFIED` (BR-06).

## 7. Refinements made while coding

- **R1. `isVerified` became `HospitalStatus`.** A boolean can't tell *waiting* from *rejected*, and UC-32 and our state diagram have three states.
- **R2. Administrator operations moved to `AdminController`.** The UI calls the controller, so every change goes through one place that validates it and writes the audit log.
- **R3. `login`/`logout`/`resetPassword` moved from `User` to `AuthService`, and `Notification.send()` to `NotificationService`.** Lockout, session timeout, reset codes and SMS retry need shared state and rules that don't belong to a single object.
- **R4. Added `AuditLog`, `SystemConfig`, `Report`** to give FR-44, FR-45 and FR-46 a clear place in the model.
- **R5. Layers.** `ui` → `controller` / `service` → `repository` → `model`. Screens contain no business rules.

## 8. Simplifications for the prototype (honest list)

| Design / requirement | In the prototype |
|---|---|
| NFR-07 suggests bcrypt | Salted SHA-256 from the Java standard library (no extra library needed) |
| SMS / email gateway (external actor) | Simulated: messages are printed to the console; SMS failures are simulated with `sms.failRate` and invalid phone numbers |
| FR-45 export as PDF or CSV | CSV export |
| FR-45 stock / requests / expired units reports | *Blood Stock*, *Blood Requests* and *Expired and Discarded Units* reports in `AdminController.generateReport`, next to the overview, user, hospital, audit and notification reports |
| Database with daily backup (NFR-05) | In-memory `DataStore` with demo data |
| Web app, HTTPS, Arabic/English (NFR-08, 13, 14) | Desktop Java Swing app, English only |
