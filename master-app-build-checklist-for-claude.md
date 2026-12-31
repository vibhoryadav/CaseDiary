# Master App Build & Design Guidelines (Prompt for Claude)

Use the following deduplicated principles, security checks, UI/UX rules, and legal compliance requirements when designing, building, and reviewing my web app.

---

## 1. UX & Animation Principles

* **Squash & stretch:** Give elements physical weight and elasticity.
* **Anticipation wind-up:** Signal an upcoming action before it executes.
* **Staging the focus:** Direct the user's attention clearly to the most important element.
* **Pose to pose:** Define key animation states clearly for deliberate motion.
* **Follow through:** Let parts of an element continue moving slightly after the main motion stops.
* **Slow in & slow out:** Use easing curves instead of linear motion.
* **Moving in arcs:** Follow natural curved paths rather than rigid straight lines.
* **Secondary action:** Add subtle supporting motions that reinforce the primary action.
* **Snappy timing:** Keep UI animations fast, responsive, and intentional.
* **Exaggerated feedback:** Make responses to user actions clear and slightly amplified for satisfaction.
* **Solid drawing in 3D:** Maintain consistent spatial depth, perspective, and volume.
* **Overall appeal:** Ensure the motion and interface feel cohesive and pleasant to use.
* **Fitts's law:** Make target sizes and distances easy to reach and click.
* **Bigger hit areas:** Expand clickable/tappable regions beyond just the visual icon or text.
* **Hick's law:** Reduce the number of choices to speed up decision-making.
* **Miller's law:** Chunk information into manageable groups (around 7 ± 2 items).
* **Doherty threshold:** Keep system feedback under 400ms so users stay in flow.
* **Postel's law:** Be liberal in what you accept from users, and conservative in what you send/output.
* **Jakob's law:** Follow familiar UI patterns users already know from other apps.
* **Frequency of use:** The more often something is used, the less it should animate (make frequent actions instant).
* **Origin awareness:** Animate elements from the actual point where they were triggered.
* **Staggering:** Delay sequential items slightly to create rhythm and hierarchy.
* **Rubber banding:** Provide soft resistance when users pull or scroll past a boundary.
* **Von Restorff effect:** Make the most important or primary item visually distinct so it stands out.
* **Interruptible motion:** Allow users to cancel or redirect an animation mid-flight without waiting for it to finish.
* **Peak-end rule:** People remember the best part and the ending—end key flows on a win.

---

## 2. Anti-"AI Slop" / Anti-"Vibecoded" UI Rules

Avoid these overused defaults and apply the suggested fixes:

### Visuals & Styling

* **No purple-to-blue gradients:** Avoid generic purple gradients across backgrounds and cards.
* **No gradient hero text:** Keep headings crisp and solid-colored.
* **No excessive glow:** Avoid neon glow effects everywhere.
* **No glossy blobs:** Skip generic floating gradient blobs in the background.
* **No pill badges above headlines:** Avoid putting tiny rounded pills right above the main hero title.
* **No untouched shadcn components:** Customize default component library styles so the app has its own identity.
* **No glassmorphism cards everywhere:** Use frosted glass sparingly, if at all.
* **No colored left-border cards:** Avoid the cliché thick accent stripe on the left side of cards.
* **No grain texture over gradients:** Skip the overused noise overlay on top of gradients.
* **One bright moment:** Instead of making everything loud, save your brightest accent color for one intentional focal point.

### Typography & Icons

* **Don't use Inter font everywhere:** Choose a distinctive, intentional typeface.
* **Don't pair Space Grotesk + Instrument Serif:** Avoid this overused AI-template font pairing.
* **No serif italics for accent words:** Don't randomly italicize single words in a serif font inside a sans-serif headline.
* **No tiny ALL CAPS labels everywhere:** Use clear typographic hierarchy instead.
* **No emojis in nav or headings:** Keep navigation and headings clean and professional.
* **Don't use Lucide icons everywhere blindly:** Be intentional with iconography rather than dropping default icons on every line.
* **No three icon boxes in a row:** Break out of the cliché 3-column icon-card feature grid.

### Layout, Spacing & Motion

* **Use a 4-point grid:** Keep spacing, padding, and sizing strictly consistent on a 4px grid.
* **Don't center everything:** Use deliberate alignment (left-align body copy and create strong visual anchors).
* **One main button:** Have one clear primary CTA instead of competing buttons.
* **Avoid pill corners everywhere:** Vary border radii thoughtfully rather than making every container fully rounded.
* **No fade-in on scroll for every section:** Don't hide content behind repetitive scroll-reveal animations.
* **No cursor-following beam effects:** Skip gimmicky light beams that follow the mouse.
* **No fading hover effects on buttons:** Give buttons crisp, confident hover states rather than washing them out.
* **Stop unnecessary bouncing:** Eliminate idle bouncing animations.

