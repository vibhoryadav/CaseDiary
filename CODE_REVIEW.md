# CaseDiary Phase 1 Code Review Report

## 1. Review Summary

An independent, read-only Senior Software Engineer and Security Auditor review (subagent `e2021921-ae34-4f94-91ab-cf6655f5f38d`) was conducted across `/Users/vibhoryadav/CaseDiary` in two passes (Pass 1 baseline review, followed by Pass 2 verification after applying fixes).

**Architecture & Strengths Verified:**
- Offline-only data flow: Room (`casediary.db`) -> `OfflineCaseRepository` -> ViewModels -> Compose Navigation UI.
- Merged release `AndroidManifest.xml` contains **no `INTERNET` permission**, sets `android:allowBackup="false"`, and explicitly excludes `root`, `file`, `database`, `sharedpref`, and `external` from both `<cloud-backup>` and `<device-transfer>` via `data_extraction_rules.xml` and `backup_rules.xml`.
- No signing keys, passwords, API tokens, or real client records are present in source, resources, or tests.
- Room table `cases` (`CaseEntity` + exported schema `1.json`) includes all required Phase 1 fields (`title`, `case_number`, `cnr`, `court`, `client_name`, `phone`, `next_date`, `notes`, plus timestamps) with an index on `next_date` and `ORDER BY next_date ASC, id ASC`.
- `DateFormatters` uses `ZoneOffset.UTC` for Material 3 `DatePicker` millisecond round-trips and `LocalDate.toEpochDay()` in SQLite, avoiding off-by-one-day timezone shifts across positive and negative UTC offsets.

## 2. Files Inspected

