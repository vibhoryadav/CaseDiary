# CaseDiary Release Checklist

Generated from [master-app-build-checklist-for-claude.md](master-app-build-checklist-for-claude.md) for CaseDiary (`v0.1.0`, offline Android app).

Every item is marked **Pass**, **Fail**, **Not applicable**, or **Not tested** strictly based on inspected code, unit tests (`60/60`), connected Android instrumentation tests (`28/28` on `casediary_api35`), Android Lint (`0` errors, `0` code warnings), `apksigner` verification of the release-signed APK (`app-release.apk`), and live emulator verification.

---

## 1. UX & Animation Principles

| Item | Status | Reason |
| --- | --- | --- |
| **Squash & stretch** | Not applicable | CaseDiary is a calm legal diary utility; Phase 7 design rules specify short, restrained motion rather than elastic cartoon distortion (`Motion.kt`). |
| **Anticipation wind-up** | Not applicable | Phase 7 requires immediate response on frequent advocacy actions rather than theatrical pre-action wind-ups. |
| **Staging the focus** | Pass | Single primary `+ Add case` FAB on Home, clear schedule headings (`Overdue`, `Today`, `Tomorrow`, `Upcoming`, `Closed`), and visual focus on active dates (`HomeScreen.kt`, verified visually in `home_light.png` / `home_hindi_dark.png`). |
| **Pose to pose** | Not tested | Empty, populated, dialog, and `hearing_saved_feedback` UI states were tested in instrumentation (`Phase1`–`Phase10`), **but DB-error retry UI states (`home_retry_button`, `error_load_cases`, `error_load_case_details`) were tested only in ViewModel unit tests (`HomeViewModelTest`, `CaseDetailViewModelTest`, `CaseFormViewModelTest`) and not rendered in Compose instrumentation tests**. |
| **Follow through** | Not applicable | Intentional crisp motion stops without overshoot spring bounce (`Motion.kt`). |
| **Slow in & slow out** | Pass | `CaseDiaryMotion.shortTween()`, `exitTween()`, and `slideTween()` all use `FastOutSlowInEasing` (`Motion.kt`, verified in `DesignTokensTest.kt`). |
| **Moving in arcs** | Not applicable | Android screen transitions use predictable horizontal slide + fade (`CaseDiaryApp.kt`) rather than curved arc paths. |
| **Secondary action** | Pass | Saving a hearing update expands the `hearing_saved_feedback` banner with `LiveRegionMode.Polite` and scrolls `case_detail_list` cleanly to the top (`CaseDetailScreen.kt`, verified in `Phase7DesignAndMotionTest.kt`). |
| **Snappy timing** | Pass | Transitions run at `200ms` enter/slide and `160ms` exit (`<= 300ms` enforced by `DesignTokensTest.kt`). |
| **Exaggerated feedback** | Not applicable | Restrained legal-diary feedback (`hearing_saved_feedback` card, Snackbars, explicit confirmation dialogs) used instead of exaggerated effects per Phase 7. |
| **Solid drawing in 3D** | Not applicable | Flat/outlined Material 3 2D surfaces (`OutlinedCard`, `Surface`) without skeuomorphic 3D depth or shadows. |
| **Overall appeal** | Pass | Verified visually across light/dark themes, English/Hindi modes, and `1.0x`/`2.0x` font scaling in emulator runs and captured release screenshots (`docs/screenshots/`). |
| **Fitts's law** | Pass | Bottom-right thumb-zone `+ Add case` FAB and full-width `>= 48.dp` action buttons/links verified across primary screens, dialogs, date pickers, and Settings (`Phase7DesignAndMotionTest.kt`, `Phase9LegalAndHonestyTest.kt`). |
| **Bigger hit areas** | Pass | Full-card clickables (`HomeCaseCard`), full-row `toggleable`/`selectable`/`SettingsNavigationRow` controls, and `>= 48.dp` touch bounds verified across primary actions, icon buttons, dialogs, and Settings legal links (`Phase7DesignAndMotionTest.kt`, `Phase9LegalAndHonestyTest.kt`). |
| **Hick's law** | Pass | Home presents one main CTA (`Add case`) plus search; Case Detail surfaces scoped actions; Settings organizes choices into four clean cards. |
| **Miller's law** | Pass | Cases group into five bounded sections; notification summary caps expanded lines at 5 with `+N more` overflow summary (`ReminderComponentsTest.kt`); legal docs chunk into 5 cards. |
| **Doherty threshold** | Not tested | UI transitions use `160–200ms` tweens (`Motion.kt`) and small test Room datasets (1–6 cases) responded quickly during emulator runs, **but query/render latency under large databases (thousands of cases) and wall-clock `<400ms` frame timings were not benchmarked**. |
| **Postel's law** | Pass | Accepts varied Indian/international phone formats (`9810012345`, `09810012345`, `+91 98100 12345`, `00...`, Unicode dashes/spaces, bidi marks) and whitespace while storing normalized E.164 `+` format (`PhoneFormatterTest.kt`, `InputSanitizerTest.kt`). |
| **Jakob's law** | Pass | Standard Android Material 3 navigation (`TopAppBar` back arrow, bottom-right FAB, `DatePickerDialog`, confirmation `AlertDialog`, `Switch`, and WhatsApp intent handoff). |
| **Frequency of use** | Pass | High-frequency tasks (typing, search filtering, opening cases, toggling settings, launching WhatsApp draft) execute immediately without blocking animation (`HomeScreen.kt`, `Phase2HomeUiTest.kt`). |
| **Origin awareness** | Fail | Inline `hearing_saved_feedback` and Settings error banners expand in place, **whereas screen navigations from the `Add case` FAB and case cards slide uniformly from the right edge (`CaseDiaryApp.kt`) rather than animating from the tapped control's origin coordinates**. |
| **Staggering** | Not applicable | Home case cards render immediately without staggered per-item entrance delays so daily schedules open instantaneously. |
| **Rubber banding** | Not tested | Uses Compose Foundation API 35 default overscroll behavior on `LazyColumn` and `verticalScroll`, **but boundary overscroll stretch physics were not explicitly verified or tested**. |
| **Von Restorff effect** | Pass | Single Navy accent (`PrimaryNavy`) highlights primary actions and active date pills while keeping surrounding cards and text neutral (`Color.kt`, `DesignTokensTest.kt`). |
| **Interruptible motion** | Not tested | Compose `tween` animations and `NavHost` transitions are coroutine-interruptible by architecture (`canPerformNavigation` prevents double-tap races), **but cancelling or redirecting an active animation mid-flight was not explicitly tested**. |
| **Peak-end rule** | Pass | Hearing update completion lands cleanly at the top of Case Details with `"Hearing update saved."` feedback (`LiveRegionMode.Polite`), and destructive actions finish cleanly after explicit confirmation (`CaseDetailScreen.kt`, `Phase7DesignAndMotionTest.kt`). |

