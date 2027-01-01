# CaseDiary Release Checklist

Generated from [master-app-build-checklist-for-claude.md](master-app-build-checklist-for-claude.md) for CaseDiary (`main` Chambers & All-Practice Lawyers upgrade, app `versionName 0.1.0` pre-`v0.2.0` release, offline Android app).

Every item is marked **Pass**, **Fail**, **Not applicable**, or **Not tested** strictly based on inspected code, unit tests (`77/77` across 18 suites), connected Android instrumentation tests (`35/35` on `casediary_api35`), Android Lint (`0` errors, `48` warnings across dependencies/resources), `apksigner` verification of the release-signed APK (`app-release.apk`), and live emulator/on-device verification.

---

## 1. UX & Animation Principles

| Item | Status | Reason |
| --- | --- | --- |
| **Squash & stretch** | Not applicable | CaseDiary is a calm legal diary utility; design rules specify restrained tactile motion (`Spring.DampingRatioNoBouncy`, `FastOutSlowInEasing`) rather than elastic cartoon distortion (`Motion.kt`). |
| **Anticipation wind-up** | Not applicable | Requires immediate response on frequent legal-diary actions rather than theatrical pre-action wind-ups. |
| **Staging the focus** | Pass | Single primary `+ Add case`/`Add matter` FAB on Home, royal header bar framing active date/practice focus, optional cause-list calendar strip, clear schedule headings (`Overdue`, `Today`, `Tomorrow`, `Upcoming`, `Closed`), and required-first matter creation (`HomeScreen.kt`, `CaseFormScreen.kt`). |
| **Pose to pose** | Not tested | Empty, populated, dialog, checklist, and `hearing_saved_feedback` UI states were tested in instrumentation (`Phase1`–`Phase12`), **but DB-error retry UI states (`home_retry_button`, `error_load_cases`, `error_load_case_details`) were tested only in ViewModel unit tests (`HomeViewModelTest`, `CaseDetailViewModelTest`, `CaseFormViewModelTest`) and not rendered in Compose instrumentation tests**. |
| **Follow through** | Not applicable | Intentional crisp stops using `Spring.DampingRatioNoBouncy` and `FastOutSlowInEasing` without overshoot bounce (`Motion.kt`). |
| **Slow in & slow out** | Pass | `CaseDiaryMotion.shortTween()`, `exitTween()`, `slideTween()`, and `colorMorphTween()` use `FastOutSlowInEasing`, and `tactilePressScale` uses `Spring.DampingRatioNoBouncy` (`Motion.kt`, verified in `DesignTokensTest.kt`). |
| **Moving in arcs** | Not applicable | Android screen transitions use predictable horizontal slide + fade (`CaseDiaryApp.kt`) rather than curved arc paths. |
| **Secondary action** | Pass | Saving a hearing/milestone update expands the `hearing_saved_feedback` banner with `LiveRegionMode.Polite` and scrolls `case_detail_list` cleanly to the top; checklist task toggles animate the completion progress bar (`CaseDetailScreen.kt`, `Phase7DesignAndMotionTest.kt`, `Phase11ChambersUpgradeTest.kt`). |
| **Snappy timing** | Pass | Transitions run at `220ms` enter/slide, `160ms` exit, and `260ms` palette morph (`DesignTokensTest.kt`). |
| **Exaggerated feedback** | Not applicable | Restrained legal-diary feedback (`hearing_saved_feedback` card, Snackbars, explicit confirmation dialogs) used instead of exaggerated effects. |
| **Solid drawing in 3D** | Not applicable | Flat 2D Material 3 layered cards (`Modifier.shadow` subtle row depth on opaque `Surface`s) without skeuomorphic 3D drawings. |
| **Overall appeal** | Pass | Verified visually across all 4 royal palettes, light/dark modes, English/Hindi modes, All-Practice 32 specializations, and `1.0x`/`2.0x` font scaling in emulator runs, physical device install, and `docs/screenshots/`. |
| **Fitts's law** | Pass | Bottom-right thumb-zone `+ Add case`/`Add matter` FAB and `>= 48.dp` touch targets verified across primary screens, fixed bottom Save CTA, calendar strip, dialogs, practice picker, and Settings (`Phase7DesignAndMotionTest.kt`, `Phase8AccessibilityTest.kt`, `Phase9LegalAndHonestyTest.kt`). |
| **Bigger hit areas** | Pass | Full-card clickables (`HomeCaseCard`), full-row `toggleable`/`selectable`/`SettingsNavigationRow` controls, searchable 32-area cards, and `>= 48.dp` touch bounds verified across primary actions, icon buttons, dialogs, and Settings (`Phase7`, `Phase8`, `Phase12`). |
| **Hick's law** | Pass | Home presents one main FAB (`Add case`/`Add matter`), compact search/calendar/filter controls; required fields appear first on Form with optional details tucked under **More details**; Settings organizes appearance, practice profile, reminders, privacy, and legal pages into clean cards. |
| **Miller's law** | Pass | Cases group into five bounded sections; notification summary caps expanded lines at 5 with `+N more` overflow (`ReminderComponentsTest.kt`); 32 practice areas group into 4 sectors in a searchable modal; legal docs chunk into cards. |
| **Doherty threshold** | Not tested | UI transitions use `160–260ms` tweens (`Motion.kt`) and small test Room datasets responded quickly during emulator runs, **but query/render latency under large databases (thousands of cases) and wall-clock `<400ms` frame timings were not benchmarked**. |
| **Postel's law** | Pass | Accepts varied international and Indian phone formats (`+1 415 555 0100`, `+91 98100 12345`, `09810012345`, `00...`, Unicode dashes/spaces, bidi marks) while storing normalized E.164 `+` format (`PhoneFormatterTest.kt`, `InputSanitizerTest.kt`); practice picker supports keyword search across 32 specialties. |
| **Jakob's law** | Pass | Standard Android Material 3 navigation (`TopAppBar` back arrow, bottom-right FAB, `DatePickerDialog`, confirmation `AlertDialog`, `Switch`, `ACTION_DIAL`, `ACTION_SEND`, and WhatsApp intent handoff). |
| **Frequency of use** | Pass | High-frequency tasks (calendar strip date selection, urgency/sector filters, search, opening matters, stage quick-chips, toggling checklist tasks, launching WhatsApp draft) execute immediately without blocking animation (`HomeScreen.kt`, `CaseDetailScreen.kt`, `Phase2HomeUiTest.kt`, `Phase11ChambersUpgradeTest.kt`). |
| **Origin awareness** | Fail | Inline feedback and expanding checklists/details animate in place, **whereas screen navigations from the `Add case`/`Add matter` FAB and case cards slide uniformly from the horizontal edge (`CaseDiaryApp.kt`) rather than animating from the tapped control's origin coordinates**. |
| **Staggering** | Not applicable | Home case cards render immediately (`animateItem()` only on reorder/filter transitions) without staggered initial entrance delays so daily schedules open instantaneously. |
| **Rubber banding** | Not tested | Uses Compose Foundation API 35 default overscroll behavior on `LazyColumn` and `verticalScroll`, **but boundary overscroll stretch physics were not explicitly verified or tested**. |
| **Von Restorff effect** | Pass | Four selectable royal palettes (`HeritageChambers`, `ModernCorporate`, `CleanLegalTech`, `BrutalistMonochrome`) pair calm neutral surfaces with high-contrast primary CTAs and reserved semantic status colors (`StatusUrgent*`, `StatusWarning*`, `StatusSafe*`, `StatusStage*` in `Color.kt`, verified in `DesignTokensTest.kt`). |
| **Interruptible motion** | Not tested | Compose `tween` / `Spring.DampingRatioNoBouncy` animations and `NavHost` transitions are coroutine-interruptible by architecture (`canPerformNavigation` prevents double-tap races), **but cancelling or redirecting an active animation mid-flight was not explicitly tested**. |
| **Peak-end rule** | Pass | Hearing/milestone update completion lands cleanly at the top of Matter Details with `"Hearing update saved."` feedback (`LiveRegionMode.Polite`), starter checklist actions emit clear snackbar confirmation, and destructive actions finish cleanly after explicit confirmation (`CaseDetailScreen.kt`). |

