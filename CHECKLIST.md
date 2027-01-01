# CaseDiary Release Checklist

Generated from [master-app-build-checklist-for-claude.md](master-app-build-checklist-for-claude.md) for CaseDiary (`v0.2.0`, `versionCode 2`, offline Android app).

Every item is marked **Pass**, **Fail**, **Not applicable**, or **Not tested** strictly based on inspected code, JVM unit tests (`testDebugUnitTest`), connected Android instrumentation tests (`connectedDebugAndroidTest` on `casediary_api35`), Android Lint, `apksigner` verification of `app-release.apk`, and manual/screenshot inspection. Any item where any part of the existing or new Chambers / All-Practice features was not directly verified is marked **Not tested** (or **Fail** if broken).

---

## 1. UX & Animation Principles

| Item | Status | Reason |
| --- | --- | --- |
| **Squash & stretch** | Not applicable | CaseDiary is a calm legal diary utility; `Motion.kt` uses restrained tactile transitions (`Spring.DampingRatioNoBouncy`, `FastOutSlowInEasing`) rather than elastic distortion. |
| **Anticipation wind-up** | Not applicable | Direct response on frequent diary actions is required rather than pre-action wind-ups. |
| **Staging the focus** | Not tested | Core schedule groups, required-first form, calendar toggle, Urgent/Court filters, and M&A matter focus ran in `Phase1`, `Phase2`, `Phase11`, and `Phase12`, **but the adaptive empty-state prompt (`empty_home_subtitle_matter`) and `"Sector only"` picker focus path were not rendered/tested in UI instrumentation**. |
| **Pose to pose** | Not tested | Empty, populated, dialog, checklist, and `hearing_saved_feedback` states ran in instrumentation, **but DB-error retry UI states (`home_retry_button`, `error_load_cases`, `error_load_case_details`) and `CaseDetailScreen` error snackbars (`error_add_task`, `error_toggle_urgent`) were tested in ViewModel unit tests only and not rendered in Compose instrumentation**. |
| **Follow through** | Not applicable | `Motion.kt` uses `Spring.DampingRatioNoBouncy` and `FastOutSlowInEasing` for crisp stops without overshoot bounce. |
| **Slow in & slow out** | Not tested | `Motion.kt` defines `FastOutSlowInEasing` on `shortTween()`, `exitTween()`, `colorMorphTween()`, and `slideTween()`, plus `Spring.DampingRatioNoBouncy` on `tactilePressScale`, **but frame-by-frame motion trajectories for palette color morphing, checklist progress fill, and press scaling were not instrumented at runtime**. |
| **Moving in arcs** | Not applicable | Screen transitions use predictable horizontal slide + fade (`CaseDiaryApp.kt`) rather than curved arc paths. |
| **Secondary action** | Not tested | Saving a hearing expands `hearing_saved_feedback` with `LiveRegionMode.Polite` (`Phase7`), applying starter tasks triggers a snackbar (`Phase12`), and checklist task toggles update counts (`Phase11`), **but the animated checklist completion progress bar fill, duplicate/error snackbar paths, and share/dial handoff confirmations were not explicitly verified in Compose tests**. |
| **Snappy timing** | Not tested | Motion constants (`220ms` enter/slide, `160ms` exit, `260ms` palette color morph, `2800ms` feedback banner) are asserted in `DesignTokensTest.motionDurationsStayShortAndResponsive`, **but runtime frame timings across ~54 animated color slots (`Theme.kt:206-277`) and `tactilePressScale` spring settling were not measured on-device**. |
| **Exaggerated feedback** | Not applicable | Restrained legal-diary feedback (`hearing_saved_feedback`, Snackbars, explicit confirmation dialogs) used instead of exaggerated effects. |
| **Solid drawing in 3D** | Not applicable | Flat 2D Material 3 layered surfaces (`Modifier.shadow` subtle row depth on opaque `Surface`s) without skeuomorphic 3D drawings. |
| **Overall appeal** | Not tested | `Heritage Chambers` (Light/Dark), `Modern Corporate` (Light), `PracticeAreaPickerDialog`, M&A Form, and M&A Detail/Checklist screenshots were visually inspected (`docs/screenshots/`), **but `Clean Legal-Tech` and `Brutalist Monochrome` palettes, `Modern Corporate` Dark, dark-mode `CaseDetail`/`RecordHearing`/`Settings`/`PracticeAreaPickerDialog` screens, and the remaining 28 specialty views were not visually inspected**. |
| **Fitts's law** | Not tested | Original core buttons/FAB/dialogs (`Phase7`, `Phase9`) and `calendar_toggle_button` (`Phase11`) pass `>= 48.dp` bounds assertions, **but newer Chambers & All-Practice interactive controls (`share_cause_list_button`, calendar day cells, `share_brief_button`, `call_client_button`, `copy_cnr`, `copy_case_number`, `toggle_urgent_button`, checklist task delete icons, stage/outcome/filter/sector chips, palette cards, mode buttons, and `PracticeAreaPickerDialog` `"Sector only"`/area rows) were not measured for `>= 48.dp` bounds in instrumentation tests**. |
| **Bigger hit areas** | Not tested | `HomeCaseCard`, `calendar_toggle_button`, primary actions, and core Settings rows pass `>= 48.dp` assertions (`Phase7`, `Phase11`), **but newer clickable surfaces (`PracticeAreaPickerDialog` cards/chips, palette cards, mode buttons, `share_brief`/`call_client`/`copy_*`, and stage/outcome chips) were not checked for minimum touch bounds in tests**. |
| **Hick's law** | Not tested | Layout structure (`HomeScreen`, required-first `CaseFormScreen` + `"More details"`, scoped `CaseDetailScreen`, 4-card `SettingsScreen`, grouped `PracticeAreaPickerDialog`) was inspected in source, **but `"More details"` edit auto-expansion across all new optional fields (`courtRoom`, `opposingCounsel`, `stage`, `practiceArea`, `isUrgent`) and resetting back to `General` in UI were not exercised across all branches in instrumentation**. |
| **Miller's law** | Fail | Cases group into 5 bounded sections, notification summary caps at 5 lines (`ReminderComponentsTest.kt`), and legal notices chunk into bounded cards, **however `BUSINESS_FINANCE_TECH` presents 10 practice areas and `HomeFilterChipsRow` renders every distinct court in `summary.courts` unbounded in a single `horizontalScroll` row alongside up to 10 mode/sector chips (`HomeScreen.kt:885-895`)**. |
| **Doherty threshold** | Not tested | Small Room test datasets responded quickly during emulator runs, **but query/render latency under large databases (thousands of cases/tasks) and wall-clock `<400ms` frame timings were not benchmarked**. |
| **Postel's law** | Not tested | `PhoneFormatterTest`, `InputSanitizerTest`, and keyword searches (`Admiralty`, `Mergers`, `अपील`) pass, **but international phone input (`+1 415 555 0100`) end-to-end from live `CaseFormScreen` UI into WhatsApp drafts and keyword search across all 32 specialties in UI were not tested in Android instrumentation**. |
| **Jakob's law** | Not tested | Core Android `TopAppBar`, `DatePickerDialog`, `AlertDialog`, `Switch`, and WhatsApp intent handoff ran in `Phase1`–`Phase10`, **but the new `ACTION_SEND` chooser (`share_cause_list_button`, `share_brief_button`), `ACTION_DIAL` (`call_client_button`), and clipboard `Copy CNR`/`Copy case no.` system intents/clipboard writes were not invoked or verified in instrumentation tests**. |
| **Frequency of use** | Not tested | `add_case_fab`, calendar date selection, Urgent/Court/Sector filters, stage/outcome chips, starter checklist button, and task toggle ran in `Phase11`/`Phase12`, **but `Share cause list`, `Share brief`, `Call client`, `Copy CNR`/`Copy case no.`, and calendar date deselection / empty-day behavior were not exercised in instrumentation tests**. |
| **Origin awareness** | Fail | Inline feedback and expanding sections animate in place, **whereas screen transitions in `CaseDiaryApp.kt` slide uniformly from the horizontal edge rather than animating from the tapped control's origin coordinates**. |
| **Staggering** | Not applicable | Home case cards render immediately (`animateItem()` applies on list updates) without staggered entrance delays so daily schedules open instantaneously. |
| **Rubber banding** | Not tested | Uses Compose Foundation API 35 default overscroll behavior on `LazyColumn` and `verticalScroll`, **but boundary overscroll stretch physics across lists and pickers were not explicitly verified or tested**. |
| **Von Restorff effect** | Not tested | `DesignTokensTest` mathematically checks contrast and reserved semantic risk/status containers (`StatusUrgent*`, `StatusWarning*`, `StatusSafe*`, `StatusStage*`) across all 4 royal palettes in Light & Dark modes, **but `Clean Legal-Tech`, `Brutalist Monochrome`, and `Modern Corporate` Dark screens were not visually inspected**. |
| **Interruptible motion** | Not tested | Architecture uses coroutine-interruptible `tween` and `Spring.DampingRatioNoBouncy` specs with navigation double-tap guards, **but mid-flight cancellation/redirection of palette color morphing, `animateItem()`, `tactilePressScale`, and checklist progress animations was not explicitly tested**. |
| **Peak-end rule** | Not tested | `hearing_saved_feedback` (`Phase7`), `Starter checklist tasks added.` (`Phase12`), and Delete/Close confirmations (`Phase1`, `Phase8`, `Phase10`) ran cleanly, **but completion snackbars/effects for `Copy CNR`/`Copy case no.`, `Share brief`/`Share cause list` chooser flows, and checklist DB error snackbars were not tested in instrumentation**. |

