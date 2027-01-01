# CaseDiary

Offline Android matter and hearing diary for practicing legal professionals (18+) across all areas of practice, built with Kotlin, Jetpack Compose, Material 3, Room, WorkManager, and MVVM.

> **Important disclaimer:** CaseDiary `v0.2.0` is an early test version. Built-in practice-area workflows have not been reviewed by lawyers, and all matter details, preparation tasks, and hearing or milestone dates are typed manually by you. CaseDiary does not connect to eCourts, PACER, or any external court registry, and you must verify all dates, cause lists, and limitation deadlines directly against official court records.

---

## Screenshots

*(Captured using fabricated sample data from the signed release build.)*

| Home (Heritage Chambers, Light) | Home (Heritage Chambers, Dark) | Home (Modern Corporate Palette) |
| :---: | :---: | :---: |
| ![Home Heritage Light](docs/screenshots/home_heritage_light.png) | ![Home Heritage Dark](docs/screenshots/home_heritage_dark.png) | ![Home Modern Corporate Light](docs/screenshots/home_modern_corporate_light.png) |

| 32 Practice Areas (4 Sectors) | Adaptive Matter Form (M&A) | Matter Details & Prep Checklist |
| :---: | :---: | :---: |
| ![Practice Area Picker](docs/screenshots/practice_picker_32areas_light.png) | ![Adaptive Matter Form](docs/screenshots/add_matter_ma_light.png) | ![Matter Details Checklist](docs/screenshots/detail_ma_checklist_light.png) |

---

## Features

- **4 Legal Sectors & 32 Practice Areas:**
  - Set a chamber or personal default practice area in Settings and optionally tag individual matters across **4 sectors** (`Business, Finance & Tech`, `Litigation, Criminal & ADR`, `Personal, Family & Property`, `Government, Regulatory & Public`) covering **32 specializations** (from `Corporate`, `M&A`, `Tax`, `IP`, `Privacy` to `Civil Litigation`, `Criminal Defense`, `Appellate`, `Arbitration`, `Family`, `Real Estate`, `Immigration`, `Constitutional`, `Environmental`, `Labor`, `JAG`, `Maritime`, and `Aviation`) or keep `All Practice Areas (General)`.
  - Adapts terminology (`Add case` / `Add matter`, `Court` / `Forum or Authority`, `Opposing counsel` / `Counterparty`), suggested workflow stage chips, hearing/milestone outcome snippets, and 1-tap 4-item starter checklists per practice area.
- **Offline Matter & Hearing Management (Room v4):**
  - Fast required-first creation flow (`title`, `court`/`forum`, and `nextDate`), with optional identifiers (`caseNumber`, `cnr`, `courtRoom`/`desk`, `clientName`, `opposingCounsel`/`counterparty`, `phone`, `stage`, `practiceSector`, `practiceArea`, `isUrgent`, and `notes`) tucked cleanly under **More details**.
  - Add, edit, and delete (with confirmation) records in local Room SQLite (`casediary.db`), with tested schema migrations (`1 -> 2 -> 3 -> 4`).
- **Cause List Calendar, Filters & Offline Sharing:**
  - Interactive horizontal **Cause list calendar** strip, quick filter chips (`All`, `Overdue`, `Urgent`, `Today`, `Tomorrow`, court/forum filter, and sector filter) preserved across process state restore, live search by title, client, or case/matter number, and 1-tap **Share cause list**.
  - Dedicated text badges for `Overdue` and `Urgent` status so priority never relies solely on color.
- **Milestones Timeline, Prep Checklists & Client Actions:**
  - Record what happened at each hearing or milestone along with the next date and optional stage update while keeping past dates in a vertical timeline; close matters (with optional final summary) or reopen them cleanly.
  - Per-matter preparation checklist (`case_tasks`) with animated completion progress bar, 1-tap practice starter tasks (idempotent without duplicates), **Share brief** (`ACTION_SEND`), **Call client** (`ACTION_DIAL`), and 1-tap **Copy CNR** / **Copy case no.**.