---

## 2. Anti-"AI Slop" / Anti-"Vibecoded" UI Rules

### Visuals & Styling

| Item | Status | Reason |
| --- | --- | --- |
| **No purple-to-blue gradients** | Pass | All 4 palettes in `Color.kt` (`HeritageChambers`, `ModernCorporate`, `CleanLegalTech`, `BrutalistMonochrome`) use flat solid color tokens in Light & Dark modes (`DesignTokensTest.kt` blocks Material baseline purple, `0` `Brush`/`Gradient` hits in `app/src/main/java/` and `app/src/main/res/`). |
| **No gradient hero text** | Pass | Headings and titles render in solid colors (`Type.kt`, `0` `Brush`/`Gradient` hits across source). |
| **No excessive glow** | Pass | Zero blur/glow `RenderEffect` or `.blur(` hits in `app/src/main/java/`; cards use subtle neutral elevation shadows via `Modifier.shadow(...)` rather than colored neon glows. |
| **No glossy blobs** | Pass | Solid neutral/ivory/slate/paper canvas backgrounds without decorative background blobs or dot-grids; only 3 clean vector icon drawables exist in `app/src/main/res/drawable*`. |
| **No pill badges above headlines** | Pass | `TopAppBar` headlines sit directly on solid royal header surfaces without eyebrow pill tags; status tags live inside case cards with crisp `6.dp` corners. |
| **No untouched shadcn components** | Not applicable | Native Android Jetpack Compose Material 3 app (not web/shadcn); all Material 3 color slots, extended colors, `6.dp` shapes, and 15 typography slots are explicitly customized (`Color.kt`, `Theme.kt`, `Type.kt`, `DesignTokensTest.kt`). |
| **No glassmorphism cards everywhere** | Pass | All cards and dialogs use opaque solid `Surface` / `CaseDiaryCard` fills (`Color.kt`, `Theme.kt`). |
| **No colored left-border cards** | Pass | Interactive and informational cards use uniform `1.dp` borders (`cardBorder` / `outlineVariant`), never colored side stripes (`CaseDiaryComponents.kt`). |
| **No grain texture over gradients** | Pass | Zero grain textures or gradient overlays in code or resources. |
| **One bright moment** | Pass | Each royal palette pairs restrained neutral surfaces with one primary accent, plus reserved semantic status badges (`Color.kt`, `DesignTokensTest.kt`). |