- Build & config: `.gitignore`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`, `local.properties`, `app/build.gradle.kts`, `app/proguard-rules.pro`
- Manifest, schema & resources: `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/data_extraction_rules.xml`, `app/src/main/res/xml/backup_rules.xml`, `app/schemas/com.casediary.app.data.db.CaseDiaryDatabase/1.json`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values/themes.xml`, `app/src/main/res/drawable/ic_launcher_background.xml`, `app/src/main/res/drawable/ic_launcher_foreground.xml`, `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- Production Kotlin: `CaseDiaryApplication.kt`, `MainActivity.kt`, `di/AppContainer.kt`, `domain/model/LegalCase.kt`, `data/db/CaseEntity.kt`, `data/db/CaseDao.kt`, `data/db/CaseDiaryDatabase.kt`, `data/repository/CaseRepository.kt`, `util/DateFormatters.kt`, `ui/CaseDiaryApp.kt`, `ui/cases/CaseListViewModel.kt`, `ui/cases/CaseListScreen.kt`, `ui/cases/CaseDetailViewModel.kt`, `ui/cases/CaseDetailScreen.kt`, `ui/cases/CaseFormViewModel.kt`, `ui/cases/CaseFormScreen.kt`, `ui/theme/Color.kt`, `ui/theme/Theme.kt`, `ui/theme/Type.kt`
- Tests & build artifacts: `OfflineCaseRepositoryTest.kt`, `CaseDetailViewModelTest.kt`, `CaseFormViewModelTest.kt`, `CaseListViewModelTest.kt`, `DateFormattersTest.kt`, `CaseDaoTest.kt`, `Phase1CasesUiTest.kt`, `CaseDao_Impl.kt`, `lint-results-debug.txt`, merged release manifest, test XMLs, `app-release.apk`.

## 3. Tests and Tools Actually Executed (Post-Fix Verification)

- `./gradlew testDebugUnitTest connectedDebugAndroidTest assembleDebug assembleRelease lintDebug --no-daemon`:
  - `testDebugUnitTest`: **17/17 passed** (`OfflineCaseRepositoryTest`: 3, `CaseDetailViewModelTest`: 3, `CaseFormViewModelTest`: 6, `CaseListViewModelTest`: 3, `DateFormattersTest`: 2; 0 skipped, 0 failed).
  - `connectedDebugAndroidTest` (`casediary_api35(AVD) - 15`): **3/3 passed** (`CaseDaoTest`: 1, `Phase1CasesUiTest`: 2; 0 skipped, 0 failed).
  - `lintDebug`: **0 errors**, 40 warnings (`DataExtractionRules` resolved; remaining 39 dependency-update advisories + 1 `ObsoleteSdkInt` on `mipmap-anydpi-v26`).
  - `assembleRelease`: R8-minified + resource-shrunk release APK built (`1,444,972 bytes`).
- Live ADB release APK verification on `casediary_api35`: Installed `app/build/outputs/apk/release/app-release.apk`, added 3 fake cases with distinct hearing dates (`28 Dec 2026`, `30 Dec 2026`, `31 Dec 2026`), verified chronological ordering, force-stopped (`am force-stop com.casediary.app`), relaunched, and verified all 3 fake cases survived sorted by date.

## 4. Findings Grouped by Severity & Resolution Status

### CRITICAL
None found.

### HIGH
1. **[HIGH-1] Initial Git commit & push (`github.com/vibhoryadav/CaseDiary`)** — **PENDING FINAL STEP** (remote repository created; commit & push immediately following this review sign-off).
2. **[HIGH-2] Edit-mode database load failure exposed blank editable form (`CaseFormViewModel.kt`, `CaseFormScreen.kt`)** — **RESOLVED** via `CaseFormUiState.loadError` gating `saveCase()` and displaying an error + Retry/Go back view.
3. **[HIGH-3] Post-save `isSaving = false` double-tap window (`CaseFormViewModel.kt`, `CaseFormScreen.kt`)** — **RESOLVED** via `savedCaseId: Long?` locking the Save button and triggering navigation once through `LaunchedEffect(uiState.savedCaseId)`.

### MEDIUM
1. **[MEDIUM-1] Missing `android:dataExtractionRules` (`AndroidManifest.xml`)** — **RESOLVED** with `res/xml/data_extraction_rules.xml` and `res/xml/backup_rules.xml`.
2. **[MEDIUM-2] `.gitignore` gaps** — **RESOLVED** (added `.kotlin/`, `*.p12`, `*.pfx`, `*.pem`, `*.key`, `signing.properties`, `.env`, `.env.*`, `*.sqlite`, `*.sqlite3`, `*.db-journal`).
3. **[MEDIUM-3] Unguarded `popBackStack()` / `navigate()` (`CaseDiaryApp.kt`)** — **RESOLVED** via `NavBackStackEntry.canPerformNavigation(navController)`.
4. **[MEDIUM-4] Invalid `caseId` in `CASE_FORM_EDIT` fell back to Add mode (`CaseDiaryApp.kt`, `CaseFormViewModel.kt`, `CaseFormScreen.kt`)** — **RESOLVED** using disjoint routes (`case_form/new` vs `case_form/edit/{caseId}`), explicit `isEditMode`, and `"Go back"` on `notFound`.
5. **[MEDIUM-5] Catching `Exception` swallowed `CancellationException` (`CaseFormViewModel.kt`, `CaseDetailViewModel.kt`)** — **RESOLVED** by rethrowing `CancellationException`.
6. **[MEDIUM-6] Missing `.catch` in `CaseDetailViewModel` and non-atomic edit save (`CaseDao.kt`, `CaseRepository.kt`)** — **RESOLVED** with Flow `.catch` + `@Transaction updatePreservingCreatedAt`.
7. **[MEDIUM-7] Test coverage & Release R8 verification** — **RESOLVED** (17 unit tests, 3 Android instrumentation tests including DatePicker/validation/3-case UI sorting/disk DB reopen, `assembleRelease` + live R8 APK emulator run).

### LOW
1. **[LOW-1] Transient `"Case not found"` flash on delete (`CaseDetailScreen.kt`)** — **RESOLVED** (`uiState.isLoading || uiState.isDeleted`).
2. **[LOW-2] Startup timezone cached in `AppContainer.clock` & `DatePickerDialog` edge cases** — **RESOLVED** (`DynamicSystemZoneClock`, disabled OK when `selectedDateMillis == null`, scrollable dialog content).
3. **[LOW-3] UI polish, dead `clearError()`, and unbounded inputs** — **RESOLVED** (centered empty-state copy, header spacing, conditional FAB, `clearError()` wired to Dismiss, `MAX_*_LENGTH` input caps). Non-blocking cosmetic note: `ObsoleteSdkInt` on `mipmap-anydpi-v26` remains as an intentional standard resource folder choice.

## 5. Remaining Risks

- No code review can guarantee total security. `casediary.db` uses standard app-private unencrypted SQLite (sandboxed on non-rooted Android devices; accessible on rooted devices).
- `app-release.apk` is locally debug-key signed for personal/emulator verification until proper release signing is set up outside the repository in Phase 10 (no keystore or password is committed).

## 6. Final Review Status (Pass 2)

**APPROVED FOR PHASE 1 COMMIT & PUSH**

---

# CaseDiary Phase 2 Code Review Report

## 1. Review Summary

An independent, read-only Senior Software Engineer and Security Auditor review (subagent `ab958f7b-c435-4264-858f-07d0e3335009`) inspected Phase 2 in `/Users/vibhoryadav/CaseDiary` against Phase 1 (`11deb45`) across two passes (Pass 1 review + Pass 2 post-fix verification).

**Architecture & Strengths Verified:**
- `CaseGrouping` cleanly classifies cases into `OVERDUE`, `TODAY`, `TOMORROW`, and `UPCOMING`, normalizes whitespace, filters case-insensitively by `title`, `clientName`, and `caseNumber`, and sorts deterministically by `(nextDate, id)`.
- `HomeScreen` displays a single primary `"Add case"` button across both empty and populated states, renders ordered sections, and refreshes date classification on `ON_RESUME`, `ACTION_DATE_CHANGED`, `ACTION_TIME_CHANGED`, `ACTION_TIMEZONE_CHANGED`, and `ACTION_TIME_TICK`.
- Zero `INTERNET` permissions, zero client logging, zero secrets, and `ContextCompat.RECEIVER_NOT_EXPORTED` verified.

## 2. Files Inspected

- Modified: `app/src/main/java/com/casediary/app/ui/CaseDiaryApp.kt`
- Removed (replaced by Home): `CaseListScreen.kt`, `CaseListViewModel.kt`, `CaseListViewModelTest.kt`
- Added: `domain/model/CaseGrouping.kt`, `ui/home/HomeViewModel.kt`, `ui/home/HomeScreen.kt`, `CaseGroupingTest.kt`, `HomeViewModelTest.kt`, `Phase2HomeUiTest.kt`
- Verified artifacts: unit test XMLs, `connectedDebugAndroidTest` XMLs, `lint-results-debug.txt`, `app-release.apk`.

## 3. Tests and Tools Actually Executed (Post-Fix Verification)

- `./gradlew testDebugUnitTest connectedDebugAndroidTest assembleDebug assembleRelease lintDebug --no-daemon`:
  - `testDebugUnitTest`: **19/19 passed** (`CaseGroupingTest`: 2, `HomeViewModelTest`: 3, `OfflineCaseRepositoryTest`: 3, `CaseDetailViewModelTest`: 3, `CaseFormViewModelTest`: 6, `DateFormattersTest`: 2; 0 failed, 0 skipped).
  - `connectedDebugAndroidTest` (`casediary_api35(AVD) - 15`): **5/5 passed** (`CaseDaoTest`: 1, `Phase1CasesUiTest`: 2, `Phase2HomeUiTest`: 2; 0 failed, 0 skipped).
  - `lintDebug`: **0 errors**, 40 warnings (39 dependency-update advisories + 1 `ObsoleteSdkInt`).
  - `assembleRelease`: R8-minified release APK built cleanly.
- Live ADB verification on `casediary_api35` with `app-release.apk`: verified `Overdue` (`28 Dec 2026`), `Today` (`30 Dec 2026`), and `Tomorrow` (`31 Dec 2026`) groups and survival across `am force-stop` and relaunch.

## 4. Findings Grouped by Severity & Resolution Status

### CRITICAL / HIGH
None found.

### MEDIUM
1. **[MEDIUM-1] Stale hidden search query after deleting last case (`HomeViewModel.kt`)** — **RESOLVED** (automatically resets `_searchQuery` and `SavedStateHandle` when `allCases.isEmpty()`).
2. **[MEDIUM-2] Foreground midnight rollover reliability (`HomeScreen.kt`)** — **RESOLVED** (added `Intent.ACTION_TIME_TICK` alongside `ACTION_DATE_CHANGED` / `ACTION_TIME_CHANGED` / `ACTION_TIMEZONE_CHANGED` and `ON_RESUME`).
3. **[MEDIUM-3] Asynchronous search `OutlinedTextField` state (`HomeViewModel.kt`, `HomeScreen.kt`)** — **RESOLVED** (exposed synchronous `searchQuery: StateFlow<String>` directly to `OutlinedTextField`).
4. **[MEDIUM-4] Unrecoverable home error state (`HomeViewModel.kt`, `HomeScreen.kt`)** — **RESOLVED** (added `retryTrigger` + `retry()` and `"Retry"` button).
5. **[MEDIUM-5] Accessibility/semantics gaps (`HomeScreen.kt`)** — **RESOLVED** (`label` on search field, merged `heading()` + count description on section headers, `onClickLabel` + date semantic descriptions on cards, `"Clear search"` button on empty search result).
6. **[MEDIUM-6] Test coverage gaps (`CaseGroupingTest.kt`, `HomeViewModelTest.kt`, `Phase2HomeUiTest.kt`)** — **RESOLVED** (added leap-year/whitespace/special-char tests, `SavedStateHandle` recreation, 120-char cap, `ZoneId` shift, retry, and strict card-under-header UI bounds assertions).

### LOW
1. **[LOW-1] Defensive `BroadcastReceiver` hardening (`HomeScreen.kt`)** — **RESOLVED** (action whitelist check and `runCatching { unregisterReceiver }`).
2. **[LOW-2] Search whitespace normalization (`CaseGrouping.kt`)** — **RESOLVED** (`normalizeQuery` collapses consecutive whitespace and sorts deterministically).
3. **[LOW-3] Missing `.imePadding()` on `HomeScreen`** — **RESOLVED**.
4. **[LOW-4] `FloatingActionButton` + `Row` vs `ExtendedFloatingActionButton`** — **NON-BLOCKING** (intentionally retained so accessibility/UI Automator exposes `"Add case"` cleanly without `NAF="true"`).

## 5. Remaining Risks

- Same local storage and debug-key release signing scope as Phase 1 (until Phase 10 release signing). No code review can guarantee the complete absence of defects.

## 6. Final Review Status (Pass 2)

**APPROVED FOR PHASE 2 COMMIT & PUSH**
