# SchoolTrack email password recovery setup

Password recovery uses Brevo's transactional email API. The Android app never receives the Brevo API key.

## One-time setup

1. In phpMyAdmin, select the `schooltrack` database and import `password_reset_codes.sql` from this directory.
2. In Brevo, activate transactional email, create a sender, and verify/authenticate the sender domain.
3. Add these Windows user environment variables, using your own Brevo values:
   - `BREVO_API_KEY`: a Brevo API key.
   - `BREVO_SENDER_EMAIL`: the verified sender email address.
   - `BREVO_SENDER_NAME`: optional; defaults to `SchoolTrack`.
4. Close and reopen the XAMPP Control Panel, then restart Apache so it receives the new environment variables.
5. Build/install the Android app. The device must be able to reach the API URL configured in `Config.java`.

Do not place the Brevo key in Android code, a public repository, or a URL. If it is exposed, revoke it in Brevo and create a replacement.

## Flow

- `POST forgot.php` with `{"email":"account@example.com"}` requests a six-digit code. The API gives the same response whether the account exists or not.
- `POST reset_password.php` with `{"email":"account@example.com","code":"123456","password":"new-password"}` verifies the code and changes the password.
- Codes expire after 10 minutes, allow five guesses, and can be requested once per minute per account. Successful recovery clears the account's current API token.

The sender, Brevo key, and database migration are required before real email delivery can be tested. PHP cURL and PDO MySQL must be enabled in XAMPP.