### Typography & Icons

| Item | Status | Reason |
| --- | --- | --- |
| **Don't use Inter font everywhere** | Pass | Uses Indian Type Foundry's bundled `Hind` typeface (`hind_regular.ttf`, `hind_medium.ttf`, `hind_semibold.ttf`, `SIL OFL 1.1`) across Latin and Devanagari (`Type.kt`). |
| **Don't pair Space Grotesk + Instrument Serif** | Pass | Uses a single unified `Hind` font family across all 15 `CaseDiaryTypography` roles (`Type.kt`, `DesignTokensTest.kt`). |
| **No serif italics for accent words** | Pass | Zero serif fonts or mixed italic accent spans in UI text (`Type.kt`). |
| **No tiny ALL CAPS labels everywhere** | Pass | Uses clear sentence-case type roles (`titleLarge`, `titleMedium`, `bodyLarge`, `bodyMedium`, `labelMedium`). |
| **No emojis in nav or headings** | Pass | Zero emojis in navigation labels, titles, or headings across `strings.xml` and `values-hi/strings.xml` (verified visually and across resources). |
| **Don't use Lucide icons everywhere blindly** | Pass | Uses standard Material Icons / Material Icons Extended strictly where functionally helpful (`ArrowBack`, `Settings`, `Add`, `Search`, `Clear`, `CalendarMonth`/`CalendarToday`, `Send`, `Close`, `CheckCircle`, `Share`, `WorkOutline`, etc.). |
| **No three icon boxes in a row** | Pass | Zero 3-column decorative icon grids exist in any screen. |

