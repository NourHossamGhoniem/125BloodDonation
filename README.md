# 125BloodDonation
A platform that connects donors, hospitals, and blood banks to track stock, handle urgent requests, and save time during emergencies.
When a hospital urgently needs blood, calling around to check stock wastes precious time. Our system brings donors, hospitals, and blood banks together in one place to track available units, manage donations, and send quick alerts to nearby donors when emergencies happen.

## Project Structure
```
docs/                 UML diagrams (docs/diagrams/) + design deliverables
src/com/bloodbank/
  Main.java           Entry point (seed data + Login UI)
  enums/              Shared enums
  model/              Domain classes
  repository/         Data access layer (in-memory DataStore)
  service/            Shared services (Auth, Notification)
  controller/         Business logic per module
  ui/                 Screens grouped by role (admin, donor, bloodbank, hospital)
src/bloodbank/        Kareem module (donation, lab and inventory)
```

## Setup
Needs JDK 17 or newer.

**Windows:** double-click `run.bat`, or run `.\run.bat` in a terminal from the project folder.

**Any system:**
```bash
javac -encoding UTF-8 -d out -sourcepath src src/com/bloodbank/Main.java
java -cp out com.bloodbank.Main

# Kareem donation/lab/inventory module
java -cp out bloodbank.demo.Demo
java -cp out bloodbank.demo.SelfTest
java -Djava.awt.headless=true -cp out bloodbank.ui.UiSmokeTest
```

## Demo Logins
| Role | Email | Password | Notes |
|---|---|---|---|
| Admin | admin@bloodbank.com | Admin@123 | |
| Donor | donor@test.com | Donor@123 | |
| Blood Bank Staff | staff@bloodbank.com | Staff@123 | |
| Hospital Staff | hospital@test.com | Hospital@123 | Hospital already verified |
| Hospital Staff | pending@test.com | Pending@123 | Blocked until the admin verifies "Cairo Care Hospital"; invalid phone, so its notification falls back to in-app |

5 wrong passwords lock an account for 15 minutes (the admin can unlock it early from **Admin > Manage Users**). 30 minutes without activity logs you out. **Forgot password?** on the login screen sends a reset code; in the demo the email is printed in the console.

## Diagrams
`docs/diagrams/` holds each diagram as a PNG together with its PlantUML source (`.puml`).
