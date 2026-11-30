# SchoolTrack — Project Documentation

**School / institution:** [Add name]  
**Course / class:** [Add course]  
**Team members:** [Add names]  
**Presentation date:** [Add date]

## 1. Project overview

SchoolTrack is an Android application for coordinating school bus journeys. It gives school administrators tools to manage transport information, lets drivers record journey activity, and lets parents follow the bus and receive updates. The Android client communicates with a PHP API backed by MySQL. Parent and driver screens also keep a local cache and an outbox for offline work.

## 2. Problem and project aim

Families and school staff need a shared way to see transport information and respond to changes during a school journey. SchoolTrack aims to bring route information, trip progress, student check-ins, alerts, and parent updates into one role-based mobile application.

### Objectives

- Give administrators a place to manage routes, buses, students, and user accounts.
- Give drivers a simple workflow for trips, student boarding, location updates, and alerts.
- Let parents see their child's assigned route, driver information, bus location, and journey updates.
- Support selected driver and parent actions when connectivity is temporarily unavailable, then synchronize queued changes when online.

## 3. Intended users and capabilities

| User role | Main capabilities |
|---|---|
| Administrator | View service dashboard and alerts; manage users, students, buses, and routes; view fleet activity; send announcements; review reports. |
| Driver | View assigned route and riders; start and finish a trip; record boarding; share bus location; report delays or emergencies; view announcements. |
| Parent | View a linked child's route, stops, driver, and bus location; read updates; submit an absence report. |

Accounts are created by an administrator. The current version does not provide a self-service password-change feature. The “Forgot password?” link is temporarily disabled.

## 4. Functional requirements

1. Users sign in and are shown screens appropriate to their assigned role.
2. Administrators can maintain transport records and communicate announcements.
3. Drivers can manage trip progress and submit boarding, location, delay, and emergency updates.
4. Parents can view relevant child and route information and submit an absence report.
5. Parent and driver data can be cached on the device. Supported changes made offline are placed in a local outbox and sent to the server during synchronization.
6. The API returns JSON data to the Android application and uses a bearer token for authenticated requests.

## 5. System design

```mermaid
flowchart LR
    A[Android app: Admin, Driver, Parent] -->|JSON requests and bearer token| B[PHP API]
    B --> C[(MySQL database)]
    A --> D[(On-device SQLite cache and outbox)]
    D -->|queued changes when online| B
    A --> E[OpenStreetMap map tiles]
```

The Android app is written in Java. Volley sends API requests, and osmdroid displays OpenStreetMap tiles, route lines, stops, and bus markers. The PHP API handles application requests and reads or updates the MySQL database. The phone uses SQLite for cached snapshots and queued offline actions. Administrator screens require an online connection; parent and driver workflows include offline support.

## 6. Data storage

The hosted MySQL database currently contains these 12 tables:

`users`, `students`, `buses`, `routes`, `stops`, `trips`, `boardings`, `bus_locations`, `alerts`, `announcements`, `absences`, and `password_reset_codes`.

At the time it was exported, the local database was about 592 KiB. The SQL export was imported into the AwardSpace database for the hosted demonstration. The Android device separately stores a cached server snapshot and pending changes in SQLite.

## 7. Technology stack

- **Mobile:** Android, Java, Android Studio; minimum Android API 24.
- **Networking:** Volley with JSON requests to the PHP API.
- **Maps:** osmdroid with OpenStreetMap Mapnik tiles.
- **Backend:** PHP API.
- **Database:** MySQL on the host; SQLite on device for offline cache and outbox.
- **Local development:** XAMPP.
- **Hosted demonstration:** AwardSpace free hosting.

## 8. Run and configure

### Android application

1. Open the project in Android Studio and allow Gradle sync to complete.
2. Connect an Android phone with USB debugging enabled, or start an emulator.
3. Select the `app` run configuration and target device, then press **Run**.
4. The API base address is set in `app/src/main/java/rw/ac/rp/schooltrack/Config.java` as `BASE_URL`.

The current hosted API address is `http://schooltrack.atwebpages.com/api/`. The address must end in `/`. The current AwardSpace free hosting setup uses HTTP; use fictional demonstration data only because login details and location updates are not encrypted in transit.

### Backend and database

The local XAMPP API files are under `C:\xampp\htdocs\schooltrack\api`. The deployed API files are in the `api` folder inside the subdomain's website directory. Database connection values are configured in `api/config.php` and differ between local XAMPP and hosting.

To restore or move the database, export the local `schooltrack` database through phpMyAdmin, create/select the target database in the hosting panel, and import the SQL file through that database's phpMyAdmin. Keep a private copy of the SQL export.

Never put database passwords, Brevo keys, account passwords, or real user data in this document, screenshots, or public source control.

## 9. Presentation demonstration

Prepare test accounts for all three roles and make sure the parent is linked to a student and the driver is assigned a route.

1. **Administrator:** sign in, show the overview, route/fleet records, and alerts; show where announcements are managed.
2. **Driver:** sign in, start a trip, record a student boarding, and show the route/location view. Optionally demonstrate an alert.
3. **Parent:** sign in, show the child's route, bus marker, driver details, and updates; optionally submit an absence report.
4. Explain that driver and parent updates can be queued on the device when offline and synchronized later.

Use only test accounts and fictional names, routes, and locations. Do not display account passwords during the presentation.

## 10. Current limitations and future work

- The parent ETA is approximate: it uses straight-line distance from the bus to the child's stop and assumes an average speed of about 20 km/h. It does not use road distance or traffic data, so the estimate can be inaccurate, especially during a detour.
- The AwardSpace free deployment uses HTTP without TLS. It is suitable only for a classroom demonstration with fictional data, not for real credentials or live student locations.
- The free hosting plan blocks the cURL/outgoing-connection functionality used by the Brevo password-reset flow, so the login link is disabled for now.
- Users cannot yet change their account password themselves. This is planned future work.
- Real map tiles require internet access; previously cached map tiles may be available offline.
- Before real-world use, the project needs HTTPS, a suitable production host, stronger operational safeguards, and full verification of account and location workflows.

## 11. Demo readiness checklist

- [ ] Confirm the hosted API login works from the presentation device.
- [ ] Confirm each demo account has the intended role and linked records.
- [ ] Confirm the driver device grants location permission and can obtain GPS.
- [ ] Confirm the parent device can load the correct route and bus location.
- [ ] Keep the SQL backup and credentials private; do not show them on screen.
- [ ] Prepare a short explanation or screenshots in case venue internet or GPS is unavailable.
