# 125BloodDonation
A platform that connects donors, hospitals, and blood banks to track stock, handle urgent requests, and save time during emergencies.
When a hospital urgently needs blood, calling around to check stock wastes precious time. Our system brings donors, hospitals, and blood banks together in one place to track available units, manage donations, and send quick alerts to nearby donors when emergencies happen.

## Team
| Member | Module |
|---|---|
| Nour Hosam (leader) | Login and accounts, admin screens, notifications, system config, audit log, reports, dashboard |
| Sama Mohamed | Donor services: registration, profile, eligibility, appointments, drives, alert replies |
| Kareem Ihab | Donation, lab and inventory: screening, record donation, test results, stock and expiry |
| Sara Seliem | Hospital requests and emergency alerts: search stock, requests, queue, dispatch, donor alerts |

## Project Structure
```
docs/                 Design documents; UML diagrams in docs/diagrams/
src/com/bloodbank/
  Main.java           Entry point (seed data, module wiring, login screen)
  enums/              Shared enums
  model/              Domain classes
  repository/         Data access layer (in-memory DataStore)
  service/            Shared services (Auth, Notification)
  controller/         Business logic per module
  ui/                 Screens grouped by role (admin, donor, bloodbank, hospital)
```

## Setup
Needs JDK 17 or newer.

**Windows:** double-click `run.bat`, or run `.\run.bat` in a terminal from the project folder.

**Any system:**
```bash
javac -encoding UTF-8 -d out -sourcepath src src/com/bloodbank/Main.java
java -cp out com.bloodbank.Main
```

## Demo Logins
| Role | Email | Password | Notes |
|---|---|---|---|
| Admin | admin@bloodbank.com | Admin@123 | |
| Donor | donor@test.com | Donor@123 | O- donor in Cairo |
| Blood Bank Staff | staff@bloodbank.com | Staff@123 | Works at Central Blood Bank |
| Hospital Staff | hospital@test.com | Hospital@123 | Hospital already verified |
| Hospital Staff | pending@test.com | Pending@123 | Blocked until the admin verifies "Cairo Care Hospital"; invalid phone, so its notification falls back to in-app |

New donors can sign up with **New donor? Register here** on the login screen.

5 wrong passwords lock an account for 15 minutes (the admin can unlock it early from **Admin > Manage Users**). 30 minutes without activity logs you out. **Forgot password?** on the login screen sends a reset code; in the demo the email is printed in the console.

## Demo Walkthrough
1. **Staff:** Screening (enter the donor's values) > Record Donation (units are created QUARANTINED) > Test Results (safe makes them AVAILABLE) > Inventory (stock table, low stock banner, expiring units, discard).
2. **Hospital:** Search Stock > New Request (choose EMERGENCY to alert donors) > Track Requests.
3. **Staff:** Request Queue (allocate and approve, then dispatch) > Emergency Alerts (send an alert to eligible donors nearby).
4. **Donor:** Emergency Alerts (accept to get an urgent appointment), Donation History, Book Appointment, Find Drives.
5. **Admin:** Verify Hospitals, Manage Users and Blood Banks, System Config, Audit Log, Reports.

## Diagrams
`docs/diagrams/` holds each diagram as a PNG together with its PlantUML source (`.puml`).
