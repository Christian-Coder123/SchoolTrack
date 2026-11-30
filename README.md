# SchoolTrack

SchoolTrack is an Android application for coordinating school bus journeys. It provides separate screens for administrators, drivers, and parents, backed by a PHP API and MySQL database.

## Main features

- **Administrators:** view service and alert summaries; manage people, students, buses, routes, and fleet; send announcements; review reports.
- **Drivers:** view assigned routes and riders, start and finish trips, record student check-ins, share bus location, and report delays or emergencies. Trip actions can be saved on the phone while offline and synchronized later.
- **Parents:** view their child's route and bus location, driver details, journey updates, and report an absence.
- **Maps:** show routes, stops, and bus markers using OpenStreetMap tiles.

## Technology

- Android app: Java, Android Studio, minimum Android API 24.
- Backend: PHP API with MySQL.
- Local backend development: XAMPP.
- Map tiles: OpenStreetMap Mapnik.

## Run the Android app

1. Open this project in Android Studio and allow Gradle sync to finish.
2. Connect an Android phone with USB debugging enabled, or start an emulator.
3. Select the `app` run configuration and the target device, then press **Run**.
4. The API address is set in `app/src/main/java/rw/ac/rp/schooltrack/Config.java` as `BASE_URL`.

The current demo API address is `http://schooltrack.atwebpages.com/api/`. The AwardSpace free plan is being used over HTTP. Use test accounts and fictional data only; login details and location updates are not encrypted in transit.

## Backend and database

The backend API files are in the local XAMPP project at `C:\xampp\htdocs\schooltrack\api`. The local API base URL during development can point to the computer hosting XAMPP; the hosted build points to the AwardSpace API URL above.

The MySQL database is named `schooltrack` locally. The exported SQL backup was imported to AwardSpace's `schooltrackdb` database. The database currently has 12 tables and was about 592 KiB at export time.

To move or restore the database:

1. Export the local `schooltrack` database from phpMyAdmin as SQL.
2. Create/select the target MySQL database in the hosting control panel.
3. Import the SQL file using that database's phpMyAdmin.
4. Configure the backend's `api/config.php` with the host-provided database connection values.
5. Upload the PHP API files into the `api` directory inside the subdomain's website directory.

Never publish `config.php`, database passwords, API keys, or real user data in project documentation or source control. Keep a private SQL backup before making database changes.

## Demo walkthrough

1. Sign in as an administrator and show the dashboard, routes/fleet, and alerts.
2. Sign in as a driver, start a trip, record a student check-in, and show location sharing.
3. Sign in as a parent and show the child's route, bus marker, and journey updates.
4. If live GPS or network access is unavailable, explain that driver updates can be queued on-device and synchronized later.

Use the demo accounts prepared for the presentation. Do not include their passwords in this file.

## Current limitations

- **ETA is approximate:** it uses straight-line distance and assumes an average speed of about 20 km/h. It does not account for road distance, traffic, or detours, so arrival estimates can be inaccurate.
- **Forgot password** is temporarily disabled on the login screen. The AwardSpace free plan does not support the cURL/outgoing-connection setup used to send Brevo email.
- **Change password** is not implemented yet.
- The AwardSpace free plan does not provide SSL/HTTPS. Treat the current deployment as a classroom demo with fictional data, not as a production service.
- The API address is configured in the Android app. Changing it requires rebuilding and reinstalling the app.