---

## 2. Anti-"AI Slop" / Anti-"Vibecoded" UI Rules

### Visuals & Styling

| Item | Status | Reason |
| --- | --- | --- |
| **No purple-to-blue gradients** | Pass | `Color.kt` defines solid flat tokens for all 4 royal palettes in Light & Dark modes (`DesignTokensTest.kt` blocks Material baseline purple `#6750A4`; `0` `Brush`/`Gradient` hits across `app/src/main/java/` and `app/src/main/res/`). |
| **No gradient hero text** | Pass | Headings and titles render in solid colors (`Type.kt`, `0` `Brush`/`Gradient` hits across Kotlin sources). |
| **No excessive glow** | Pass | Zero blur/glow `RenderEffect` or `.blur(` hits in `app/src/main/java/`; case cards use subtle neutral elevation shadows via `Modifier.shadow(...)` rather than colored neon glow. |
| **No glossy blobs** | Pass | Solid canvas backgrounds without decorative background blobs or dot-grids; only 3 clean vector icon drawables exist in `app/src/main/res/drawable*`. |
| **No pill badges above headlines** | Pass | `TopAppBar` headlines sit directly on solid royal header bars without eyebrow pill tags; status tags live inside cards with crisp `6.dp` corners. |
| **No untouched shadcn components** | Not applicable | Native Android Jetpack Compose Material 3 app (not web/shadcn); all Material 3 color slots, extended colors, `6.dp` shapes, and 15 typography slots are explicitly customized (`Color.kt`, `Theme.kt`, `Type.kt`, `DesignTokensTest.kt`). |
| **No glassmorphism cards everywhere** | Pass | All cards and dialogs use opaque solid `Surface` / `CaseDiaryCard` fills (`Color.kt`, `Theme.kt`). |
| **No colored left-border cards** | Pass | Interactive and informational cards use uniform `1.dp` borders (`cardBorder` / `outlineVariant`), never colored side stripes (`CaseDiaryComponents.kt`). |
| **No grain texture over gradients** | Pass | Zero grain textures or gradient overlays in code or resources. |
| **One bright moment** | Pass | Each royal palette pairs restrained neutral surfaces with one primary accent and reserved semantic risk/status badges (`Color.kt`, `DesignTokensTest.kt`). |