---

## 2. Anti-"AI Slop" / Anti-"Vibecoded" UI Rules

### Visuals & Styling

| Item | Status | Reason |
| --- | --- | --- |
| **No purple-to-blue gradients** | Pass | `CaseDiaryLightColorScheme`, `CaseDiaryDarkColorScheme`, and vector drawables define flat Navy + neutral slate/gray colors (`Color.kt`, `DesignTokensTest.kt`, `res/drawable/*.xml` inspected, 0 `Brush`/`Gradient` hits in source). |
| **No gradient hero text** | Pass | Headings and titles render in solid colors (`Type.kt`, `0` `Brush`/`Gradient` hits across `app/src/main/java/`). |
| **No excessive glow** | Pass | Zero blur/glow shadows (`0` `RenderEffect`/`blur`/`shadow` hits in `app/src/main/java/`); flat outlined Material 3 cards. |
| **No glossy blobs** | Pass | Solid canvas backgrounds (`#F8FAFC` light / `#0D1117` dark) with only 3 geometric XML drawables (`res/drawable/*.xml` inspected) and zero background blobs. |
| **No pill badges above headlines** | Pass | `TopAppBar` headlines sit directly on clean app bar surfaces without eyebrow pill tags. |
| **No untouched shadcn components** | Not applicable | Native Android Jetpack Compose Material 3 app (not web/shadcn); all 29 Material 3 color slots and 15 typography slots are explicitly customized (`Theme.kt`, `Type.kt`, `DesignTokensTest.kt`). |
| **No glassmorphism cards everywhere** | Pass | All cards and dialogs use opaque solid `Surface`/`OutlinedCard` fills (`Color.kt`, `Theme.kt`). |
| **No colored left-border cards** | Pass | Interactive and informational `OutlinedCard`s use uniform 1 dp borders (`caseDiaryInteractiveCardBorder` / `outlineVariant`), never colored side stripes. |
| **No grain texture over gradients** | Pass | Zero grain textures or gradient overlays in code or resources. |
| **One bright moment** | Pass | Single accent color (`PrimaryNavy`) reserved for primary CTAs and key schedule affordances (`Color.kt`, `DesignTokensTest.kt`). |

