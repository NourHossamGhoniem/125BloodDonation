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
```

## Setup
```bash
javac -d out $(find src -name "*.java")
java -cp out com.bloodbank.Main
```

## Demo Logins
| Role | Username | Password |
|---|---|---|
| Admin | TODO | TODO |
| Donor | TODO | TODO |
| Hospital Staff | TODO | TODO |
| Blood Bank Staff | TODO | TODO |