### Typography & Icons

| Item | Status | Reason |
| --- | --- | --- |
| **Don't use Inter font everywhere** | Pass | Uses Indian Type Foundry's bundled `Hind` typeface (`hind_regular.ttf`, `hind_medium.ttf`, `hind_semibold.ttf`, `SIL OFL 1.1`) across Latin and Devanagari (`Type.kt`). |
| **Don't pair Space Grotesk + Instrument Serif** | Pass | Uses a single unified `Hind` font family across all 15 `CaseDiaryTypography` roles (`Type.kt`, `DesignTokensTest.kt`). |
| **No serif italics for accent words** | Pass | Zero serif fonts or mixed italic accent spans in UI text (`Type.kt`). |
| **No tiny ALL CAPS labels everywhere** | Pass | Uses clear sentence-case type roles (`titleLarge`, `titleMedium`, `bodyLarge`, `bodyMedium`, `labelMedium`). |
| **No emojis in nav or headings** | Pass | Zero emojis in navigation labels, titles, or headings across `strings.xml` and `values-hi/strings.xml` (verified across resources and rendered screenshots). |
| **Don't use Lucide icons everywhere blindly** | Pass | Uses standard Material Icons / Material Icons Extended strictly where functionally helpful (`ArrowBack`, `Settings`, `Add`, `Search`, `Clear`, `CalendarMonth`/`CalendarToday`, `Send`, `Close`, `CheckCircle`, `Share`, `WorkOutline`, etc.). |
| **No three icon boxes in a row** | Pass | Zero 3-column decorative icon grids exist in any screen. |