### Layout, Spacing & Motion

| Item | Status | Reason |
| --- | --- | --- |
| **Use a 4-point grid** | Pass | All `CaseDiarySpacing` dimensions (`4`, `8`, `12`, `16`, `24`, `32`, `48`, `56`, `64`, `96 dp`) are multiples of 4 dp (`Spacing.kt`, `DesignTokensTest.kt`). |
| **Don't center everything** | Pass | Forms, cards, sections, and legal text are left-aligned; centering is used only on empty states, calendar cells, and loading indicators. |
| **One main button** | Pass | Home has one FAB (`Add case`/`Add matter`); Form and Record Hearing have one fixed bottom Save button; Case Detail elevates `Record hearing`/`Record milestone` as sole filled `Button` (apart from outlined Delete/secondary actions). |
| **Avoid pill corners everywhere** | Pass | Buttons, cards, inputs, chips, and badges use crisp `6.dp`–`8.dp` corners (`CaseDiaryControlShape = RoundedCornerShape(6.dp)`, `CaseDiaryPillShape = RoundedCornerShape(6.dp)`) rather than pill shapes everywhere (`Theme.kt`, `DesignTokensTest.kt`, `docs/screenshots/`). |
| **No fade-in on scroll for every section** | Pass | Home lists, Form sections, and Legal document sections render immediately during scroll without per-section scroll-reveal fades (`HomeScreen.kt`, `LegalDocumentScreen.kt`). |
| **No cursor-following beam effects** | Not applicable | Touch-screen Android mobile app with no desktop cursor beam effects. |
| **No fading hover effects on buttons** | Not applicable | Touch-screen Android app using native Material ripple and `tactilePressScale` feedback instead of desktop mouse-hover fades. |
| **Stop unnecessary bouncing** | Pass | Zero idle/bouncing animations anywhere; `Motion.kt` uses `FastOutSlowInEasing` tweens and `Spring.DampingRatioNoBouncy`. |

### Copywriting & Content

| Item | Status | Reason |
| --- | --- | --- |
| **Say what it does** | Pass | Plain English and Hindi labels explain every field, practice sector, reminder state, WhatsApp handoff, offline share, and legal notice directly (`strings.xml`, `values-hi/strings.xml`). |
| **No hype words or generic buzzword copy** | Pass | Copy avoids promotional exaggeration across all in-app screens, draft policies, and `README.md`. |
| **Cards must say something** | Pass | Every card presents concrete matter fields, calendar status, preparation checklists, timeline records, settings controls, privacy facts, or licence details (`HomeScreen.kt`, `CaseDetailScreen.kt`, `LegalDocumentScreen.kt`). |
| **No em dashes everywhere** | Pass | Verified `0` em dashes (`—`) remain across `app/src/main/res/` and `README.md` (`grep -rn "—"` check after final edit). |
| **Low-contrast dark mode** | Pass | Dark color tokens across **all 4 royal palettes** meet WCAG AA text (`>= 4.5:1`) and WCAG 1.4.11 boundary/field-border (`>= 3.0:1`) contrast in `DesignTokensTest.kt` and dark-mode screenshots (`home_heritage_dark.png`). |
| **No stat banners** | Pass | Zero fabricated user counts, uptime claims, or metric banners exist anywhere in the app or `README.md`. |

---

## 3. Security & Pen-Test Hardening Checklist

