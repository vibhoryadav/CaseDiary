# CaseDiary

Offline Android hearing diary for practicing Indian advocates (18+), built with Kotlin, Jetpack Compose, Material 3, Room, WorkManager, and MVVM.

> **Important disclaimer:** All case details and hearing dates in CaseDiary are typed manually by you. CaseDiary does not connect to eCourts or any court registry, and you must verify all hearing dates, cause lists, and limitation deadlines directly against official court records.

---

## Screenshots

*(Captured using fabricated sample case data from the signed release build.)*

| Home (Light) | Home (Dark, Hindi) | Case Details & Feedback |
| :---: | :---: | :---: |
| ![Home Light](docs/screenshots/home_light.png) | ![Home Dark Hindi](docs/screenshots/home_hindi_dark.png) | ![Case Details](docs/screenshots/case_detail_light.png) |

| Record Hearing | Settings | Terms of Use (Draft) |
| :---: | :---: | :---: |
| ![Record Hearing](docs/screenshots/record_hearing_light.png) | ![Settings](docs/screenshots/settings_light.png) | ![Terms of Use](docs/screenshots/legal_terms_light.png) |

---

## Features

- **Offline Case Management:** Add, edit, and delete (with confirmation) cases containing title, case number, optional CNR number, court, client name, optional phone number, next hearing date, and notes in a local Room SQLite database (`casediary.db`).
- **Home Schedule & Search:** Groups cases by **Overdue**, **Today**, **Tomorrow**, **Upcoming**, and **Closed**, sorted by hearing date, with a single primary **Add case** action and live search across case title, client name, and case number.
- **Hearing History & Case Closing:** Record what happened at each hearing along with the next date while retaining previous dates in a per-case timeline; mark cases closed (with optional final summary) or reopen them cleanly.
- **Input Safety & Local Privacy:**
  - Trims, NFC Unicode-normalizes, and length-bounds all inputs and normalizes Indian phone numbers to E.164 format (`+91...`).
  - Parameterized Room queries (`LIMIT`/typed bindings) and zero client/case fields written to Android logs.
  - Declares **no `INTERNET` permission** (`android.permission.INTERNET` absent), disables Android cloud backup (`android:allowBackup="false"`) and device transfer, and includes **Delete all data** (with confirmation) in Settings.
- **Daily Reminders & WhatsApp Drafts:**
  - Optional daily 7:00 PM reminder via `WorkManager` for tomorrow's hearings; requests `POST_NOTIFICATIONS` permission only when turned on, handles refusal or blocked system settings gracefully, and hides client details on locked screens (`VISIBILITY_PRIVATE`).
  - **Message client** opens WhatsApp (`com.whatsapp` or `com.whatsapp.w4b`) with a pre-filled draft message so the advocate reviews and taps Send manually, with clipboard copy fallback if WhatsApp is not installed.
- **English & Hindi Support:** Full in-app English and Hindi translations (including dates, notifications, WhatsApp drafts, and legal pages) with instant per-app language switching (`LocaleManager` on Android 13+ / `AppCompatDelegate` fallback on Android 8–12).
- **Calm Design & Accessibility:**
  - Single Navy accent color palette, bundled [Hind](app/src/main/assets/licenses/Hind-OFL.txt) Devanagari/Latin font (`SIL OFL 1.1`), 4 dp spacing grid, neutral Material 3 surfaces, and short eased screen transitions.
  - Minimum 48 dp touch targets, semantic headings and accessible court/client labels for TalkBack, verified layout behavior at `200%` system font scale across light/dark modes and English/Hindi, WCAG 1.4.11 (`>= 3.0:1`) interactive card borders, and external-keyboard `Tab`/`Shift+Tab` traversal across multi-line fields and dialogs.
- **Offline Legal & Open-Source Notices:** In-app draft Privacy Policy and Terms of Use (for lawyer review, `18+` adult professionals, `India`), plus bundled third-party library notices and licence text readable completely offline.

---

## Project Structure

- `app/src/main/java/com/casediary/app/data/`: Room entities, DAO, database schema migrations (`1 -> 2`), and offline repository (`CaseRepository.kt`).
- `app/src/main/java/com/casediary/app/domain/`: `LegalCase`, `HearingRecord`, and pure `CaseGrouping` schedule/search helpers.
- `app/src/main/java/com/casediary/app/reminders/`: `WorkManagerReminderScheduler`, `TomorrowHearingsWorker`, `ReminderNotifier`, and `ReminderPreferences`.
- `app/src/main/java/com/casediary/app/localization/`: Per-app English/Hindi `AppLanguage` controller and `LocaleContextHelper`.
- `app/src/main/java/com/casediary/app/util/`: `InputSanitizer`, `PhoneFormatter`, `DateFormatters`, and `WhatsAppHelper`.
- `app/src/main/java/com/casediary/app/ui/`: Compose Material 3 screens (`home`, `cases`, `settings`, `legal`, `common`, `theme`).

---

## Building & Testing

**Prerequisites:** Android SDK (compileSdk `35`, minSdk `26`) and JDK `17`.

```zsh
# Run JVM unit tests
./gradlew testDebugUnitTest

# Run connected instrumentation tests on an attached Android device or emulator
./gradlew connectedDebugAndroidTest

# Run Android lint
./gradlew lintDebug

# Build debug APK
./gradlew assembleDebug
```

### Release Signing (External Keystore)

Release builds read signing credentials from an untracked root `keystore.properties` file pointing to a keystore outside this repository (`.gitignore` excludes `keystore.properties`, `*.jks`, `*.keystore`, and `*.apk`):

```properties
storeFile=/path/outside/repo/casediary-release.jks
keyAlias=your-alias
storePassword=your-store-password
keyPassword=your-key-password
```

With `keystore.properties` present:

```zsh
./gradlew assembleRelease
```

---

## Security & Privacy Notes

- **No network access:** CaseDiary declares no `INTERNET` permission and performs zero telemetry, crash upload, or cloud sync.
- **No cloud backup:** `android:allowBackup="false"`, `backup_rules.xml`, and `data_extraction_rules.xml` exclude app data from backups and device transfers.
- **Local storage boundary:** `casediary.db` resides inside Android's app-private data directory without separate SQLCipher passphrase encryption; users should secure their devices with a strong screen lock and device encryption.

---

## Licences & Contact

- **Application Code:** [MIT License](LICENSE), Copyright © 2026 Vibhor Yadav.
- **Hind Typeface:** [SIL Open Font License, Version 1.1](app/src/main/assets/licenses/Hind-OFL.txt), Copyright © 2014 Indian Type Foundry.
- **Third-Party Libraries:** Kotlin, Coroutines, Jetpack Compose, Material 3, Navigation Compose, Room, SQLite, WorkManager, AndroidX, JetBrains Annotations, JSpecify, and Guava ListenableFuture (Apache License 2.0; also viewable inside Settings in the app).
- **Contact:** Vibhor Yadav, `vibhor72008@gmail.com` (India).