### Typography & Icons

| Item | Status | Reason |
| --- | --- | --- |
| **Don't use Inter font everywhere** | Pass | Uses Indian Type Foundry's bundled `Hind` typeface (`hind_regular.ttf`, `hind_medium.ttf`, `hind_semibold.ttf`, `SIL OFL 1.1`) across Latin and Devanagari (`Type.kt`). |
| **Don't pair Space Grotesk + Instrument Serif** | Pass | Uses a single unified `Hind` font family across all 15 `CaseDiaryTypography` roles (`Type.kt`, `DesignTokensTest.kt`). |
| **No serif italics for accent words** | Pass | Zero serif fonts or mixed italic accent spans in UI text (`Type.kt`). |
| **No tiny ALL CAPS labels everywhere** | Pass | Uses clear sentence-case type roles (`titleLarge`, `titleMedium`, `bodyLarge`, `bodyMedium`, `labelMedium`). |
| **No emojis in nav or headings** | Pass | Zero emojis in navigation labels, titles, or headings across `strings.xml` and `values-hi/strings.xml` (inspected directly and verified visually). |
| **Don't use Lucide icons everywhere blindly** | Pass | Uses standard Material Icons strictly where functionally helpful (`ArrowBack`, `Settings`, `Add`, `Search`, `Clear`, `CalendarToday`, `Send`, `Close`, `CheckCircle`, `KeyboardArrowRight`). |
| **No three icon boxes in a row** | Pass | Zero 3-column decorative icon grids exist in any screen. |

### Layout, Spacing & Motion

| Item | Status | Reason |
| --- | --- | --- |
| **Use a 4-point grid** | Pass | All `CaseDiarySpacing` dimensions (`4`, `8`, `12`, `16`, `24`, `32`, `48`, `56`, `64`, `96 dp`) are multiples of 4 dp (`Spacing.kt`, `DesignTokensTest.kt`). |
| **Don't center everything** | Pass | Forms, cards, sections, and legal text are left-aligned; centering is used only on empty states and loading indicators. |
| **One main button** | Pass | Home has one FAB (`Add case`); Form and Record Hearing have one Save button; Case Detail elevates `Record hearing` as sole `Button` (apart from destructive Delete). |
| **Avoid pill corners everywhere** | Pass | Cards, inputs, dialogs, and date chips use moderate Material 3 rounded shapes rather than full pills across every container (`docs/screenshots/`). |
| **No fade-in on scroll for every section** | Pass | Home lists and legal document sections render immediately during scroll without per-section scroll-reveal fades (`HomeScreen.kt`, `LegalDocumentScreen.kt`). |
| **No cursor-following beam effects** | Not applicable | Touch-screen Android mobile app with no desktop cursor beam effects. |
| **No fading hover effects on buttons** | Not applicable | Touch-screen Android app using native Material ripple feedback instead of desktop mouse-hover fades. |
| **Stop unnecessary bouncing** | Pass | Zero idle/bouncing animations anywhere; all transitions use `FastOutSlowInEasing` tweens (`Motion.kt`). |

### Copywriting & Content

| Item | Status | Reason |
| --- | --- | --- |
| **Say what it does** | Pass | Plain English and Hindi labels explain every field, reminder state, WhatsApp handoff, and legal notice directly (`strings.xml`, `values-hi/strings.xml`). |
| **No hype words or generic buzzword copy** | Pass | Copy avoids promotional exaggeration across all in-app screens, draft policies, and `README.md`. |
| **Cards must say something** | Pass | Every card presents concrete case fields, hearing history, settings controls, privacy facts, or licence details (`HomeScreen.kt`, `CaseDetailScreen.kt`, `LegalDocumentScreen.kt`). |
| **No em dashes everywhere** | Pass | Verified `0` em dashes (`—`) remain across `app/src/main/res/` and `README.md` (`grep -rn "—"` check after final edit). |
| **Low-contrast dark mode** | Pass | Dark color tokens meet WCAG AA text (`>= 4.5:1`) and WCAG 1.4.11 boundary (`>= 3.0:1`) contrast in `DesignTokensTest.kt` and dark-mode screenshots (`home_hindi_dark.png`). |
| **No stat banners** | Pass | Zero fabricated user counts, uptime claims, or metric banners exist anywhere in the app or `README.md`. |

---

## 3. Security & Pen-Test Hardening Checklist

