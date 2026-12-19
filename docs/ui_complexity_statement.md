# UI Complexity Statement

**Owner:** Nour
**Technology:** Java Swing (desktop), no external libraries.

## 1. Overview

The application has one login window and one main window (`DashboardShell`). The main window builds its menu from the logged-in user's role (FR-06), so the same window serves all four kinds of users. In total there are **2 shared windows + 22 role screens** (6 admin, 6 donor, 6 blood bank staff, 4 hospital staff).

My part is the two shared windows, their dialogs and the 6 administrator screens.

## 2. Shared windows

| Window | What makes it non-trivial |
|---|---|
| **LoginScreen** | Input checks and clear messages for every case: wrong password with attempts left, locked account with minutes left (NFR-10), deactivated account, hospital not yet verified (BR-06). Enter key submits. *Forgot password?* runs a 2-step reset: request a code, then enter the code and a new password twice (FR-04). |
| **DashboardShell** | Role-based menu built at runtime with `CardLayout` (FR-06). Top bar with *Notifications (n)* (unread counter refreshed every 30 s), *My Account* and *Logout*. *My Account* dialog edits name, phone and password (FR-05). Global mouse/keyboard tracking for the 30-minute auto logout with a warning message (NFR-11). |

## 3. Administrator screens

| Screen | Components | Interaction / logic |
|---|---|---|
| **Verify Hospitals** (UC-32) | table, filter combo box, 3 buttons | Filter pending / all, confirm dialog before verifying, input dialog for the rejection reason, error shown if the status change is not allowed. |
| **Manage Users** (UC-33) | table, search field, 6 buttons, 2 form dialogs | Search by name or email; *Create Account* form (role choice enables or disables the blood bank list); *Edit* form; activate / deactivate (cannot deactivate yourself); unlock early; shows lock time and failed logins. |
| **Manage Blood Banks** (UC-34) | table + 4-field form, 4 buttons | Add / update / delete: selecting a row fills the form, required fields and phone format checked, delete confirmation, a bank with staff cannot be deleted. |
| **System Config** (UC-35) | editable table | 18 rules with descriptions. Only the *Value* column is editable; every change is validated on save (whole numbers, decimals, ranges, min age < max age); invalid values are listed and valid ones are still saved. |
| **Audit Log** (UC-36) | table, filter field | Newest first, text filter over user / action / details, entry counter. |
| **Reports** (UC-31) | combo box, 2 date fields, text area, 2 buttons | 5 report types, date validation, table-style output, export to CSV with a file chooser (FR-45). |

## 4. Cross-cutting UI behaviour

- **Consistent layout:** every admin screen uses the same pattern (title on top, table in the centre, actions at the bottom), so users learn it once.
- **Always up to date:** each screen reloads its data when it is opened, so changes made on another screen show immediately.
- **Error handling:** errors from the controllers are caught and shown in a dialog; bad input never crashes the app.
- **No business rules in screens:** screens call `AdminController` / `AuthService`, which check the data, change it and write the audit log.

## 5. Summary

| Measure | Count (Nour's part) |
|---|---|
| Windows and screens | 8 (Login, Dashboard, 6 admin screens) |
| Extra dialogs | 5 (reset password, my account, notifications, create account, edit account) |
| Tables | 6 (5 admin screens + notifications) |
| Forms with validation | 7 (login, reset password, my account, create account, edit account, blood bank form, config table) |
| Dialog types used | confirm, input, message, warning, error, file chooser, custom form |
| Roles handled by the menu | 4 |
