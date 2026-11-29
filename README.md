# My Zuventus — Offline Doctor Directory Android App (v3.0)

This project imports all 150 doctor rows from `app/src/main/assets/doctors.json` into a local SQLite database on first launch.

## Features
- One shared app password, created by the user on first launch (minimum 6 characters)
- Password verification works entirely offline; no OTP, Firebase, SMS, or internet permission
- Market-area, speciality, and visit-frequency filters
- Search by doctor name or UID
- Doctor details and editable Focus Brands / Prescribing Brands
- Brand edits saved locally in SQLite
- All 150 workbook records are included, including rows hidden by the original Excel filter

## Password notes
- On first launch, create a password and confirm it.
- The password is not hard-coded in the project. A salted PBKDF2-HMAC-SHA256 hash is stored in private app preferences.
- There is no password recovery. If you forget it, clearing app data or reinstalling resets the password but also deletes local brand edits. Keep a secure record of your password.
- This is a single shared password, not separate user accounts.

## Build and install
1. Open this folder in Android Studio.
2. Use JDK 17 and Android SDK 35; allow Gradle to sync (internet may be needed for the first build to download Android/Gradle dependencies).
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
4. Transfer the generated APK to your Android phone and install it.

## Data behavior
- Doctor data is seeded into SQLite on first database creation.
- Brand edits persist on the phone across app restarts.
- No cloud sync or network access is used by the app at runtime.
- The workbook's brand columns were blank; brand fields start empty for editing.