- **Four Royal Palettes, Dark/Light/System Mode & Crafted Motion:**
  - Switch live in Settings between **Heritage Chambers** (Forest Green & Warm Brass on Warm Ivory, default), **Modern Corporate** (Deep Navy & Muted Gold on Cool Slate White), **Legal-Tech Workspace** (Obsidian & Steel Indigo on Paper Gray), and **Brutalist Monochrome** (Pure Black & Stone), with an independent **System / Light / Dark** switcher.
  - Crisp `6.dp` control corners, `>= 3.0:1` unfocused field border contrast across Light and Dark modes, bundled [Hind](app/src/main/assets/licenses/Hind-OFL.txt) font (`SIL OFL 1.1`), 4 dp spacing token grid, `>= 48.dp` minimum height on interactive buttons/rows (some narrow filter/action chips have not been checked for minimum width; see [CHECKLIST.md](CHECKLIST.md)), `260 ms` palette color morphing, and non-bouncy tactile spring feedback.
- **Input Safety & Local Privacy:**
  - Trims, NFC Unicode-normalizes, and length-bounds all inputs and normalizes phone numbers across international and Indian formats (`+1 415 555 0100`, `+91 98100 12345`, `09810012345`) into E.164 `+` format (`PhoneFormatter`).
  - Parameterized Room queries and zero client/matter fields written to Android logs.
  - Declares **no `INTERNET` permission** (`android.permission.INTERNET` absent), disables Android cloud backup (`android:allowBackup="false"`) and device transfer, and includes **Delete all data** (with confirmation) in Settings.
- **Daily Reminders & WhatsApp Drafts:**
  - Optional daily 7:00 PM reminder via `WorkManager` for tomorrow's hearings/deadlines; requests `POST_NOTIFICATIONS` permission only when turned on, handles refusal or blocked system settings gracefully, and hides client details on locked screens (`VISIBILITY_PRIVATE`).
  - **Message client** opens WhatsApp (`com.whatsapp` or `com.whatsapp.w4b`) with an editable draft (handling blank optional fields cleanly) so the user reviews and taps Send manually, with clipboard copy fallback if WhatsApp is not installed.
- **English & Hindi + Accessibility + Offline Legal Pages:**
  - Full English (`values`) and Hindi (`values-hi`) translations with instant per-app language switching (`LocaleManager` on Android 13+ / `AppCompatDelegate` fallback on Android 8 to 12).
  - TalkBack semantic headings and action descriptions, verified `200%` system font scaling across dialogs/forms/settings, WCAG 1.4.3 (`>= 4.5:1`) text contrast, WCAG 1.4.11 (`>= 3.0:1`) non-text borders, and in-app draft Privacy Policy, Terms of Use (`18+`), and Open-Source Licenses readable completely offline.

---

## Project Structure

- `app/src/main/java/com/casediary/app/data/`: Room entities (`CaseEntity`, `HearingEntity`, `CaseTaskEntity`), DAO (`CaseDao`), database migrations (`1 -> 4` with exported schemas in `app/schemas/`), and offline repository (`CaseRepository.kt`).
- `app/src/main/java/com/casediary/app/domain/model/`: `LegalCase`, `HearingRecord`, `CaseTask`, `CaseGrouping`, `PracticeCatalog` (4 sectors, 32 areas), and `AppPracticeController`.
- `app/src/main/java/com/casediary/app/reminders/`: `WorkManagerReminderScheduler` (`ReminderScheduler.kt`), `TomorrowHearingsWorker`, `ReminderNotifier`, and `ReminderPreferences`.
- `app/src/main/java/com/casediary/app/localization/`: Per-app English/Hindi `AppLanguage` controller (`AppLanguage.kt`).
- `app/src/main/java/com/casediary/app/util/`: `InputSanitizer`, `PhoneFormatter`, `DateFormatters`, `CaseBriefShareHelper`, and `WhatsAppHelper`.
- `app/src/main/java/com/casediary/app/ui/`: Compose Material 3 screens (`home`, `cases`, `settings`, `legal`, `common`, `theme` including `ThemePalette`, `AppThemeController`, `Motion`).

---

## Building & Testing

**Prerequisites:** Android SDK (compileSdk `35`, minSdk `26`) and JDK `17`.

```zsh
# Run JVM unit tests (18 suites, 77 tests)
./gradlew testDebugUnitTest

# Run connected instrumentation tests on an attached Android device or emulator (35 tests)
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
- **Third-Party Libraries:** Kotlin, Coroutines, Jetpack Compose, Material 3, Material Icons Extended, Navigation Compose, Room, SQLite, WorkManager, AndroidX, JetBrains Annotations, JSpecify, and Guava ListenableFuture (Apache License 2.0; also viewable inside Settings in the app).
- **Contact:** Vibhor Yadav, `vibhor72008@gmail.com` (India).