### Layout, Spacing & Motion

| Item | Status | Reason |
| --- | --- | --- |
| **Use a 4-point grid** | Fail | `CaseDiarySpacing` tokens lie on 4 dp multiples (`Spacing.kt`, `DesignTokensTest.kt`), **however newer Restyle/Chambers components hardcode non-4dp UI dimensions: `22.dp` swatches / `(-6).dp` overlap / `2.dp` spacing (`SettingsScreen.kt:672-700`), `6.dp` progress bar (`CaseDetailScreen.kt:1143`), `2.dp`/`6.dp` calendar indicators (`HomeScreen.kt:754,768`), and `6.dp` control corners (`Theme.kt:21-27`)**. |
| **Don't center everything** | Pass | Forms, cards, sections, and legal text are left-aligned; centering is used only on empty states, calendar cells, and loading indicators. |
| **One main button** | Pass | Home has one FAB (`Add case`/`Add matter`); Form and Record Hearing have one fixed bottom Save button; Case Detail elevates `Record hearing`/`Record milestone` as sole filled primary `Button` above secondary outlined actions. |
| **Avoid pill corners everywhere** | Pass | Buttons, cards, inputs, chips, and badges use crisp `6.dp`–`8.dp` corners (`CaseDiaryControlShape = RoundedCornerShape(6.dp)`, `CaseDiaryPillShape = RoundedCornerShape(6.dp)`) rather than pill shapes everywhere (`Theme.kt`, `DesignTokensTest.kt`). |
| **No fade-in on scroll for every section** | Pass | Home lists, Form sections, and Legal document sections render immediately during scroll without per-section scroll-reveal fades (`HomeScreen.kt`, `LegalDocumentScreen.kt`). |
| **No cursor-following beam effects** | Not applicable | Touch-screen Android mobile app with no desktop cursor beam effects. |
| **No fading hover effects on buttons** | Not applicable | Touch-screen Android app using native Material ripple and `tactilePressScale` feedback instead of desktop mouse-hover fades. |
| **Stop unnecessary bouncing** | Pass | Zero idle/bouncing animations anywhere; `Motion.kt` uses `FastOutSlowInEasing` tweens and `Spring.DampingRatioNoBouncy`. |

### Copywriting & Content

| Item | Status | Reason |
| --- | --- | --- |
| **Say what it does** | Not tested | Core English & Hindi copy ran in `Phase6`/`Phase9` and 4 specialties ran in `Phase12` (`M&A`, `Environmental`, `Admiralty`, `Appellate`), **but the ~480 new practice-area workflows, adaptive field labels, stage chips, outcome snippets, and starter checklists across all 32 specializations (EN & HI) have not been reviewed by lawyers or individually rendered on screen**. |
| **No hype words or generic buzzword copy** | Pass | Copy avoids promotional exaggeration across inspected app resources, draft legal pages, and `README.md`. |
| **Cards must say something** | Not tested | Inspected Home/Detail/Legal/M&A/Admiralty cards show real content and `PracticeCatalogTest` checks non-blank fields for all 32 areas, **but rendered stage/checklist/empty-state cards across the other 28+ practice areas were not all inspected in UI instrumentation**. |
| **No em dashes everywhere** | Fail | Zero em dashes exist across `app/src/main/res/` and `README.md`, **however `CaseBriefShareHelper.kt:92` constructs shared daily cause-list items with a literal em dash (`" — "`, asserted in `CaseBriefShareHelperTest.kt:44,46`), and `OpenSourceLicensesScreen.kt:154` uses `" — "` in its fallback notice**. |
| **Low-contrast dark mode** | Not tested | Dark color tokens mathematically pass WCAG AA (`>= 4.5:1`) text and `>= 3.0:1` border/outline contrast across **all 4 royal palettes** (`DesignTokensTest.kt`), and `Heritage Chambers` Dark was visually inspected, **but `Modern Corporate`, `Clean Legal-Tech`, and `Brutalist Monochrome` Dark screens were not visually inspected**. |
| **No stat banners** | Pass | Zero fabricated user counts, uptime claims, or metric banners exist anywhere in the app or `README.md`. |

