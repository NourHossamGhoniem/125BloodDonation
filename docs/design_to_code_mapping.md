# Design-to-Code Mapping

**Owner:** Nour
**Scope:** Administration, authentication, notifications, audit, data store and the UI shell.

This document shows where each element of our UML design (class diagram `classA`, sequence diagram `seq_verify_hospital`, state diagram `state_hospital`) is implemented in the Java code, and what we changed while refining the design.

## 1. Classes

| UML class | Java file | Notes |
|---|---|---|
| `User` (abstract) | `model/User.java` | Abstract base class. `passwordHash`, `isActive` as in the diagram; added `role`, `failedAttempts`, `locked` for the lockout rule. |
| `Administrator` | `model/Administrator.java` | Subclass of `User` with role `ADMIN`. |
| `Hospital` | `model/Hospital.java` | `isVerified : boolean` replaced by `status : HospitalStatus` (see refinement R1). |
| `Notification` | `model/Notification.java` | `channel : String` became `NotificationChannel` enum; added `smsAttempts`. |
| *(new)* `AuditLog` | `model/AuditLog.java` | Records actor, action, details and time for every important action. |
| *(new)* `SystemConfig` | `model/SystemConfig.java` | Business rules as key/value pairs with validation. Read by Sama and Kareem. |
| *(new)* `Report` | `model/Report.java` | Result of `generateReport()`. |
| *(new)* `HospitalStatus` | `enums/HospitalStatus.java` | `PENDING_VERIFICATION`, `VERIFIED`, `REJECTED`. |
| *(new)* `UserRole` | `enums/UserRole.java` | Drives the role-based menu. |
| *(new)* `NotificationChannel` | `enums/NotificationChannel.java` | `SMS`, `EMAIL`, `IN_APP`. |

## 2. Operations

| UML operation | Implemented in | Notes |
|---|---|---|
| `User.login(email, password)` | `AuthService.login()` | Moved to a service (R2). Checks hash, lockout, active flag and hospital verification. |
| `User.logout()` | `AuthService.logout()` | Also logs `LOGOUT` or `SESSION_TIMEOUT`. |
| `User.updateProfile(data)` | `User.updateProfile(name, phone)` | Simplified parameters. |
| `User.resetPassword(email)` | `AdminController.unlockUser()` | The admin unlocks locked accounts instead of a self-service email reset (no email server in the prototype). |
| `Administrator.verifyHospital(h)` | `AdminController.verifyHospital()` / `rejectHospital()` | Calls `Hospital.verify()` / `reject()`, writes the audit log, notifies hospital staff. |
| `Administrator.manageUser(user, action)` | `AdminController.setUserActive()`, `unlockUser()`, `searchUsers()` | One method per action instead of a string `action` parameter. |
| `Administrator.configureRule(key, value)` | `AdminController.updateConfig()` → `SystemConfig.set()` | Validates the value before saving. |
| `Administrator.generateReport(type, from, to)` | `AdminController.generateReport()` | 4 report types: users, hospitals, audit activity, notification delivery. |
| `Hospital.getStaff()` | `Hospital.getStaff()` | Same. |
| `Notification.send()` | `NotificationService.notifyUser()` | Sending logic (retry and fallback) belongs in a service (R3). |

## 3. Sequence diagram → code (`seq_verify_hospital`)

| Message in diagram | Code |
|---|---|
| open screen → `getHospitals(PENDING_VERIFICATION)` | `VerifyHospitalsPanel.refresh()` → `AdminController.getHospitals()` |
| `verifyHospital(h)` | `VerifyHospitalsPanel.verifySelected()` → `AdminController.verifyHospital()` |
| `h.verify()` | `Hospital.verify()` |
| `addLog(...)` | `DataStore.addLog()` |
| `notifyUser(staff, msg)` with retry loop | `NotificationService.notifyUser()` (loop of `trySendSms()`, max `sms.maxAttempts` = 3) |

## 4. State diagram → code (`state_hospital`)

| Transition | Method | Guard in code |
|---|---|---|
| `[*] → PENDING_VERIFICATION` | `new Hospital(...)` | — |
| `PENDING_VERIFICATION → VERIFIED` | `Hospital.verify()` | throws `IllegalStateException` if not pending |
| `PENDING_VERIFICATION → REJECTED` | `Hospital.reject(reason)` | not pending → exception; empty reason → rejected in `AdminController` |
| `REJECTED → PENDING_VERIFICATION` | `Hospital.resubmit()` | throws if not rejected |

The effect of the state on the rest of the system is in `AuthService.login()`: hospital staff of a hospital that is not `VERIFIED` cannot log in.

## 5. Non-functional requirements → code

| Requirement | Where |
|---|---|
| Passwords stored hashed | `AuthService.hashPassword()` / `checkPassword()`: salted SHA-256, format `salt:hash` |
| Lock account after 5 failed logins | `AuthService.login()`, limit from `auth.maxFailedAttempts`; unlock in `ManageUsersPanel` |
| Auto logout after 30 min inactivity | `DashboardShell`: AWT event listener calls `AuthService.touch()`, Swing `Timer` checks `isSessionExpired()` every 30 s |
| SMS retried 3 times, then in-app | `NotificationService.notifyUser()`; in-app messages shown by the *Notifications* button in `DashboardShell` |
| Every important action is traceable | `DataStore.addLog()` is called on login, lockout, verification, user changes, config changes, blood bank changes, reports and SMS fallback; viewed in `AuditLogPanel` |
| Role-based access | `DashboardShell.buildMenu()` only adds the screens of the logged-in role |

## 6. Refinements made while coding

- **R1. `isVerified` became `HospitalStatus`.** A boolean cannot show *rejected* or *waiting*, and our state diagram has three states.
- **R2. `login`/`logout` moved from `User` to `AuthService`.** Lockout and timeout need shared state (the current session) that does not belong to one user object.
- **R3. Added `NotificationService`.** The retry-and-fallback rule is behaviour shared by all modules, not data of one notification.
- **R4. Added `AuditLog`, `SystemConfig` and `Report`.** The diagram used plain `String` parameters for these; making them classes gives validation and a clear place for the data.
- **R5. Layered structure.** `model` (data) → `repository` (`DataStore`, `Repository<T, ID>`) → `service` / `controller` (rules) → `ui` (Swing screens). The UI never changes model objects directly; it always goes through a controller so the audit log is always written.