| # | Item | Status | Reason |
| --- | --- | --- | --- |
| 1 | **HTTP/2 Rapid Reset** | Not applicable | Completely offline Android app; declares no `INTERNET` permission and runs no HTTP server (`AndroidManifest.xml`, merged release manifest verified). |
| 2 | **52-char username / Unicode normalization exploits (e.g., Unicode = SPOTIFY)** | Pass | No usernames or login accounts exist; `InputSanitizer` applies `Normalizer.Form.NFC`, strips disallowed/bidi control characters, avoids splitting surrogate pairs, and enforces max lengths on all 9 diary/search fields (`InputSanitizerTest.kt`, `Phase4SafetyAndPrivacyTest.kt`). |
| 3 | **SAML bypass** | Not applicable | Offline single-user app with no authentication or SAML. |
| 4 | **nOAuth email spoof** | Not applicable | Offline app with no OAuth or login. |
| 5 | **GraphQL aliases** | Not applicable | Local Room SQLite storage only; no GraphQL endpoints. |
| 6 | **2FA code replay** | Not applicable | No accounts, OTPs, or 2FA flows. |
| 7 | **ReDoS regex** | Pass | User text sanitization (`InputSanitizer`) and phone parsing (`PhoneFormatter`) use linear character loops without complex regexes; `CaseGrouping.normalizeQuery` uses only trivial `Regex("\\s+")` (`Phase4SafetyAndPrivacyTest.kt`). |
| 8 | **JWT alg confusion** | Not applicable | No JWTs or auth tokens are issued or parsed. |
| 9 | **Request smuggling** | Not applicable | Offline app making zero HTTP requests or proxy calls (`no INTERNET` permission). |
| 10 | **Cache poisoning** | Not applicable | Offline app with no HTTP cache headers or web endpoints. |
| 11 | **Spoofed IP header** | Not applicable | Offline app processing no IP or HTTP headers. |
| 12 | **Views bypass RLS** | Not applicable | Local single-user Room SQLite database (`casediary.db`) in app-private storage; no Postgres/multi-tenant SQL views or RLS. |
| 13 | **Math.random tokens** | Not applicable | Generates no security tokens, session IDs, OTPs, or secrets in code. |
| 14 | **Timing attack** | Not applicable | Validates no secrets, passwords, HMACs, or authentication tokens. |
| 15 | **Padding oracle** | Not applicable | Performs no network crypto or padding-error responses (local `casediary.db` relies on OS sandbox; Privacy Policy honestly notes DB has no separate app passphrase and advises screen lock). |
| 16 | **Prototype pollution** | Not applicable | Pure Kotlin/Android codebase without JavaScript objects or untrusted JSON dynamic merging. |
| 17 | **Template injection** | Not applicable | Native Compose UI using Android typed string resources (`strings.xml`); no server-side or HTML template engine. |
| 18 | **XXE file read** | Not applicable | Parses zero user/external XML inputs (`AndroidManifest.xml`, `strings.xml`, `backup_rules.xml`, `data_extraction_rules.xml`, and `locales_config.xml` are compile-time static resources only). |
| 19 | **WebSocket hijack** | Not applicable | Offline app using no WebSockets (`no INTERNET` permission). |

---

## 4. Legal, Accessibility & Compliance Checklist

