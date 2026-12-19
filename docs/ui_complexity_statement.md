# UI Complexity Statement

**Owner:** Nour
**Technology:** Java Swing (desktop), no external libraries.

## 1. Overview

The application has one login window and one main window (`DashboardShell`). The main window changes its menu based on the logged-in user's role, so the same window serves four kinds of users. In total there are **2 shared screens + 22 role screens** (6 admin, 6 donor, 6 blood bank staff, 4 hospital staff).

My part is the shared screens and the 6 administrator screens.

## 2. Shared screens

| Screen | What makes it non-trivial |
|---|---|
| **LoginScreen** | Input validation, clear error messages (wrong password with attempts left, locked account, deactivated account, hospital not yet verified), Enter key to submit. |
| **DashboardShell** | Role-based menu built at runtime (`CardLayout` + menu buttons); notifications button with unread counter that refreshes every 30 seconds; notification history dialog; global activity tracking (mouse and keyboard) for the 30-minute auto logout; logout returns to the login screen. |

## 3. Administrator screens

| Screen | Components | Interaction / logic |
|---|---|---|
| **Verify Hospitals** | table, filter combo box, 3 buttons | Filter pending/all, confirm dialog before verifying, input dialog for the rejection reason, errors shown when the state transition is not allowed. |
| **Manage Users** | table, search field, 4 buttons | Search by name or email, activate/deactivate (cannot deactivate yourself), unlock locked accounts, shows failed-login count. |
| **Manage Blood Banks** | table + 4-field form, 4 buttons | Full CRUD: selecting a row fills the form, validation of required fields and phone format, delete confirmation. |
| **System Config** | editable table | Only the *Value* column is editable; all changes are validated on save (numbers, ranges, min age < max age) and invalid ones are listed without losing valid ones. |
| **Audit Log** | table, filter field | Newest first, text filter over user/action/details, entry counter. |
| **Reports** | combo box, 2 date fields, text area, 2 buttons | 4 report types, date range validation, export to `.txt` with a file chooser. |

## 4. Cross-cutting UI behaviour

- **Consistent layout:** every admin screen uses the same pattern (title on top, table in the centre, actions at the bottom), so users learn it once.
- **Always up to date:** each screen reloads its data when opened (`componentShown`), so changes made on another screen are visible immediately.
- **Error handling:** business errors from the controllers (for example verifying an already verified hospital) are caught and shown in a dialog; the app never crashes on bad input.
- **Separation of concerns:** screens contain no business rules. They call `AdminController`, which validates, changes the data and writes the audit log.

## 5. Summary

| Measure | Count (Nour's part) |
|---|---|
| Windows / screens | 8 (Login, Dashboard, 6 admin panels) |
| Tables | 6 (5 admin panels + notifications dialog) |
| Forms with validation | 4 (login, blood bank form, config table, report dates) |
| Dialog types used | confirm, input, message, warning, file chooser |
| Roles handled by the menu | 4 |