| # | Item | Status | Reason |
| --- | --- | --- | --- |
| 1 | **HTTP/2 Rapid Reset** | Not applicable | Completely offline Android app; declares no `INTERNET` permission and runs no HTTP server (`AndroidManifest.xml`, merged release manifest verified). |
| 2 | **52-char username / Unicode normalization exploits (e.g., Unicode = SPOTIFY)** | Pass | No usernames or login accounts exist; `InputSanitizer` applies `Normalizer.Form.NFC`, strips disallowed/bidi control characters, avoids splitting surrogate pairs, and enforces max lengths on all diary/search/task fields (`InputSanitizerTest.kt`, `Phase4SafetyAndPrivacyTest.kt`). |
| 3 | **SAML bypass** | Not applicable | Offline single-user app with no authentication or SAML. |
| 4 | **nOAuth email spoof** | Not applicable | Offline app with no OAuth or login. |
| 5 | **GraphQL aliases** | Not applicable | Local Room SQLite storage only; no GraphQL endpoints. |
| 6 | **2FA code replay** | Not applicable | No accounts, OTPs, or 2FA flows. |
| 7 | **ReDoS regex** | Pass | User text sanitization (`InputSanitizer`) and phone parsing (`PhoneFormatter`) use linear character loops without complex regexes; `CaseGrouping.normalizeQuery` uses only trivial `Regex("\\s+")` (`Phase4SafetyAndPrivacyTest.kt`). |
| 8 | **JWT alg confusion** | Not applicable | No JWTs or auth tokens are issued or parsed. |
| 9 | **Request smuggling** | Not applicable | Offline app making zero HTTP requests or proxy calls (`no INTERNET` permission). |
| 10 | **Cache poisoning** | Not applicable | Offline app with no HTTP cache headers or web endpoints. |
| 11 | **Spoofed IP header** | Not applicable | Offline app processing no IP or HTTP headers. |
| 12 | **Views bypass RLS** | Not applicable | Local single-user Room SQLite database (`casediary.db` tables `cases`, `hearings`, `case_tasks`) in app-private storage; no Postgres/multi-tenant SQL views or RLS. |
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
| 1 | **Privacy policy** | Pass | Offline Privacy Policy screen opens from Settings in English and Hindi, marked as draft for lawyer review, accurately detailing local Room/preferences storage (`casediary.db`, practice/theme/reminder preferences), no `INTERNET` permission, `allowBackup="false"`, zero client log output, no SQLCipher passphrase, `POST_NOTIFICATIONS` on toggle, WhatsApp draft handoff, deletion, and contact (`Phase9LegalAndHonestyTest.kt`). |
| 2 | **Terms of service** | Pass | Offline Terms of Use screen opens from Settings in English and Hindi, marked as draft for lawyer review, stating manually entered hearing/milestone dates must be verified against official court or registry records, `18+` adult professional scope across all practice areas, Doze timing caveat, and Indian governing law (`Phase9LegalAndHonestyTest.kt`). |
| 3 | **Refund policy** | Not applicable | Completely free offline app with zero payments, subscriptions, or in-app purchases. |
| 4 | **Cookie policy** | Not applicable | Native offline Android app using no browser cookies or web tracking (`no INTERNET` permission). |
| 5 | **Cookie consent banner** | Not applicable | No cookies, analytics, or ad trackers exist in the app. |
| 6 | **Check form consents** | Pass | `POST_NOTIFICATIONS` is requested strictly upon explicit switch opt-in (default OFF, verified in `Phase5RemindersAndWhatsAppTest.kt`), destructive delete/close actions require explicit dialog confirmation, and WhatsApp/brief/cause-list shares require user confirmation in the target app; no marketing opt-in forms exist. |
| 7 | **Collect only needed data** | Pass | Only essential fields are required (`title`, `court`/`forum`, `nextDate`); `caseNumber`, `cnr`, `courtRoom`, `clientName`, `opposingCounsel`, `phone`, `stage`, `practiceSector`, `practiceArea`, `isUrgent`, `notes`, preparation tasks, and closing notes remain optional; zero telemetry/analytics/contacts access exist (`CaseFormViewModel.kt`, `Phase4SafetyAndPrivacyTest.kt`). |
| 8 | **Audit third-party SDKs** | Pass | Only Jetpack/AndroidX (including Material Icons Extended, Navigation, Room, WorkManager), Kotlin stdlib/coroutines/serialization-core, `annotations`, `jspecify`, Guava `listenablefuture` (Apache 2.0), and `Hind` font (`SIL OFL 1.1`) are bundled; zero ads/analytics/network SDKs, documented offline in `OpenSourceLicensesScreen.kt`. |
| 9 | **Remove dark patterns** | Pass | Destructive actions use clear neutral Cancel/Confirm dialogs, reminder toggle defaults OFF and handles refused/blocked permissions cleanly without nag loops, and no deceptive UI exists (`Phase5RemindersAndWhatsAppTest.kt`). |
| 10 | **No hidden fees** | Pass | Free app with zero billing permissions, paywalls, or upsells (`AndroidManifest.xml`, `app/build.gradle.kts`). |
| 11 | **No fake reviews** | Pass | Zero fabricated testimonials, ratings, bar endorsements, or reviews anywhere in app, legal pages, or `README.md`. |
| 12 | **No unsupported claims** | Pass | Explicitly discloses manual date entry requiring official court/registry verification, Android Doze delay caveat on 7:00 PM reminders, and lack of app-level SQLCipher DB encryption (`strings.xml`, `README.md`). |
| 13 | **Add alt text** | Pass | Meaningful controls carry explicit content descriptions (`Back`, `Settings`, `Clear search`, court/client/practice semantic summaries, date-picker/share action labels), while decorative icons inside labeled buttons set `contentDescription = null` (`Phase8AccessibilityTest.kt`, `Phase12AllPracticeLawyersTest.kt`). |
| 14 | **Fix color contrast** | Pass | Verified WCAG AA text (`>= 4.5:1`) and WCAG 1.4.11 non-text border (`>= 3.0:1`) contrast across **all 4 royal palettes** in both Light and Dark themes via `DesignTokensTest.kt` and emulator/device inspection. |
| 15 | **Keyboard navigation** | Not tested | `Tab`/`Shift+Tab`/`Alt+Tab`/`Enter` on `CaseFormScreen`, `RecordHearingScreen`, and Close Case `AlertDialog`, plus `Esc` dismissal on Close Case `AlertDialog` and `imePadding()` across `CaseDetailScreen` and `PracticeAreaPickerDialog`, are verified (`Phase8AccessibilityTest.kt`, `Phase12AllPracticeLawyersTest.kt`), **but `Tab` navigation across `HomeScreen`/`SettingsScreen`/`LegalDocumentScreen`, `Esc` on the other modals, and visual `visible focus states` inspection were not tested**. |
| 16 | **Business details** | Pass | Displays publisher name (`Vibhor Yadav`), verified contact email (`vibhor72008@gmail.com`), and country (`India`) with no phone number or street address per publisher instructions (`LegalDocumentScreen.kt`, `README.md`); commercial address `Not applicable` for individual free open-source publication (subject to lawyer review before formal store listing). |
| 17 | **Age consent for kids** | Not tested | Privacy Policy and Terms state CaseDiary is restricted to adult legal professionals (`18+`) and the offline app creates no accounts or child data collection, **but no interactive age-gating or DOB verification flow is implemented or tested**. |
| 18 | **Unsubscribe link** | Not applicable | Offline app sends zero emails (`no INTERNET permission` or email backend). |
| 19 | **License stock images** | Pass | Zero stock images are bundled; UI icons come from Apache-2.0 Material Icons and bundled `Hind` typeface includes copyright & full `SIL OFL 1.1` text in `app/src/main/assets/licenses/Hind-OFL.txt` and `OpenSourceLicensesScreen.kt` (verified in `Phase9LegalAndHonestyTest.kt` and signed release APK). |
| 20 | **Data deletion option** | Pass | Supports per-case/task deletion with confirmation (`CaseDetailScreen.kt`) and full **Delete all data** confirmation wiping SQLite records (`cases`, `hearings`, `case_tasks`) and preferences (`SettingsScreen.kt`), verified in `Phase1CasesUiTest.kt`, `Phase4SafetyAndPrivacyTest.kt`, and `Phase10ReleaseReadinessTest.kt`. |