### Copywriting & Content

* **Say what it does:** Use plain, concrete language explaining the actual value.
* **No hype words or generic buzzword copy:** Cut fluff and marketing clichés.
* **Cards must say something:** Don't fill cards with vague filler text; make each card informative.
* **No em dashes everywhere:** Write naturally without over-relying on AI-style em dashes.
* **Low-contrast dark mode:** Ensure dark mode maintains strong, accessible text contrast.
* **No stat banners:** Skip generic fake-looking metric banners ("10,000+ users, 99.9% uptime") unless backed by real data.

---

## 3. Security & Pen-Test Hardening Checklist

Protect against these 20 common vulnerabilities:

 1. **HTTP/2 Rapid Reset:** Protect servers/reverse proxies against HTTP/2 stream reset DoS attacks.
 2. **52-char username / Unicode normalization exploits (e.g., Unicode = SPOTIFY):** Properly normalize and validate Unicode characters and input lengths for usernames/identifiers to prevent homograph and collision attacks.
 3. **SAML bypass:** Strictly validate SAML signatures, assertions, and XML canonicalization.
 4. **nOAuth email spoof:** Verify authoritative email claims properly during OAuth flows rather than trusting unverified email fields.
 5. **GraphQL aliases:** Rate-limit and restrict query complexity/depth to prevent batching abuse via GraphQL aliases.
 6. **2FA code replay:** Invalidate one-time passwords (OTPs) immediately after first use and enforce short expiry windows.
 7. **ReDoS regex:** Avoid catastrophic backtracking in regular expressions used on user input.
 8. **JWT alg confusion:** Enforce strict algorithm allowlists on JWT verification (never trust the token's `alg` header or `none`).
 9. **Request smuggling:** Ensure strict HTTP parsing consistency between frontend proxies and backend servers.
10. **Cache poisoning:** Properly key caches and sanitize unkeyed headers/inputs.
11. **Spoofed IP header:** Do not blindly trust `X-Forwarded-For` or similar headers for security decisions/rate limiting unless behind a strictly configured proxy.
12. **Views bypass RLS:** In databases like Postgres/Supabase, ensure views use `SECURITY INVOKER` (or equivalent) so they do not bypass Row-Level Security (RLS).
13. **Math.random tokens:** Never use `Math.random()` for security tokens, session IDs, or password resets; use cryptographically secure random generators.
14. **Timing attack:** Use constant-time comparison functions when validating secrets, hashes, HMACs, or tokens.
15. **Padding oracle:** Use authenticated encryption (e.g., AES-GCM) and never leak decryption padding errors.
16. **Prototype pollution:** Sanitize object keys (`__proto__`, `constructor`, `prototype`) when merging or setting nested object properties.
17. **Template injection:** Never pass raw user input directly into server-side template engines.
18. **XXE file read:** Disable external entity resolution in XML parsers.
19. **WebSocket hijack:** Validate the `Origin` header and enforce authentication/CSRF protections on WebSocket handshakes.

---

## 4. Legal, Accessibility & Compliance Checklist

 1. **Privacy policy:** Clearly state what data is collected, how it is used, and how it is stored.
 2. **Terms of service:** Define usage rules, liability limits, and user agreements.
 3. **Refund policy:** Clearly disclose refund and cancellation terms.
 4. **Cookie policy:** Document what cookies and trackers are used.
 5. **Cookie consent banner:** Ask for consent before setting non-essential tracking cookies.
 6. **Check form consents:** Include explicit, unchecked opt-in checkboxes where required (e.g., marketing emails, terms).
 7. **Collect only needed data:** Practice data minimization.
 8. **Audit third-party SDKs:** Review external scripts and SDKs for privacy/security compliance.
 9. **Remove dark patterns:** Do not trick users into subscriptions, sharing data, or accidental purchases.
10. **No hidden fees:** Show transparent pricing upfront.
11. **No fake reviews:** Remove fabricated testimonials, ratings, or social proof.
12. **No unsupported claims:** Avoid unverified guarantees or misleading promises.
13. **Add alt text:** Provide descriptive `alt` text for all meaningful images.
14. **Fix color contrast:** Ensure text meets WCAG contrast standards (especially in dark mode).
15. **Keyboard navigation:** Ensure the entire app is navigable and usable via keyboard (`Tab`, `Enter`, `Esc`, visible focus states).
16. **Business details:** Display accurate legal business name, contact info, and address where required.
17. **Age consent for kids:** Implement age gating/parental consent if minors can use the app.
18. **Unsubscribe link:** Include a working one-click unsubscribe link in all marketing/notification emails.
19. **License stock images:** Ensure all images, fonts, and media are properly licensed for commercial use.
20. **Data deletion option:** Provide a straightforward way for users to delete their account and associated data.