| # | Item | Status | Reason |
| --- | --- | --- | --- |
| 1 | **Privacy policy** | Pass | Offline Privacy Policy screen opens from Settings in English and Hindi, marked as draft for lawyer review, accurately detailing local Room/preferences storage, no `INTERNET` permission, `allowBackup="false"`, zero client log output, no SQLCipher passphrase, `POST_NOTIFICATIONS` on toggle, WhatsApp draft handoff, deletion, and contact (`Phase9LegalAndHonestyTest.kt`). |
| 2 | **Terms of service** | Pass | Offline Terms of Use screen opens from Settings in English and Hindi, marked as draft for lawyer review, stating manually entered hearing dates must be verified against official court records, `18+` adult professional scope, Doze timing caveat, and Indian governing law (`Phase9LegalAndHonestyTest.kt`). |
| 3 | **Refund policy** | Not applicable | Completely free offline app with zero payments, subscriptions, or in-app purchases. |
| 4 | **Cookie policy** | Not applicable | Native offline Android app using no browser cookies or web tracking (`no INTERNET` permission). |
| 5 | **Cookie consent banner** | Not applicable | No cookies, analytics, or ad trackers exist in the app. |
| 6 | **Check form consents** | Pass | `POST_NOTIFICATIONS` is requested strictly upon explicit switch opt-in (default OFF, verified in `Phase5RemindersAndWhatsAppTest.kt`), destructive delete/close actions require explicit dialog confirmation, and WhatsApp messaging opens a draft requiring user review and Send; no marketing opt-in forms exist. |
| 7 | **Collect only needed data** | Pass | Only essential diary fields are required (`title`, `caseNumber`, `court`, `clientName`, `nextDate`); `cnr`, `phone`, `notes`, and closing notes remain optional, zero telemetry/analytics/contacts access exist (`Phase4SafetyAndPrivacyTest.kt`). |
| 8 | **Audit third-party SDKs** | Pass | Audited `:app:dependencies --configuration releaseRuntimeClasspath` and POM metadata: only Jetpack/AndroidX, Kotlin stdlib/coroutines/serialization-core, `annotations`, `jspecify`, Guava `listenablefuture` (Apache 2.0), and `Hind` font (SIL OFL 1.1) are bundled; zero ads/analytics/network SDKs, documented offline in `OpenSourceLicensesScreen.kt`. |
| 9 | **Remove dark patterns** | Pass | Destructive actions use clear neutral Cancel/Confirm dialogs, reminder toggle defaults OFF and handles refused/blocked permissions cleanly without nag loops, and no deceptive UI exists (`Phase5RemindersAndWhatsAppTest.kt`). |
| 10 | **No hidden fees** | Pass | Free app with zero billing permissions, paywalls, or upsells (`AndroidManifest.xml`, `build.gradle.kts`). |
| 11 | **No fake reviews** | Pass | Zero fabricated testimonials, ratings, bar endorsements, or reviews anywhere in app, legal pages, or `README.md`. |
| 12 | **No unsupported claims** | Pass | Explicitly discloses manual date entry requiring official court-record verification, Android Doze delay caveat on 7:00 PM reminders, and lack of app-level SQLCipher DB encryption (`strings.xml`, `README.md`). |
| 13 | **Add alt text** | Pass | Meaningful controls carry explicit content descriptions (`Back`, `Settings`, `Clear search`, court/client semantic summaries, date-picker action labels), while decorative icons inside labeled buttons set `contentDescription = null` (`Phase8AccessibilityTest.kt`). |
| 14 | **Fix color contrast** | Pass | Verified WCAG AA text (`>= 4.5:1`) and WCAG 1.4.11 non-text border (`>= 3.0:1`) contrast in both Light and Dark themes via `DesignTokensTest.kt` and emulator screenshot inspection. |
| 15 | **Keyboard navigation** | Not tested | `Tab`/`Shift+Tab`/`Alt+Tab`/`Enter` on `CaseFormScreen`, `RecordHearingScreen`, and Close Case `AlertDialog`, plus `Esc` dismissal on Close Case `AlertDialog` are verified (`Phase8AccessibilityTest.kt`, `verify_phase8.py`), **but `Tab` navigation across `HomeScreen`/`SettingsScreen`/`LegalDocumentScreen`, `Esc` on the other 6 modals, and visual `visible focus states` inspection were not tested**. |
| 16 | **Business details** | Pass | Displays publisher name (`Vibhor Yadav`), verified contact email (`vibhor72008@gmail.com`), and country (`India`) with no phone number or street address per publisher instructions (`LegalDocumentScreen.kt`, `README.md`); commercial address `Not applicable` for individual free open-source publication (subject to lawyer review before formal store listing). |
| 17 | **Age consent for kids** | Not tested | Privacy Policy and Terms state CaseDiary is restricted to adult legal professionals (`18+`) and the offline app creates no accounts or child data collection, **but no interactive age-gating or DOB verification flow is implemented or tested**. |
| 18 | **Unsubscribe link** | Not applicable | Offline app sends zero emails (`no INTERNET permission` or email backend). |
| 19 | **License stock images** | Pass | Zero stock images are bundled; UI icons come from Apache-2.0 Material Icons and bundled `Hind` typeface includes copyright & full `SIL OFL 1.1` text in `app/src/main/assets/licenses/Hind-OFL.txt` and `OpenSourceLicensesScreen.kt` (verified in `Phase9LegalAndHonestyTest.kt` and signed release APK). |
| 20 | **Data deletion option** | Pass | Supports per-case deletion with confirmation (`CaseDetailScreen.kt`) and full **Delete all data** confirmation wiping SQLite records and preferences (`SettingsScreen.kt`), verified in `Phase1CasesUiTest.kt`, `Phase4SafetyAndPrivacyTest.kt`, and `Phase10ReleaseReadinessTest.kt`. |