---

## 3. Security & Pen-Test Hardening Checklist

| # | Item | Status | Reason |
| --- | --- | --- | --- |
| 1 | **HTTP/2 Rapid Reset** | Not applicable | Completely offline Android app; declares no `INTERNET` permission and runs no HTTP server (`AndroidManifest.xml`, merged release manifest verified). |
| 2 | **52-char username / Unicode normalization exploits (e.g., Unicode = SPOTIFY)** | Not tested | No accounts exist; `InputSanitizer` (`Normalizer.Form.NFC`, control-char stripping, safe truncation) covers all fields (`title`, `caseNumber`, `cnr`, `court`, `courtRoom`, `clientName`, `opposingCounsel`, `stage`, `notes`, `hearingSummary`, `closingNote`, `taskTitle`, `searchQuery`), and original fields passed `InputSanitizerTest`/`Phase4`, **but the newer `courtRoom`, `opposingCounsel`, `stage`, `field_new_task`, and `practice_picker_search` inputs were not individually stressed with SQL-like/overlong/control-char UI tests in `Phase4`**. |
| 3 | **SAML bypass** | Not applicable | Offline single-user app with no authentication or SAML. |
| 4 | **nOAuth email spoof** | Not applicable | Offline app with no OAuth or login. |
| 5 | **GraphQL aliases** | Not applicable | Local Room SQLite storage only; no GraphQL endpoints. |
| 6 | **2FA code replay** | Not applicable | No accounts, OTPs, or 2FA flows. |
| 7 | **ReDoS regex** | Pass | Verified `grep -rn "Regex("` across `app/src/main/java/`: only `CaseGrouping.normalizeQuery` uses trivial `Regex("\\s+")`; `InputSanitizer`, `PhoneFormatter`, and `PracticeCatalog` search use linear loops or plain `contains(..., ignoreCase = true)`. |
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
| 1 | **Privacy policy** | Not tested | Offline Privacy Policy opens from Settings in EN & HI and was inspected (`strings.xml`), **but `Phase9LegalAndHonestyTest` was not updated to assert the new Chambers/All-Practice paragraphs (`case_tasks`, practice profile, palette/display preferences), `Call client`/`Share` system chooser handoffs are not separately itemized, and the draft has not been reviewed by a lawyer**. |
| 2 | **Terms of service** | Not tested | Offline Terms of Use open from Settings in EN & HI (`18+`, court-record verification, Doze caveat), **but the expanded all-practice scope (`32 practice areas` and non-litigation workflows) has not been reviewed by a qualified lawyer or newly asserted in `Phase9`**. |
| 3 | **Refund policy** | Not applicable | Completely free offline app with zero payments, subscriptions, or in-app purchases. |
| 4 | **Cookie policy** | Not applicable | Native offline Android app using no browser cookies or web tracking (`no INTERNET` permission). |
| 5 | **Cookie consent banner** | Not applicable | No cookies, analytics, or ad trackers exist in the app. |
| 6 | **Check form consents** | Not tested | `POST_NOTIFICATIONS` opt-in on explicit switch toggle (`Phase5RemindersAndWhatsAppTest`), destructive delete/close confirmations (`Phase1`, `Phase8`, `Phase10`), and manual WhatsApp draft handoff (`Phase5`) ran in instrumentation, **but the new `ACTION_SEND` (`share_cause_list_button`, `share_brief_button`) and `ACTION_DIAL` (`call_client_button`) external handoffs were code-inspected only and not exercised or verified in instrumentation tests**. |
| 7 | **Collect only needed data** | Not tested | `CaseFormViewModel.kt` requires only `title`, `court`/`forum`, and `nextDate` while keeping all new fields optional under **More details**, **but WhatsApp draft formatting from live `CaseFormScreen` UI across all new optional fields (`courtRoom`, `opposingCounsel`, `stage`, `practiceArea`) left blank vs filled was not tested end-to-end in `Phase5`**. |
| 8 | **Audit third-party SDKs** | Pass | Verified `:app:dependencies --configuration releaseRuntimeClasspath`: only Jetpack/AndroidX (`compose`, `material-icons-extended`, `navigation`, `room`, `work`, `appcompat`, `lifecycle`, `core`), Kotlin stdlib/coroutines/serialization-core, `annotations`, `jspecify`, Guava `listenablefuture` (Apache 2.0), and `Hind` font (`SIL OFL 1.1`) are bundled; zero network/analytics/ad SDKs. |
| 9 | **Remove dark patterns** | Pass | Destructive actions use neutral Cancel/Confirm dialogs, reminder toggle defaults OFF and handles refused/blocked permissions cleanly without nag loops, and no deceptive UI exists (`Phase5RemindersAndWhatsAppTest.kt`). |
| 10 | **No hidden fees** | Pass | Free app with zero billing permissions, paywalls, or upsells (`AndroidManifest.xml`, `app/build.gradle.kts`). |
| 11 | **No fake reviews** | Pass | Zero fabricated testimonials, ratings, bar endorsements, or reviews anywhere in app, legal pages, or `README.md`. |
| 12 | **No unsupported claims** | Pass | Explicitly discloses manual entry requiring official court/registry verification, Android Doze delay caveat on 7:00 PM reminders, and lack of app-level SQLCipher DB encryption (`strings.xml`, `README.md`). |
| 13 | **Add alt text** | Not tested | `Phase8` and `Phase11` assert clickable labels across Home cards, Case Detail (including tasks), Record Hearing, Settings, and `calendar_toggle_button`, **but `assertEveryClickableNodeHasLabel()` and live TalkBack screen-reader traversal were not run while `cause_list_calendar_strip` was expanded or inside `PracticeAreaPickerDialog`**. |
| 14 | **Fix color contrast** | Not tested | `DesignTokensTest` mathematically verifies WCAG AA (`>= 4.5:1`) text and WCAG 1.4.11 (`>= 3.0:1`) border/outline contrast across **all 4 royal palettes** in Light & Dark modes, **but visual inspection did not cover `Clean Legal-Tech`, `Brutalist Monochrome`, or Dark-mode `Modern Corporate` screens**. |
| 15 | **Keyboard navigation** | Not tested | `Tab`/`Shift+Tab`/`Alt+Tab`/`Enter` on `CaseFormScreen`, `RecordHearingScreen`, and Close Case dialog, `Esc` dismissal on Close Case dialog, and `imePadding()` on `CaseDetailScreen` & `PracticeAreaPickerDialog` ran in `Phase8`, **but `Tab`/D-pad traversal across the calendar strip, filter/sector chips, `PracticeAreaPickerDialog` list/chips, palette switcher cards, `HomeScreen`/`SettingsScreen`/`LegalDocumentScreen`, `Esc` on other modals, and visible focus outlines were not tested**. |
| 16 | **Business details** | Pass | Displays publisher name (`Vibhor Yadav`), contact email (`vibhor72008@gmail.com`), and country (`India`) with no phone number or street address (`LegalDocumentScreen.kt`, `README.md`); commercial address `Not applicable` for individual free open-source publication (subject to lawyer review before formal store listing). |
| 17 | **Age consent for kids** | Not tested | Offline Privacy Policy and Terms restrict use to adult legal professionals (`18+`), **but no interactive age-gating or DOB verification flow is implemented or tested**. |
| 18 | **Unsubscribe link** | Not applicable | Offline app sends zero emails (`no INTERNET permission` or email backend). |
| 19 | **License stock images** | Pass | Zero stock images are bundled; UI icons use Apache-2.0 Material Icons and bundled `Hind` typeface includes copyright & full `SIL OFL 1.1` text in `app/src/main/assets/licenses/Hind-OFL.txt` and `OpenSourceLicensesScreen.kt`. |
| 20 | **Data deletion option** | Not tested | Per-case deletion (`Phase1`, `Phase10`) and Settings **Delete all data** for `cases`/`hearings` (`Phase4`), plus `case_tasks` deletion in DAO/Repository unit tests (`CaseDaoTest`, `OfflineCaseRepositoryTest`), are verified, **but UI-level **Delete all data** wiping populated `case_tasks` checklists and preserving/resetting theme & practice preferences was not tested in Android instrumentation**. |
