# 02_AppFlow.md — Screen-by-Screen Flow & Navigation (Android) — FINAL STATE

> **How to read this document.** It is the consolidated behavioural specification of Focus Harbor as approved in the working prototype (`prototype/index.html`; readable source in `prototype/parts/`). Section numbers are the same as in the original specification, so references in the other documents (`03_UI_Spec.md`, `04_TRD.md`, `05_Schema.md`, `07_BugFixes.md`, `08_DecisionLog.md`) keep working. The history of how each behaviour came to be is in `08_DecisionLog.md`; this document states only the current rule. Where this document and the prototype disagree, the prototype wins — it is what the human saw and approved. Screen metrics (px, colours, class names) are in `03_UI_Spec.md`; here only behaviour.

## 0. Global Navigation — Bottom Navigation (5 tabs, fixed order)

```
1. Home      (house)
2. Focus     (target)      — the Focus Hub, not a single screen
3. Study     (book-open)
4. Wave      (audio-lines)
5. Settings  (settings)
```

**Locked decisions — do not alter:**
- Exactly 5 tabs, this order, these labels (English and Bengali: হোম · ফোকাস · পড়াশোনা · ওয়েভ · সেটিংস).
- **Focus** is the Focus Hub (§3): the two card groups *Focus tools* (Focus Profile · Strict Focus · Calm Space · Lock My Phone) and *More focus tools* (Study Mode · Clock · Keep Me Out · Honesty Reminder · Safety Mode · Mindful Scroll · App Blocker · Quick Fix). None of these is a bottom-nav tab.
- **Study** is its own top-level tab and the sole home of the Pomodoro / Study Timer engine (§9).
- **Reports / the Productivity Overview** is not a tab — it is reached from Home's Productivity Overview card (§13).
- Bottom nav: a soft rounded rectangle, 18 dp radius, frosted glass, subtle border, soft shadow, **no vertical dividers** (`03_UI_Spec.md` §4). It hides only on the immersive Clock / Timer / Stopwatch screens (§12) and under full-screen block overlays.
- The Wave mini-player (§10k) sits just above the bar whenever Wave audio plays outside the Wave tab, on every screen except the Study session full screen.

---

## 0a. App Start — Boot Splash

- **Shown on every app start** (every cold start), never only on first run.
- **Content depends on the "Splash animation" setting:**
  - **ON (default) → the "storm → shelter" scene, alone — no logo.** One take, no loop: 0.0 s a night storm (dark sky `#070D0A` → `#122019`, three blurred clouds drifting, two layers of slanted rain, two lightning flashes with a bolt at ≈0.45 s and ≈1.25 s) · 0.3 → 2.05 s a glowing mint orb (the logo's dot colour `#96F6CA`) drifts in from the left, bobbing as if pushed by the wind, to the door of a small house on the right · 2.0 s the door opens · 2.05 s the orb slips inside (shrinks, fades) · 2.5 s the door shuts · 2.4 s the storm calms (rain and clouds fade; the scene settles on the dark background token `#1B2B21`) · 2.55 s the house window lights up mint · by ≈3.0 s the storm has fully calmed; the splash **ends on the house with its lit window**, holds until ≈3.6 s, then fades. Meaning: the app is the shelter from the storm of distractions.
  - **OFF → the logo** (`assets/logo/in-use/icon-128.png`, used as-is, never re-drawn or tinted) with a fade-in (opacity 0 → 1, scale .96 → 1, 400 ms) and one light sweep clipped to the logo's shape (.7 s starting at .3 s); the splash holds until ≈1.3 s.
  - No text, tagline, spinner or buttons in either mode. The scene's colours are scene-only (no tokens); the house is `#2E4A3A` / `#3C5E49`, its door the Clay token `#B58B70`, the rain `#D6E8DE`.
- **The first boot always plays the scene**, whatever the toggle says — *the first app launch after install, once* (`AppPreferences.firstBootDone` is set right after that splash). The OS **reduce-motion** setting wins over both: nothing animates, the plain logo for ≈1.2 s.
- The splash takes no input and is not a loading gate — the app initialises underneath. A short fade (≤ 300 ms) ends it. The exact hold times are the agent's choice, not a locked decision.
- **Settings toggle:** Settings → *App Experience* → **Splash animation** (§16; `AppPreferences.splashAnimationEnabled`).
- **Destination afterwards is unchanged: Home (§2)** — the app never launches straight into setup. On a fresh install Home shows the Protection OFF card ("Tap to start protecting your focus."); tapping it — or the Protection toggle — opens First-Time Setup (§1) at the first unmet step (`S.setup.step`), and **Enable** returns to Home with "Protection ON". (The prototype's `R = { name: 'home' }` start + `toggleProtection` → `go('setup', { step })`; confirmed by the human on 6 December 2026 after the original §0a sentence said the opposite.) The splash never alters navigation.
- **The logo is the app's one logo** — the same mark is the launcher icon and the Play Store icon (`03_UI_Spec.md` §1a).
- Booting the app (as opposed to restarting the phone) leaves the Self-Lock PIN retry counter and any running lockout exactly as they were (§16a).

---

## 0b. What the prototype only simulates — never built
The prototype is a browser simulation of a phone. Everything below exists to make that simulation testable and has **no counterpart in the Android app**: do not build it, do not copy its copy, and skip every pair marked `"prototypeOnly": true` in `strings/strings.json`. (Confirmed by the human on 6 December 2026.)
- **The fake phone** (`device.js`): the phone frame, the simulated launcher and its fake apps (Instagram, Facebook, YouTube, TikTok, X, Reddit, Ludo King, Calculator, Notion … — `03_UI_Spec.md` §5.2), "Android Settings (simulated)", "Calling… (simulated)", "Photo taken (simulated)", "Phone restarted (simulated)", the OEM chooser, the simulated permission toggles and the *Fail (demo)* buttons. The Android app has no launcher and no settings screen of Android's own: it deep-links to the real system screens (`04_TRD.md` §4a), and "the apps" are the user's real apps.
- **Simulated biometrics and notifications**: "Touch the sensor (simulated Android BiometricPrompt)", "Hold the fingerprint to verify (simulated)", the "Simulated notifications from the fake apps" banner. Android uses the real `BiometricPrompt` and the real `NotificationListenerService`; the app's own rationale copy is used without the word "simulated".
- **"Try it outside the app" / "Try it" buttons and everything they set up** (the §3 tools, §3-3 Reels & Shorts, §4 App Blocker): the explanatory notes ("Safety Mode on for 1 hour if it is off, then opens the launcher — tap Instagram" and the like), the "(for the try)" states and toasts, the 1-minute Strict Focus demo session with its "End the demo · back to Strict Focus" screen, "Try it: open Instagram → Reels in the simulated device", "Preview the overlay". On Android the user simply leaves the app and opens the real app; every tool then works for real. The app has **no** "Try it" button.
- **Browser-worded error copy**: "This file could not be decoded by the browser" (My Audio) is replaced on Android by the product toast **"This audio file could not be played."** / "এই অডিও ফাইলটি চালানো যায়নি।" (§10 My Audio; `strings/strings-docs-only.json`).
- **Demo sources and demo data**: the Quran "Demo · offline" tone and its notes ("Demo: a placeholder tone generated on this device …", "Live stream: everyayah.com — a sample source for this prototype, needs internet.", "Stream unavailable (offline or blocked) — switched to the demo audio"), the "Prototype note: the demo PIN starts as 12345 …" (there is **no default PIN** on Android — the user sets it, §16), the seeded demo subjects / to-dos are the real defaults (`05_Schema.md`) and stay.
- **The prototype's own chrome**: "Preview" / "Prototype" labels, the simulation's reduce-motion and debug switches, the notification-simulation toggle, and the whole `DEV` panel of the fake phone — "Prototype build · data stays in this browser", "Honor 90 (simulated)", "Simulate the OEM stopping the service (battery policy) to see Protection Health react.", "Simulated power menu · a full restart clears app process state", and its **Reset all data?** action ("Every setting, profile, session and mix stored in this browser is deleted.") — the Android app has no reset-all button (§16d).
Rule of thumb: if a string of the prototype says *simulated*, *demo*, *prototype*, *preview* or *for the try*, it is not product copy. **Not** prototype-only, although they mention a browser: the Website Blocker's in-place redirect card ("Redirected in place" · "… is on your blocked list. The browser stays open — this tab now shows your redirect site instead.") and the adult-content page exit ("On-device detection flagged this page. Focus Harbor exited it.") — both are product behaviour (§5).

---

## 1. First-Time Setup Flow (Main Protection)

Linear; each step gates the next; cannot be skipped past its requirements.

```
Tutorial Page
   → Private DNS Setup (AdGuard Family DNS)
      → Display Over Other Apps Permission
         → Accessibility Permission
            → Battery Optimisation (one row + Open; Next unlocks after Open has been tapped — D-117 – D-119)
               → Protection Verification
                  → Enable Main Protection
```

Seven steps. Every system permission dialog is preceded by an in-app rationale in plain language (what the permission does and why Focus Harbor needs it); never a system prompt with zero context (`07_BugFixes.md` §10).

### Battery Optimisation step
On OEM skins with aggressive battery management (Xiaomi / MIUI, Oppo / ColorOS, Vivo / FuntouchOS, **Honor / MagicOS** and similar) the AccessibilityService is frequently killed in the background unless the user exempts the app manually. Without this step Reels & Shorts blocking, App Blocker and adult-content detection can silently stop working after the device sleeps.

- **One row only (D-118):** the step shows a single instruction row — **Ignore battery optimizations**: title · the menu path · an **Open** button that launches the system "Ignore battery optimizations" dialog (fallback: the battery-optimisation settings list, then App info). The earlier Autostart and Background Running rows are gone; the detected-brand badge and the short intro above the row stay (reworded to the one thing).
- **Manufacturer not recognised** → the same single row with the generic intro; the flow never fails outright for an unknown device.
- This step cannot be verified (Android exposes no reliable API for it), so it is a **strongly recommended, informational step**: one instruction row with an **Open** button — **no checkboxes and no "I've done this" acknowledgment (D-117)**, **no Autostart / Background Running rows (D-118)**. **Next ("Next: Verification") is disabled when the step opens and unlocks once the user has tapped Open (D-119)** — the system dialog opens, and whatever the user chooses there (Allow / Ignore, or Cancel) is accepted; the app never reads the result. The unlock is kept for the current visit of the step only — nothing is stored; while Next is still disabled, a small line under the row says that Open must be tapped first. Protection Verification still checks what it can (DNS, permissions).
- Settings keeps a persistent link back to this step (under Protection settings), because an OS update can re-enable battery optimisation.

### Sideloaded installs — the "restricted settings" hint on the permission steps (D-116)
Android 13+ blocks **Display over other apps** and **Accessibility** (on some skins also Usage Access) for an app installed from a file rather than from a store: the system toggle stays greyed — *Controlled by restricted setting* — and the dialog *App was denied access* appears. Store installs are not affected. The **Display Over Other Apps** and **Accessibility Permission** steps therefore carry a **conditional hint card** (`setup_restricted_hint_*` in `strings/strings-docs-only.json`):
- **When it shows:** only after the user has opened that step's system settings page at least once and come back **without** the permission (remembered per step for the session). Never before that first visit and never once the permission is granted.
- **What it says:** *Toggle greyed out? "Controlled by restricted setting"* · *Android blocks these permissions for apps installed from a file. Allow them once: App info → ⋮ (top right) → Allow restricted settings, then come back and switch the toggle on.* · one button **Open App info** (opens the app's own App info page — `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` with the package URI — where the ⋮ menu lives).
- **Nothing else changes:** the hint is informational; the step's Next gating and Protection Verification decide as before (Android exposes no API that tells "restricted" from "not yet granted", which is why the hint is tied to a failed return, not to a detected state).

### Accessibility service enabled but stopped: the repair card on the Accessibility step (D-120)
On some skins (Honor / MagicOS and similar) the system kills the Accessibility service in the background and does not restart it, although the Accessibility toggle still shows **on**. The app cannot restart a system-bound service itself. Detection: the toggle is enabled in system settings but the service is not connected in this process; after a short grace period at process start (20 s, so the normal re-bind after a reboot is not mistaken for a stop) this counts as *service stopped* → Protection flips to OFF by itself and the alert banner shows (as for any tamper).
- **Only in this state** (enabled but stopped): the Accessibility step shows a **repair card** at the top with three steps: *Accessibility service stopped* (`access_repair_card_title`) and a short explanation (`access_repair_card_body`).
- **Step 1, Turn toggle off then on** (`access_repair_step1_label` / `_sub`) with the button **Open Accessibility** (`access_repair_step1_btn`, `Settings.ACTION_ACCESSIBILITY_SETTINGS`): the off / on switch is what makes Android bind the service again.
- **Step 2, Allow background activity** (`access_repair_step2_label` / `_sub`, the skin name in `%1$s`) with **Open background settings** (`access_repair_step2_btn`); shown only when the device is a recognised OEM (`oemGuide.family != GENERIC`). It opens the OEM's app-launch / background page when one resolves, otherwise the app's App info page.
- **Step 3, Re-check status** (`access_repair_step3_label`) with **Re-check** (`access_repair_step3_btn`) re-reads the state. While the service is stopped the card stays; once it is connected the step reads *Accessibility service is now running* (`access_repair_running`) and the card is gone on the next visit. Protection is **not** turned back on silently: the user taps the Home card as after any tamper.
- When the toggle is genuinely **off**, nothing changes: the step's normal "turn Accessibility on" guidance applies and no repair card is shown.

### Step states
- **Step incomplete** — Next is disabled; inline copy says exactly which requirement is unmet (DNS not set to AdGuard Family DNS / permission not granted / …). The Battery Optimisation step (D-117 – D-119): one row, nothing to tick; Next is disabled until Open has been tapped once, then enabled whatever the user chose in the system dialog.
- **Verification failed** — the user returns to the specific failing step, not to step 1.
- **All verified** — "Enable Main Protection" becomes tappable; on tap protection turns ON and the user lands on Home.
- **Tamper state, any time after setup** — if Private DNS is changed / removed or a required permission is revoked, Protection flips to OFF by itself, Home shows the OFF composition (grey shield on a red circle — `#A5AAA2` / `#B54743`) and a banner explaining what was detected. When the Accessibility service is still enabled but has stopped, **Fix now** opens the Accessibility step with its repair card (D-120).
- **No network is not a tamper (D-121)**: while there is no usable network the Home card shows the OFF-looking state with the neutral chip *DNS offline* (`prot_status_dns_offline`) and no banner; Protection stays ON in the database and the card returns to ON by itself when the network is back, without a tap. A real change of the Private DNS setting (checked through `Settings.Global`, not through the network) still turns Protection OFF with the banner and never resumes by itself.

---
## 2. Home (`Home` tab)

A hybrid, card-based dashboard. **Home is a fixed screen — it never scrolls in any normal state** (Protection off or on, EN or BN, light or dark). The only exception, chosen by the human: while an **alert banner** is shown (Private DNS changed · Accessibility service stopped · tamper) Home scrolls just enough for the last Quick Access row to clear the navigation. Nothing is ever zoomed to make it fit.

Top to bottom: **Header → the top card (Hero Stat Row *or* Greeting — swappable) → the lock banner while Lock My Phone is active → Protection Card → Study Goal Card → Quick Access (3 × 2) → bottom navigation.**

### 2a. Header Row
The header is the **first row** of Home — nothing above it but the status bar's standard clearance.
`[wordmark]` — `[tagline]` — `[language toggle]` — `[theme toggle]`
- **Wordmark:** "Focus Harbor", 22 px, bold, two colours split across the two words. **No app-icon box** in the header.
- **Tagline (locked copy):** **"Find your calm. Protect your focus."** directly under the wordmark, one line (11.5 px, never wraps).
- **Language toggle** shows only the current language — "EN" or "BN"; a tap switches. **Theme toggle** beside it. No Focus Streak chip, no notification bell, no avatar, no account.
- Compact: the whole header is a few pixels taller than the wordmark.

### 2b. Top card — Hero Stat Row (default) or Greeting card
Which one sits under the header is chosen in Customize Home (§2g) with a **Swap** button; both cards are exactly the same height.
- **Hero Stat Row — the locked two-box card with a vertical divider:**
  - **Left box:** **Screen time — today's total** (e.g. "1h 50m", the same figure Reports shows) with a small pill beside it — green ↓ 27 % = less than yesterday, red ↑ = more (no pill when yesterday has no data) — and the muted caption *vs yesterday* (গতকালের তুলনায়). States: no usage recorded yesterday → the figure + *No usage yesterday*; first run → 0m + the first-day copy; Usage Access missing → the inline prompt (see below). The left box is 1.1× the right box (150 / 137 px on a 360 px phone) so the figure and the pill never wrap; the card is 68 px tall.
  - **Right box:** **Time Saved — today's cumulative total** (e.g. "5h 22m").
  - Tapping the row opens the Productivity Overview (§13). A three-box variant (Screen Time / Time Saved / Focus Streak) was explicitly **not** adopted.
- **Greeting card:** *<time salutation>* — **Good morning** 05–12 · **Good afternoon** 12–16 · **Good evening** 16–20 · **Good night** otherwise (বাংলা: শুভ সকাল / শুভ দুপুর / শুভ সন্ধ্যা / শুভ রাত্রি) · the greeting line + the user's name — "Assalamu Alaikum {name}" / "আসসালামু আলাইকুম {name}" · the date (e.g. *বৃহস্পতিবার, ৩ ডিসেম্বর*). Both the line and the name are editable in Customize Home; an empty line = the default by language; an empty name shows the preset **"Guest"** / **"অতিথি"** (the name field's placeholder shows the same word).

### 2c. Protection Card (centerpiece)
A horizontal glass card (`03_UI_Spec.md` §6a): padding 14 px, a 48 px rounded-square badge with a 26 px icon, a 17 px title, a 12.5 px status row, a 10 px divider.
- **Left:** the icon badge — `shield-check` on a Primary Forest / Sage fill when ON.
- **Centre:** "Protection ON" (bold) + "Your focus space is protected."
- **Right:** a standard **toggle switch** that controls protection directly on the card.
- **Divider, then the status row on one line:** **"Private DNS Active"** (lock icon) and **"Permissions Complete"** (check icon), 12 px gap, no separator; the fonts shrink in 0.5 px steps only if the row would not fit (items ≥ 10.5 px, subtitle ≥ 11.5 px). Both items are tappable shortcuts into Settings / the setup step when either shows a problem.
- **[Protection ON]** — green badge, toggle ON, both status items in their good state.
- **[Protection OFF]** — the badge becomes the grey / red broken-shield composition (`#A5AAA2` on `#B54743`), toggle OFF, subtext **"Tap to start protecting your focus."**; whichever status item has a problem shows a warning / error tone.
- **Protection temporarily paused (All Protection)** → while its pause is active, the card shows **Protection paused**. Tapping the Protection control immediately ends only that pause, records actual time used through the existing metering path, and resumes Protection; it does not navigate to the Pause & Emergency Allowance flow (§8) or end unrelated bypasses.
- **Toggle OFF while ON and not paused** → routes into the Pause & Emergency Allowance flow (§8) — turning protection off is always a gated, meaningful action, never instant.
- **Toggle ON while OFF** → turns on immediately if First-Time Setup (§1) is complete; otherwise routes into §1 at the first unmet step.
- **[Tamper state]** — Private DNS changed / removed or a permission revoked → Protection flips to OFF by itself, the OFF composition shows and an alert banner explains what was detected (this is the one state in which Home scrolls). Accessibility service still enabled but stopped (OEM background kill) → the same OFF state and banner; **Fix now** opens the Accessibility step with its repair card (§1, D-120).

### 2c-i. Study Goal Card
Directly below the Protection Card (`03_UI_Spec.md` §6a-i): `book-open` icon + "Study Goal" + a chevron — tapping anywhere opens the **Study** tab. Progress line "{completed} of {goal}" (e.g. "1h 20m of 2 hours") from `StudyGoal` / `StudySession`; a horizontal progress bar (Primary Forest Green on an Outline track); footer: a clock icon + "{remaining} minutes remaining • Tap to open Study." **[Empty state]** — no goal set yet: the card still shows with "Set a study goal" and opens Study → Goals.

### 2c-ii. Lock banner (while Lock My Phone is active)
Under the Protection Card: an info banner with the lock glyph — "**Phone locked** until hh:mm · Lock screen ›" — tapping opens the lock screen (§3i). Shown only while the lock runs.

### 2d. (retired — the tagline lives in §2a)

### 2e. Quick Access — 3 × 2 grid, exactly 6 cards
All six cards share one height in English and Bengali alike (101 px at the 378 px display; the rows stretch to the tallest card): a 32 px icon (centred, forest-coloured), a 12.5 px title (one or two lines, clamped at two), an 11 px description (two lines at most — **one** line on a card whose title takes two lines), pinned to the card bottom so descriptions line up across a row. No large empty space below the grid.

1. **Focus Profile** (`layers`) → §7
2. **Reels & Shorts** (`vertical-video`, D-115) → §4
3. **Clock** (`clock`) → §12
4. **App Blocker** (`apps-off`) → §6
5. **Calm Space** (`mdi-sprout`) → §11
6. **Tutorial** (`circle-question-mark`) → the **Tutorial & Guide**: 19 searchable (English or বাংলা) accordion topics, **one open at a time** (opening a topic closes the previous one; tapping the open topic closes it), covering every screen in this document with numbered steps and tips and an "**Open …**" button that navigates to that screen; shown in the app's language; **no read-tracking** (no "mark as read", no progress bar). Card description: "Guide · every feature, step by step" / "গাইড · সব ফিচার ধাপে ধাপে".

The section heading reads "Quick Access" with a **sliders icon** at its right (title / aria "Customize") that opens Dashboard Customization (§2g). There is no 3-dot overflow menu on Home — every former menu item is reachable elsewhere (Settings → Permissions, Settings → Dashboard, the Tutorial card, Protection Health and Reports from Settings, the Productivity Overview from the hero).

### 2f. Background & Glass Effect
- A muted **rolling-hills + tree-silhouette illustration** in sage / forest tones sits behind the lower part of Home (from below Quick Access down through the navigation area) — low visual weight, never reducing contrast below the accessibility minimums.
- **Every card on Home** (Protection, Study Goal, Quick Access, the bottom navigation) uses the frosted / translucent glass treatment of `03_UI_Spec.md` §6.

### 2g. Dashboard Customization (Settings → Dashboard, or the sliders icon on Home)
- **Dashboard card:** the **Hero Stat Row** with a **Swap** button that flips the top card to the **Greeting** card (§2b); a **Greeting** card below it to edit the greeting line and the name.
- **Quick Access order:** the six cards with a **6-dot handle on the left — hold and drag to reorder**; **no hide / show switch — all six always stay on Home** ("Order saved" confirms). A stored order is kept, unknown ids are dropped, a card an older state had hidden comes back at boot. A note under the list says all six cards always stay on Home.
- **Reset** (top right) restores the default order (Focus Profile · Reels & Shorts · Clock · App Blocker · Calm Space · Tutorial) and the Hero Stat Row, and keeps the typed greeting.
- The Settings row reads "Reorder the Home cards" / "হোমের কার্ড সাজান".

### 2h. Home states
- **[Empty state — first run]** — the Hero Stat Row shows 0m with calm first-run copy; the Protection Card, the Study Goal Card and Quick Access are fully functional (not gated by usage history).
- **[Usage Access not granted]** — Usage Access is requested **lazily on Home** (it is not part of the §1 setup gate; blocking works through Accessibility alone). The Screen Time box shows an inline "Enable Usage Access to see this" prompt with a direct settings link; everything else works normally.

---
## 3. Focus Hub (`Focus` tab)

Focus Hub is the central screen for the focus tools: a **two-column compact grid of cards in two groups**, plus the global search entry. No Settings icon is added here — Settings is reachable only through its own tab. The screen's head is the `h2` "Focus Hub" alone.

### 3-0. Protection Overview (lives in Settings → Protection → Protection Overview)
A status section covering, in order: **Main Protection, App Blocker, Focus Profiles, Reels & Shorts, Protection Health** (`03_UI_Spec.md` §8a-i; the detailed diagnostics are §15).

**Hybrid status display (approved):**
- If Main Protection is off, or something important is wrong, the Overview shows a prominent warning naming the actual cause.
- **Each blocker's own status is shown independently** — turning Main Protection off never makes every blocker display as blanket "Inactive"; conversely a blocker that is not actually functioning (e.g. its Accessibility hook silently failed) never shows Active just because its toggle is on. **Displayed status always matches real, verified system state — never the toggle's position alone.**
- A relevant **Fix Now** action is offered inline when there is something to fix.
- "Protection Health" here is the Overview-level summary (Healthy / Needs Attention / Error, §15a) — distinct from each feature's own Active / Inactive / Scheduled status (§17); the two are never conflated.

### 3-1. Card layout and navigation
Two-column grid of compact cards (`03_UI_Spec.md` §7.2). Per card:
- **Tap the card's main surface** → opens that feature's full screen.
- **Tap a quick-action / expand control on the card** → inline-expands in place (quick status, small toggles, quick actions) without leaving Focus Hub. **The Mindful Scroll card has no such control — tap only; its toggle lives on its own screen.**

### 3-2. Focus Hub contents
Two groups, in this preset order:

- ***Focus tools* (2 × 2):** **Focus Profile** · **Strict Focus** · **Calm Space** · **Lock My Phone**
- ***More focus tools*:** **Study Mode** · **Clock** · **Keep Me Out** · **Honesty Reminder** · **Safety Mode** · **Mindful Scroll** · **App Blocker** · **Quick Fix**

Rules:
- **Study Mode** is a navigation link only — it goes straight to the `Study` tab. Exactly one Pomodoro implementation exists.
- **Clock** (§12) and **Calm Space** (§11) are reachable from both Home's Quick Access and Focus Hub — one shared implementation, two entry points.
- **App Blocker** is the same feature as Home → Quick Access → App Blocker (§6); its card opens that one screen. Its badge is the Protection Overview's App Blocker line (Off / Permission / Paused / Active); with the Accessibility permission off it is the short **"Permission"** pill.
- **Quick Fix** opens the Protection Health / Quick Fix diagnostics (§15).
- Each of Strict Focus, Keep Me Out, Safety Mode, Lock My Phone and Honesty Reminder has its own screen (§3b–§3e, §3i); Panic Mode is a one-tap action inside Calm Space (§3g); Quick Toggle has no in-app screen (§3f).
- **The Tutorial is deliberately not in Focus Hub** — it stays Home's Quick Access card (§2e).
- **Status badges:** every card shows one (`03_UI_Spec.md` §8a). The Strict Focus card shows **"On · ends hh:mm"** while a strict session runs, otherwise the sessions default ("Default on" / "Off"); Keep Me Out, Safety Mode, Lock My Phone and Honesty Reminder show "On · until hh:mm" while active; all 12 cards keep one height whatever their state.
- **Try it outside the app — prototype-only (§0b), not built.** The prototype ends every focus-tool screen with a secondary button that sets up a try (turning the tool on for an hour, locking Instagram for an hour, a 1-minute demo Strict Focus session …) and opens the fake launcher; on Android there is no such button and no launcher — the user leaves the app and opens the real app, and the tools behave exactly as described above.

**Customize Focus Hub:** the *More focus tools* heading carries the sliders (customize) icon at its right → the **Customize Focus Hub** screen (`03_UI_Spec.md` §7.2): one list of all twelve cards in their order — each row = the 6-dot drag handle · the card's icon and name · its group under the name · a button **"To Focus tools" / "To More focus tools"**; **Reset** in the header restores the preset order and groups (toast "Order reset"). Stored in `AppPreferences.hubJson`; nothing stored = the preset; a stored layout that misses a card gets it appended in preset order, an unknown id is dropped; a group may become empty (a note "No card here — Customize moves one back"). Each group keeps the list's order (Focus tools' cards first on the Hub).

### 3-3. Global Feature Search
The search entry on Focus Hub searches the **entire app** — §18.

### 3a. Mindful Scroll
**Philosophy:** a few scrolls are normal; endless unbroken scrolling is the problem. Instead of blocking the app, a brief pause mounts friction the longer a continuous scroll session goes on, so the user notices and self-interrupts.

- **On / Off:** off by default (opt-in); the user turns it on per app. The card is a plain card (icon, title, description, status badge) that opens the Mindful Scroll screen, where the toggle and settings live.
- **Trigger — hybrid count + duration:** the overlay fires only when **both** are met within the same continuous-scroll window:
  - **Scroll count** 3–10, default **3**.
  - **Minimum continuous-scroll duration** 10–30 s, default **15 s**.
  - **Window reset:** a gap of **2 seconds** without scroll activity resets both (a fixed constant). A quick burst followed by a pause does not accumulate toward the next burst.
- **App scope:** any social app's feed the user selects — its own list, presets pre-checked Facebook, Instagram, Twitter/X, TikTok, Reddit, LinkedIn, Snapchat; any app can be added or removed. Independent of the Reels & Shorts targets (§4) and of the adult-content scan list (§5).
- **Mechanism:** the Accessibility Service counts `TYPE_VIEW_SCROLLED` events and elapsed time within the window for a selected app. When both thresholds are met, a brief (**1–2 s**) translucent pause overlay appears and dismisses itself (fades from ≈1.8 s, gone by ≈2.6 s; a tap dismisses it too). The window then resets and counting begins again — friction can recur through a long session.
- **Overlay copy — locked:** **"Still looking for something, or just scrolling?"** / **"এখনও খুঁজছেন কিছু, নাকি শুধু স্ক্রল করে যাচ্ছেন?"** — a reflective question, not a directive. No control is drawn over the paused app (no back button).
- **[Off]** no counting, no overlay. **[Threshold reached]** the pause overlay, auto-dismiss, scrolling resumes — not a block, not a countdown lock.
- **Technical feasibility flag (critical):** slowing another app's scroll velocity is **not achievable through public Android APIs**; the AccessibilityService can observe scroll events but cannot throttle touch input in another process. The overlay pause is the practical equivalent of friction and still needs real-device validation (overlay timing, OEM event reliability — `06_Plan.md` Phase 0.5). UI copy must describe the *experience* (a brief pause that nudges you to notice), never promise that scroll "slows down".

---

### 3b. Strict Focus
A study session that cannot be ended early — and a standalone timed mode.

**Sessions default.** Focus Hub → *Focus tools* → Strict Focus sets the default for new Study sessions (`AppPreferences.strictFocusDefault`, default OFF). The Session Review before **Begin** (§9) carries the same switch per session, pre-set from that default.

**A strict session (focus phase):**
- **Stop is disabled**; the Emergency Allowance (§8) does not apply. **Pause is locked too** — the Pause control stays visible but dimmed and a tap only explains ("Strict Focus: no pausing — the session runs until the timer ends." / "স্ট্রিক্ট ফোকাস · পজ করা যাবে না"). The break that follows keeps Pause / Resume.
- **No other app can be opened while the session runs — not even the Allowed Apps.** Tapping any app shows the Strict Focus screen ("A Strict Focus session is running. No other app can be used until the timer ends." / "Back to the session"); leaving Focus Harbor (Home / Recents) brings the session screen back to the front through the Accessibility service.
- The session ends **only when the timer ends**, or through the **once-a-day bypass** below. The normal break follows and Strict Focus lifts for the break (ending a break early keeps the §9a PIN + Allowance rule).
- **A phone restart abandons the session:** the elapsed part is logged in the Timeline as *"Strict Focus session abandoned"* and Protection Health (§15) lists it under Needs Attention until acknowledged.
- **The session screen** (`03_UI_Spec.md` §7.9): while strict, no "Today · ongoing …" sub line; the session keeps the "◎ Strict Focus" badge + its subject as the title.

**The once-a-day bypass.** A running Strict Focus — the standalone mode or a strict Study session — can be **ended once a day** by verification: any biometric modality offered by Android's native BiometricPrompt, or the Self-Lock PIN, from the Strict Focus page ("End once a day · biometric or PIN"), the Strict Focus block screen ("End once a day") or the locked X on the session screen (it opens the same sheet). The bypass sheet (`03_UI_Spec.md` §7.7): "End Strict Focus?" / "End the strict session?", the line "It would end by itself in hh:mm. After this, the next bypass is tomorrow.", a neutral biometric-verification control that invokes the system prompt, "Use the Self-Lock PIN instead", Cancel. A bypass ends the session at once; the day is remembered (`AppPreferences.strictBypassDay`) and a second bypass the same day is refused ("Today's bypass is already used — Strict Focus ends when the timer ends."); the page says "Today's bypass is used …" until the next day. The Emergency Allowance never applies. Keep Me Out and Safety Mode keep their own release rules.

**Strict Focus mode (standalone, timed).** The page's "Strict Focus mode" card (`03_UI_Spec.md` §7.4): **Turn on** → the **timer sheet** with the Study minute ruler at **5 / 10 / 15 / 20 / 25 / 30 / 45 / 60 / 75 / 90 / 120 / 150 / 180 / 240 min, 30 min default**; the range card "hh:mm → hh:mm" (now → end) with the sub line "30 min · only Focus Harbor is usable · no pause, no early end"; the checkbox "I understand: it can't be ended early or paused — except once a day with a biometric check or Self-Lock PIN."; **SLIDE TO START** (off until the box is ticked — the tick is the gate); Cancel. Sliding starts a strict block for the chosen minutes: the session screen titles it "Strict Focus" (the badge is its only name — no centre title, no "Session 1 of 4"), Pause and the X locked, no minimise; when the timer ends the mode ends by itself — no break, nothing logged as study. While it runs the page shows "On · ends hh:mm", the time left to the second, and "End once a day · biometric or PIN" (or "Today's bypass is used …"); under the hero a 2 × 2 grid of rule tiles — No pause · No early stop · No other apps · One bypass a day; then the "Strict Focus for Study sessions" switch, *How it works* (four steps: the sheet, the lock, the bypass, a restart), **Open Study** (the prototype's *Try it outside the app* button is prototype-only — not built, §0b).

**A strict Study session** goes Session Review → **Continue** → the timer sheet above the review (§9) → the box ticked → Slide to start.

---

### 3c. Keep Me Out
Lock yourself out of chosen apps for a set time, without building a Focus Profile. **Where:** Focus Hub → *More focus tools* → Keep Me Out.
- Pick one or more apps (the App Blocker list, §6) and a duration — **Lock me out** opens the **timer sheet** (`03_UI_Spec.md` §7.7) with the Study minute ruler at **15 / 30 / 45 min · 1 / 2 / 3 / 4 / 6 / 8 / 12 / 24 h, 1 h default**; the range card "hh:mm → hh:mm" (now → when the lockouts end) with the sub line "N apps locked · ends by itself · Release with PIN draws from the Emergency Allowance"; the checkbox "I understand: lockouts end by themselves at their time; Release with PIN uses minutes from my Emergency Allowance."; SLIDE TO START; Cancel.
- Each lockout is a temporary "Block entirely" for that app (`AppPreferences.keepMeOutJson`: app, startedAt, until, source `keep_me_out`).
- Opening a locked-out app shows the **Keep Me Out screen** — "<App> stays closed until <time>. Release with your Self-Lock PIN draws from the Emergency Allowance." — with *Got it* and *Release with PIN*. **Release = a Temporary Unlock exactly like App Blocker** (§6 / §8: Self-Lock PIN, minutes drawn from the shared pool, `sourceAction = app_blocker`, scope "Keep Me Out · <app>"). The App Blocker list marks the app "Keep Me Out · 2h left".
- Lockouts end by themselves at their time and are listed on the Keep Me Out screen with the remaining time; blocked attempts count in Reports like any other block. **Whitelisted apps cannot be locked out** (the §6 whitelist rule wins). The four system apps are never among the apps it can close (§3i).
- **Panic Mode** (§3g) uses the same mechanism for its 10-minute lockout (source `panic`, labelled "Panic Mode").

---

### 3d. Safety Mode
A stronger protection level for a chosen window — a hard evening, an urge, a deadline. **Where:** Focus Hub → *More focus tools* → Safety Mode.
- **Turn on** opens the **timer sheet** with the ruler at **30 / 60 / 120 / 240 / 360 / 480 min · 6 AM, 6 AM default**; the range card "hh:mm → hh:mm" (now → when the window ends) with the sub line "N Safety List apps blocked entirely"; the checkbox "I understand: ending it early needs my Self-Lock PIN and a confirmation; the Emergency Allowance cannot lift it."; SLIDE TO START; Cancel (`AppPreferences.safetyModeJson`: on, until, safetyList).
- **While ON:** (1) every app on the **Safety List** (pre-checked: Instagram, Facebook, Facebook Lite, YouTube, TikTok, X, Reddit, LinkedIn, Snapchat; the user unchecks / checks) is blocked entirely — the block screen says "Safety Mode is on" and offers *Got it* and *Open Calm Space*; (2) Reels & Shorts needs no three strikes — **the first attempt starts the 10-second hard-lock** (§4), and the lock screen names Safety Mode; (3) Adult Content Protection responds with **Exit immediately** whatever its own setting says (§5); (4) Mindful Scroll runs at its lowest thresholds (**3 scrolls / 10 s**) on every Safety List app even if Mindful Scroll itself is off (§3a).
- **Ending Safety Mode before the window ends requires the Self-Lock PIN and a confirmation** ("End Safety Mode now?"); the Emergency Allowance cannot lift it and no Temporary Unlock is offered on its block screen.
- Safety Mode blocks through the same Accessibility service as Main Protection and **needs Main Protection on**; if the service is down, Protection Health (§15) reports that, not Safety Mode, as the cause. The window's end and the active effects are shown on the Safety Mode screen; the Focus Hub card shows "until <time>".
- The four system apps are never targets (§3i).

---

### 3e. Honesty Reminder
A reflective pause before a habit app opens — the app waits and is asked a question; **nothing is blocked**. **Where:** Focus Hub → *More focus tools* → Honesty Reminder. Card: "A pause and a question before a habit app opens".

**Settings** (`AppPreferences.honestyReminderJson`): **On / Off** (default OFF) · **Pause length** — *3 s / 5 s / 10 s / 20 s / 30 s* (default **5 s**; note: "Minimum 3s. Opening the same app repeatedly in one day automatically makes the pause longer (3 → 5 → 10 → 20 → 30s). It starts again at midnight.") · **Your reminder** — one text line shown on the pause screen (empty = the default line **"Stop scrolling, start living!"**) · **After the pause** — *Show the question popup* (default) / *Open the app automatically* (note: "Question popup: as before — “What are you opening this for?” with Continue / Go back. Automatically: the app opens as soon as the countdown ends, no popup.") · **When** — *Every time* / *Once per app per hour* / *Only during Study sessions* · **Apps** — pre-checked Instagram, Facebook, YouTube, TikTok, X, Reddit (editable; independent of every other app list) · a today card (*Pauses today · Shown today · Opens today · Time in pauses today*) · *Outside the app* (a preview of the pause screen, then the question card) — the prototype's *Try it outside the app* button is prototype-only, not built (§0b).

**Step 1 — the pause (a full-screen overlay before the app comes to front; the same mechanism as the Keep Me Out screen):** the app icon + name; a card with a **ring that fills as the countdown runs** (centre: *pauses today*) and the pills *"N opens today"* / *"Xm in it today"*; the caption *"Total screen time today · Xh Ym"*; a **breathing ripple** — three rings and a centre dot that swell and shrink with *Breathe in / Breathe out* alternating every 4 s (the §11 rhythm); the **big countdown number**; **the user's reminder line**; *"Honesty Reminder · Pause Ns"* plus *" · longer pause"* when the ladder moved up; one button, **Go back** (back to the launcher — the app does not open and the pause is not counted). No skip, no dismiss.

**Auto-lengthening (per app per day):** the first open of an app waits the chosen length; every further open of the *same* app that day moves one step up the ladder 3 → 5 → 10 → 20 → 30 s (capped at 30 s); another app starts again from the chosen length; everything resets at midnight (lazily, on the first read of the new day). A finished pause counts: `opens[app] + 1`, pauses today + 1, paused time + its length.

**Step 2 — the question (locked copy):** when the countdown ends, a card with **"কীসের জন্য খুলছেন?"** / **"What are you opening this for?"**, the app's name, and two buttons — **Continue** (the app opens) and **Go back** (returns to Home). **No text field** — nothing to type, nothing to store. With *Open the app automatically* selected, the app opens by itself the moment the countdown ends (no card); an automatic open counts as *shown* and sets `last[app]`, so *Once per app per hour* behaves exactly as after Continue.

**Rules:** nothing is blocked either way; **nothing is typed or stored** and nothing is counted except "Shown today" and the pause numbers — all kept on the phone and reset at midnight. Whitelisted apps are not reminded; neither step runs during a hard-lock or Panic Mode (a running pause is cancelled). A blocked app (App Blocker / Keep Me Out / Focus Profile / Strict Focus / Safety Mode) is still blocked first.

**Turning it off is a two-step:** the toggle opens a **30-second** countdown — *Take a 30-Second Breath* — with *Pauses today* / *Opens today* and two buttons: **Keep active** (closes; nothing changes) and **Turn Off** (disabled until the 30 seconds are over; reads "Turn Off (Ns)" while waiting). Turning it on is immediate.

---

### 3f. Quick Toggle — outside the app only
There is **no Quick Toggle screen or card inside the app**. What remains are the outside-the-app controls:
- Two Android **Quick Settings** tiles — ***Focus Harbor*** (Main Protection on / off; turning it off runs the same Pause / Complete-off flow as §2c, so the Self-Lock PIN is asked wherever the app asks for it) and ***Safety Mode*** (starts the 1-hour window, §3d; tapping it again starts the PIN-confirmed end). Tiles show the live state ("Protection ON", "until 6:00 AM").
- The ongoing-notification action **"Calm me down"** (Panic Mode, §3g).

---

### 3g. Panic Mode
An immediate brake for a craving moment — one tap, nothing to configure. **Entry points:** the *Panic Mode* card at the top of **Calm Space** (§11) — the first card under the intro, with a *Calm me down* button — and the notification action *Calm me down* (§3f).
1. The app in front is closed.
2. A **60-second calm-down screen** takes over the phone like the §4 hard-lock (no dismiss, no skip): the dark calm background, the Calm Space breathing circle, the **locked copy "আপনি নিরাপদ। শ্বাস নিন."** / **"You're safe. Breathe."**, and the countdown.
3. When the countdown ends, **Calm Space opens on Breathing**.
4. The app that was in front is locked out for **10 minutes** through Keep Me Out (§3c), listed there as "Panic Mode" (`AppPreferences.panicModeJson`: calmSeconds 60, blockMinutes 10, lastAt).

No PIN, no Allowance, nothing selected first; if no app was in front, steps 2–3 still run. Panic Mode never places calls, sends SMS or uses location, and nothing about it is tracked beyond the Keep Me Out entry.

### 3h. (reserved — the former "App Opening Pause" lives inside §3e)

---

### 3i. Lock My Phone
**Where:** Focus Hub → *Focus tools* → **Lock My Phone** (card: the `mdi-cellphone-lock` glyph, "Everything closes except the apps below", a status badge Off / On · until) → its own screen.

**What it does:** while it is on, **the whole phone is locked** for the chosen time: only the four system apps (Phone, Contacts, Messages, Camera — never blocked), **up to three apps the user picks before turning it on**, and Focus Harbor itself open; everything else shows the **lock screen**.

**The page** (`03_UI_Spec.md` §7.5): the status card — off: "Lock My Phone / Everything closes except the apps below" + **Turn on**; on: "On · until hh:mm · N left" with **Lock screen** and **End early**; a fixed list of the four system apps "Always open · never blocked"; **Your 3 apps** — chips of the other apps (the system apps are never among them; a fourth pick is refused with a toast); the "How long" line; *How it works* (four steps) — the prototype's *Try it outside the app* button is prototype-only, not built (§0b).

**Turning it on:** **Turn on** opens the **timer sheet** with the ruler at **5 / 10 / 15 / 20 / 30 / 45 / 60 / 90 / 120 / 150 / 180 min (5 min … 3 h), 1 h default**; the range card; the checkbox "…until it ends everything else stays closed — ending early needs my Self-Lock PIN and a confirmation"; **Slide to start**; Cancel. **Sliding opens the lock screen at once.**

**The lock screen** (`03_UI_Spec.md` §7.6) — **the phone's only screen while the lock lasts**: not the launcher, not Android settings, not Recents — the home bar and the Back / Home gestures bring it back; a tap on a closed app names it ("<App> stays closed while the phone is locked"); closing an allowed app returns to it. Content, top to bottom: the brand row (shield glyph + "Focus Harbor"); the closed-app line; the **clock card** (the remaining time to the second — "20:00", "19:59" …, over an hour "1:00:00" — with "UNLOCKS hh:mm" under it and a 3 px progress line); a two-card row — **the parachute key** (the count 1 / 0, "key left today") and **the Wave preset card** (the preset's photo, "WAVE PRESET", the name, 13 dots; dimmed to 55 % while the shown preset is not playing; a tap anywhere = play, a second tap = pause; a horizontal swipe ≥ 36 px = next / previous preset in a ring — while the shown preset plays the next one plays in its place, otherwise the swipe only browses; **only the 13 presets play from this screen** — no mix, My Audio, Quran, shuffle or any other sound control; whatever was playing before the lock is left alone until a preset is tapped, which then plays in Wave's one player; nothing is stored — the browse position is in memory); the small dimmed **"End early · Self-Lock PIN"** pill; **SLIDE TO EXIT** with the parachute knob — dragging it ≥ 85 % of the track **spends the key and unlocks** (the bar is off when no key is left: a drag only explains); the **even grid of the apps that still open** — Phone · Contacts · Messages · Camera + the chosen apps (0–3) + Focus Harbor, 62 px tiles, five per row (four when there are more than five), no "Open while locked" label.
- **The parachute key = the unlock key, one per day, no carry-over:** spent by the slide (the lock ends; toast "Unlocked with the key — today's key is used"); an unused key is not kept for the next day; the count resets with the calendar day (`AppPreferences.lockKeyDay`).
- **Always-on display:** after **10 s** without a touch the screen dims to the clock card alone on black (the dim time with seconds and "ends hh:mm"); any touch brings the full view back and restarts the 10 s; a playing preset keeps playing.
- **No notification while the phone is locked:** the "Lock My Phone on" notification is not fired, every in-app notification is held back (a banner already up is cleared when the lock screen comes), and the "Lock My Phone ended" notifications after the key slide and after the timer are dropped — the toasts stay.
- It follows the tick, ends by itself when the time passes, and **holds even with Main Protection off** — it is a lock, not a protection feature; a whitelist entry or a Temporary Unlock does not lift it.

**Ending early:** the Self-Lock PIN, then the confirmation **"Unlock the phone now? — Every app opens again; your other blocks stay as they are"** (Keep it locked / Unlock now). **The Emergency Allowance cannot lift it.**

**The way back from inside the app:** while the lock lasts, **Home shows the banner "Phone locked · until hh:mm · Lock screen ›"** (§2c-ii) and the Lock My Phone page's on-state has the **Lock screen** button — both open the lock screen at once. With the lock off there is no banner and no button.

**Order with the other tools:** the four system apps first (never blocked); then a strict session; then the phone lock; then Safety Mode, Keep Me Out, the Focus Profiles, the App Blocker — on a locked phone a blocked app shows the lock screen even where another block would have shown its own card. Focus Harbor itself always opens.

**Data:** `AppPreferences.lockphoneJson` (`on`, `until`, `apps` 0–3, `startedAt`); nothing is logged as a session.

---
## 4. Reels & Shorts Blocker (Home → Quick Access → Reels & Shorts)

The toggles are grouped by app, in this fixed order — **Facebook · Facebook Lite · Instagram · YouTube · TikTok** — and a platform row only appears if the app is installed.

| App | Surface | Default | Rule |
|---|---|---|---|
| Facebook | Reels & short videos (< 3 min) | **ON** | mandatory block |
| Facebook | Full videos | OFF | optional |
| Facebook Lite | Reels & short videos (< 3 min) | **ON** | mandatory block, same rule as the main Facebook app |
| Facebook Lite | Full videos | OFF | optional |
| Instagram | Reels | **ON** | mandatory block |
| Instagram | Stories | OFF | optional |
| YouTube | Shorts | **ON** | mandatory block |
| YouTube | **Comments off** | OFF | optional — with it on the comment section under a video or Short stays closed: opening it shows a block card ("YouTube Comments are off", one **Got it** button) and the video keeps playing; the 3-attempt lock is **not** counted for comments (short-form feeds only); the rest of YouTube (Home, subscriptions, watch page, search) is never affected |
| TikTok | **the whole app** | **ON** | full-app block — TikTok's content is overwhelmingly short-form, so blocking the whole app is the practical equivalent of a Reels & Shorts-style block |

- **Facebook Lite** is tracked as its own entry (separate package, `com.facebook.lite`), independent of the main Facebook app (`com.facebook.katana`): enabling blocking for "Facebook" does not automatically cover Facebook Lite — each must be toggled and detected on its own, though their feature set must stay identical.
- **TikTok is not also a separate App Blocker entry** — one toggle, here, controls it; do not duplicate it as an independent App Blocker target. It counts as a "short-form surface" for the attempt counter and the hard lock.
- **The attempt counter is per app, not per surface, and it survives the block card:** Instagram Reels and then Instagram Stories are two attempts of one count. "Got it" sends the user Home; reopening the same app and tapping a blocked surface again is the next attempt. It resets to zero only when the 10-second lock ends, or when a blocked surface of a **different** app is attempted (each app has its own count). "Bypass with PIN" on the card is never an attempt and never shortens a running lock; while a Temporary Bypass is active, attempts are not counted.
- **[Attempt 1]** → block card **"Attempt 1 of 3"** → Home. **[Attempt 2]** → "Attempt 2 of 3" → Home. **[Attempt 3]** → the app is force-exited → **full-screen hard-lock countdown, 10 s, no other app usable, no dismiss / skip** → countdown ends → the user is returned to Home, counter 0. **Safety Mode on → the first attempt locks** (§3d).
- **Temporary Bypass:** separately from the hard-lock, the user can request a PIN-gated Temporary Bypass of Reels & Shorts blocking, drawing from the shared Emergency Allowance (§8) — the same mechanics as App Blocker's Temporary Unlock. It is a deliberate, PIN-confirmed action taken beforehand; the Reels & Shorts settings screen offers this action while Main Protection is on, enforcement is operational, and no Quick Pause is active. It does not shorten or skip an already-triggered 10-second hard-lock countdown, which stays non-dismissible.
- **Stories** behave exactly like the other surfaces (toggle on → opening Stories is an attempt with the same card / counter / lock; toggle off → Stories open normally and are never counted). **Known gap:** Facebook Lite has no Stories toggle although the real Lite app has Stories — adding `fbl_stories` awaits the human's decision; do not add it silently.
- **Try it** — prototype-only (§0b): the button opened the simulated launcher; not built.
- **[Error state]** — if the Accessibility permission is revoked, this screen shows a blocking banner: "Reels & Shorts blocking requires Accessibility permission", with a direct link back into Protection Setup (§1).

---

## 5. Adult Content Protection (on-device, real-time AI content scanning)
A second layer on top of DNS-level website blocking (§1's AdGuard Family DNS), not a replacement for it.

### Scope — selected apps, not system-wide
- The user selects which apps / surfaces are scanned through an App Blocker-style selection screen.
- **Browser / websites** is always available as a scan target (a toggle) — an additional layer above DNS filtering; it is on by default.
- **Preset suggested targets** (pre-checked on first visit; the user can uncheck): Facebook, Instagram, YouTube, plus the Browser.
- **Custom apps:** any other installed app can be added from a searchable picker, the same pattern as App Blocker's list (§6).
- **Explicitly not in scope:** proactive scanning of the device's gallery / local storage, and scanning of apps the user did not select. Detection runs only on content actively rendered on-screen, in real time, within the chosen targets.
- **[Off]** no scanning occurs, and no other screen may claim adult-content protection is active.

### Battery / performance behaviour
- **Scan Frequency** (Settings → Protection → Adult Content Protection): **High / Balanced / Battery Saver**, independent of the response mode. Higher tiers scan more aggressively (a shorter throttle interval between scans on screen-content-change events); Battery Saver scans less often. Default: Balanced.
- Detection is **event-driven**, not continuously polling — it triggers on relevant AccessibilityEvent types (e.g. window content changed) within a selected app, then throttles / debounces so it does not re-run on every minor UI change.
- Scanning pauses automatically whenever the **screen is off or locked** (nothing is visible to scan) — always, regardless of the frequency setting.
- Scan Frequency interacts with, but is distinct from, **Low RAM Mode** (`04_TRD.md` §5.7): Low RAM Mode affects the model size / resolution; Scan Frequency affects how often scanning runs at all. Both are adjusted independently.

### User-configurable response (Settings → Protection → Adult Content Protection)
Exactly two response modes plus a full off-switch — no other modes:
1. **Blur** — detected content is blurred in place; the user can tap to reveal it if they choose (not a hard block).
2. **Exit immediately** — the offending app / browser is force-exited the moment content is detected (a direct exit — no countdown; simpler than the §4 3-strike pattern).
3. **Off** — detection fully disabled.

**[Blur mode, content detected]** blurred in place, a small "tap to reveal" affordance, no app exit. **[Exit mode, content detected]** the user is immediately removed to Home, no countdown screen. **[Screen off / locked]** scanning suspended until the screen is on and unlocked. **[No apps selected]** the Browser is still scanned by default; the list shows its presets pre-checked on first visit.

### Dependencies / open items (feed into Phase 0.4 / 0.5)
- The exact on-device model / pipeline is **not selected** (`04_TRD.md` §2) — this section defines *behaviour*, not the detection algorithm.
- Real-time Accessibility-based screen scanning is performance-sensitive — it ties directly to Low RAM Mode (`04_TRD.md` §5.7) and to the OEM-fragmentation feasibility review (`06_Plan.md` Phase 0.5).

---

## 6. App Blocker & Usage Limits (Home → Quick Access → App Blocker)

- App list (searchable) with a per-app choice: **Block entirely / Set daily time limit (custom minutes) / Whitelist (never limited)**. **TikTok is not here** — it lives in Reels & Shorts (§4).
- **The four system apps are never blocked** (standing rule; §3i): the default Phone (dialer), Contacts, Messages and Camera are listed as fixed rows "System app · always open — never blocked by anything" with an Always-open badge and **no control**; they cannot be blocked, limited or whitelisted. The same rule holds for every other list that can close an app — Focus Profiles, Keep Me Out, Safety Mode, Strict Focus, Study Mode's Allowed Apps, the Honesty Reminder, the adult-content scan targets, Lock My Phone.
- **Smart Limit Enforcement (approved sequence):**
  1. A warning appears shortly before the daily limit runs out.
  2. On reaching the limit, the app blocks as usual.
  3. If genuinely needed, the user can **Temporary Unlock** with the Self-Lock PIN (no Guardian PIN — unchanged policy).
  4. Temporary Unlock time is **deducted from the Pause & Emergency Allowance** (§8) — it is not a free, separate override; it draws from the same pool (30 min default / 180 min cap).
  5. The daily limit itself still resets at its normal scheduled time regardless of any Temporary Unlock used.
  6. Repeated app-open attempts after the limit is hit still get blocked — persistence does not bypass it.
  7. **Without the PIN, the limit cannot be overridden** by any other means.
- **[Limit reached]** the app locks for the remainder of the day; daily reset at **midnight local time** (the 4 AM boundary of §9 is specific to Study Mode only).
- **Website Blocker sub-section:** the distracting-website list (custom add), adult-website protection (DNS-driven, not a user-managed list), and blocked-website management (view / remove custom entries). **[Blocked website visited]** the browser does **not** force-exit; the page **redirects in place** to a safe destination — the preset `https://www.hadithbd.com/` by default, or the user's own custom redirect site — on every hit, not just the first.
- **Whitelist sub-section:** Work Apps / Study Apps — exempt from both App Blocker and Focus Profiles simultaneously.
- **[Accessibility permission missing]** a blocking banner with a link into the setup step (§1).

---
## 7. Focus Profile (Home → Quick Access → Focus Profile)

**The week runs Saturday to Friday (D-125):** Active Days are shown in that order, day runs are compacted in that order, and every weekly view in the app starts on Saturday.

A **profile is the schedule**: name + start / end + Active Days (or a Temporary date) + the apps it blocks and its rules. No template picker, no separate app-group profiles, no repeat-end ("duration") picker — Active Days toggles are the only recurrence mechanism.

**The list** (`03_UI_Spec.md` §7.3): a "Profiles" label with a **+ Add** pill; each card = a round clock icon (34 px) · bold name (15.5 px) · one compact line "Sat–Wed • 9:00 PM - 11:00 PM" (day runs as ranges; "Every day" / "প্রতিদিন" when all seven are on; a Temporary profile shows the formatted date, e.g. "Dec 20, 2027 • 9:00 PM - 11:00 PM") · an **On / Off switch on the right** (saved at once with a toast) · chips **Built-in** (lock) / **Block apps (N)** / **Temporary** / **Notification block** / **Honesty reminder** · the Now / next badge; a switched-off card is dimmed. Cards: padding 10 × 12 px, 94 px tall.

**The three built-ins** — **Student Focus · Productivity · Night Detox** — are always listed first: names fixed, cannot be deleted (no button; refused by hand), but time / days / type / apps are editable; **they arrive switched Off** so nothing blocks until the user turns them on, and a switched-off profile really never blocks. Defaults: Student Focus 21:00–23:00 Sat–Wed; Productivity 09:00–17:00 Mon–Fri; Night Detox 23:30–06:00 every day. The user's own profiles ("+ Add" → name + apps) carry a red outlined **Delete profile** (confirm first; schedules that used one keep their apps as a Custom list).

**The edit sheet** (sticky header: back · "Edit profile" / "New profile" · green Save, clear of top system bars and display cutouts via safe drawing insets together with the Focus Profile screen header): PROFILE NAME · DURATION = two big START / END cards with a round arrow between · ACTIVE DAYS with a "N days selected" pill · the RULES card: **App Block — N apps blocked** with a sub-row (up to five app badges · "N Selected" · an Edit pill that unfolds the app chips; a new profile shows the chips at once) · **Schedule type** Regular / Temporary (a DATE card in the START / END style opens the date wheel for Temporary) · **Notification Block** switch (off by default; while a profile with it on is running, non-whitelisted apps' notifications are silenced — Notification Control (§14) shows "active now", the block screen says notifications are muted) · **Honesty Reminder** switch (heart-handshake icon; off by default, subtitle "Off — follows the Focus Hub setting", on: "Runs while this profile is active — the pause, then the question (apps and timing from the Focus Hub)"). **Honesty on = the Honesty Reminder (§3e) runs whenever this profile is active, even with the Focus Hub switch off; off = the Hub switch decides.** Apps, pause length and the after-pause behaviour always come from the Hub.

**Time picker:** a centred modal titled Start / End Time — the big readout (e.g. 11:00 PM), an AM / PM segment, HOURS and MINUTES wheel columns (12 / 60 values, three visible, the chosen one large and centred, its neighbours dimmed; wheel, drag or tap — the value nearest the centre wins), Cancel / Done; Done writes back into the START / END card. **Date picker (Temporary):** the same wheel modal with DAY 1–31 / MONTH / YEAR = this year + 5; Done writes `YYYY-MM-DD`; a past date is refused with a toast; the day is clamped to the month's length.

**No overlap texts on the screen** — only the label row, the cards and + Add. The rules themselves hold:
- **[Conflict state] — "Most Restrictive Rule Wins":** overlapping profiles all apply simultaneously and the most restrictive combined blocking rule wins — the union of their blocked apps. No profile's allowlist can cancel another overlapping profile's block (a block always wins over an allow from a different profile).
- **Temporary Bypass:** within an active profile's window the user can request a PIN-gated Temporary Bypass (the Self-Lock PIN) that draws from the shared Emergency Allowance (§8); it ends automatically when the drawn time runs out — the same mechanics as App Blocker's Temporary Unlock (§6). The active profile card exposes **Bypass with PIN** only while Accessibility enforcement is operational, Main Protection is on and no Quick Pause is active. The draw targets that profile only; another overlapping profile and any independent App Blocker rule continue to apply.
- **[Empty state]** (no user profiles yet — the built-ins are always there) illustration + "Create your first schedule."

---

## 8. Pause & Emergency Allowance (reached from the Protection card's toggle, a block screen's "Bypass with PIN", or the Pause screen)
One shared system for every time protection is lifted for a while.

### 8a. The shared daily Emergency Allowance
One single pool — **default 30 min / day, user-configurable up to 180 min** — shared across **four** actions, not four separate allowances:
1. **App Blocker — Temporary Unlock** (§6)
2. **Focus Profile — Temporary Bypass** (§7)
3. **Reels & Shorts — Temporary Bypass** (§4)
4. **Focus Session (Study Timer / Pomodoro) — Early Exit** (§9a)

Spending time via any one of these reduces what is left for all the others — there is no per-action allowance. (Keep Me Out's "Release with PIN" draws with `sourceAction = app_blocker`, so it shares the pool too.) Turning Main Protection **off** is not one of the four — it is a PIN-only gate with no allowance charge (§16 / §17).

### 8a-i. Quick Pause (minutes from the pool for nothing in particular)
On the Pause screen the user may take **1 / 5 / 10 minutes or Custom (1–180 min)** from the pool without any blocked app in front — the card title reads "Quick Pause" while nothing is in front. **A quick option is disabled if the remaining allowance is less than that option's value** — with 8 minutes left, 1 and 5 min stay available, 10 min is disabled, and Custom can go up to 8 min at most. The Pause screen also shows the daily allowance setting (the reset time), the Extra Emergency Grants card ("N of 2 available today · 10 min each · once a day · separate from the shared allowance — for Temporary Unlock/Bypass and Focus Session Early Exit only", the active pauses with "only actual time used is deducted"), and the Pause History with a Clear control.

### 8b. The pause sheet
One PIN-gated request sheet serves the four actions (App Blocker, Focus Profile, Reels & Shorts, the Study Early Exit) — opened by **Bypass with PIN** on a block card, the active Focus Profile card or the Reels & Shorts settings action; *Release with PIN* on the Keep Me Out screen; or the break's early-exit control (`03_UI_Spec.md` §7.7).
- **Standard form:** the title ("Pause protection?" / the action's name), the line naming what is paused, **"Shared allowance · N min left today"**, the chips **1 · 5 · 10 min** and **Custom…** (an inline − N + stepper, 1 … 180, never more than what is left) — *a quick chip is disabled when the remaining allowance is less than its value*, then a separate row **"Extra Emergency Grant — up to 10 min · N of 2 left today"** with **Use a grant** (disabled when none is left), the Self-Lock PIN pad, **Pause protection** (disabled until a PIN is typed), Cancel. When both the pool and the grants are exhausted the sheet shows the exhausted copy (and when the next reset is).
- **Break Early Exit form:** the break's remaining minutes are a single flat draw — "Remaining break: N min · drawn once when the break ends early", **Use N min** from the pool (disabled when the pool is short) or **Use a grant**; no chips, no custom.
- **Pause without a block in front (Quick Pause, §8a-i):** the same chips 1 / 5 / 10 / Custom from the pool, taken straight from the Pause screen.

### 8c. Actual usage metering
**The actual time used is deducted, not the originally selected duration** — select 10 minutes and return after 4, only 4 minutes come off. This survives app close, process death and restart without losing the correct remaining state, and prevents double-charging when more than one of the four actions is active at the same time. When the pool (or an in-progress unlock / bypass) runs out, the relevant unlock / bypass ends immediately and blocking resumes.

### 8d. Daily reset
Default reset time **00:00, user-configurable** (`AppPreferences.emergencyAllowanceResetTime`). At the configured reset: (1) every active Temporary Unlock ends; (2) every active Temporary Bypass ends; (3) blocking resumes everywhere it had been paused; (4) the pool refills for the new day; (5) both Extra Emergency Grants (§8e) become available again. An unlock / bypass from the previous day never continues past a reset.

### 8e. Extra Emergency Time
**Two extra grants per day, each up to 10 minutes, kept separate from the pool** — a grant never deducts from the pool and vice versa; the 2-grant counter is shared across the four actions. Each grant is usable exactly once per day; both return at the next reset. Remaining / used grant state persists.

### 8f. Edge cases & data integrity
- Reconcile every active unlock / bypass correctly after a process death (no lost or double-counted elapsed time).
- An unlock / bypass that had already expired must never silently resume after a device restart.
- Changing the reset time must keep the logic consistent (no double reset or skipped reset from the change itself).
- A clock or timezone change must never inflate the remaining allowance.
- Concurrent unlock requests must not race into a double deduction.
- When the pool or a grant runs out the blocking state restores — never a stuck "still unlocked" state.

### 8g. Pause History & Complete Off
- **Pause History** (on the Pause screen): timestamp, duration, what was paused, and whether it drew from the pool or an Extra Emergency Grant. (Returning early ends the pause; the unused minutes return to the pool.)
- **[Allowance exhausted]** Quick Pause buttons disabled, copy explains when the next reset happens; the Self-Lock PIN or Complete-Off still requires PIN entry regardless.
- **[Complete Off requested]** the PIN modal; a wrong PIN → inline error governed by the Self PIN Lockout Policy (§16a) — the same PIN / lockout system, not a separate one. Complete Off turns Main Protection **off** until the user turns it back on (no timer). The Extra Emergency Grants are offered inside the pause sheet (§8b), not here.

---

## 8h. Global rules for the four actions
- A Temporary Unlock / Bypass is always PIN-gated (the Self-Lock PIN) and always draws from the pool — a grant is never automatic.
- **"Got it" on a block card sends the user Home** — it never opens the app.
- **Every block screen has exactly one primary action** — "Bypass with PIN" where the rule allows it and "Got it" where it does not (a strict session, a hard-lock, Safety Mode, Lock My Phone, Panic Mode's calm screen, the Reels & Shorts block card after Safety Mode).
- **The four system apps are never blocked** by anything (§3i).
- **Keep Me Out / Panic Mode** release follows §3c; **Safety Mode** end follows §3d; **Strict Focus** ends only by timer or the once-a-day bypass (§3b); **Lock My Phone** by time, key or PIN (§3i).

---
## 9. Study Mode (`Study` tab)

The screen's head is `h2` **Study Mode** (বাংলা "স্টাডি মোড") with the Study settings button at its right — no "Study" eyebrow above it.

The Study tab is a hub, not one stacked page. Top to bottom:
1. **The compact hero** — "TODAY · RESETS AT 4 AM" / **"You studied 50m"** / the subject split ("Physics 50m") and a small goal ring. The hero ring is a conic gradient of per-subject arcs in the subjects' own colours (the same mapping as the Insights donut): each arc = the subject's share of today's minutes × the goal percent; the remainder is the outline colour; the centre shows the goal percent.
2. **The Pomodoro card** — the "Pomodoro" kicker; the big time (25:00); the **minute ruler** (`03_UI_Spec.md` §7.8: a tick every minute 5–90 — 86 ticks 9 px apart — a taller labelled tick every 5, a 2 px forest centre needle; the tick under the needle is the focus length; scroll-snap, drag, wheel or tap; a running session hides the ruler); the caption "Physics · Focus 25 min · break 5 min"; the duration chips **25m Pomodoro / 50m Focus / 90m Deep** (fixed durations only — no "∞"); the rows **Subject** (a bottom sheet: the subjects with their colour dot and "50m today", a check on the current one, "No subject" = a freeform session, "+ Add subject"), **Allowed apps** ("3 usable during sessions and breaks" → item 6), **Notification Block** (the switch; "Muted during study sessions" / "Notifications still arrive"); and the green **▶ Start session** (the Session Review follows).
3. Two small rows: **Manual Log** (→ item 2a) and **Timeline** (→ Insights' timeline). *(There is no Ambient Sound row — Study has no sound option of its own; the full-screen session view carries a calm-sound icon, and Study shows no player bar. Wave is the only sound engine.)*
4. **Four tabs:**
   - **Insights** — the date + **Today / Last 7 days / Last 30 days**; "Study time" with the **timed · manual split**; the 7-day log bars; the **Subject share** donut + legend sorted by minutes with %; the **Timeline** — "last 7 study days · sessions + breaks", rows tagged Timed / Manual / Break (a today's manual row shows the pencil + × instead of its badge).
   - **Goals** — the daily-goal ring "50m of 4h" · "3h 10m to go · about 8 sessions of 25 min" or "Goal reached — every extra minute is a bonus." · **Change goal** → Study settings · the progress bar · **Days you hit your goal** — 7 circles, today marked · "Last 7 days … of 28h" with "Weekly target = daily goal × 7." · **Subjects this week** bars.
   - **Subjects** (item 1) — rows with the colour dot, "50m today · 100 %", a pencil → the rename sheet; **Add**.
   - **To-Do** (item 5) — "Add a task" + plus, "N of M done · Clear completed", check rows with ×.

**Items:**
1. **Subjects** — create / list / edit. Add / Edit sheets offer **12 colours** (forest, sage, clay, blue, mustard, violet, rose, teal, brown, …); Edit saves name + colour.
2. **Study Timer (Pomodoro engine)** — the only Pomodoro timer in the app; scoped to a Subject or freeform. §9a.
2a. **Manual Log** — add study time without running a timer: subject chips · a minutes stepper 1–600 · a **DATE card** (START / END style) that opens the Focus Profile's centred wheel picker (DAY / MONTH / YEAR; the YEAR column runs **this year − 5 … this year**; Done **refuses a future date** — toast "The date can't be in the future"; today and every past day are accepted) · "Save entry". **Always tagged "Manual"** in the Timeline / Insights, visibly distinct from "Timed" — never silently mixed. A second card **"Today's manual entries"** lists the current study day's manual rows (colour dot · subject · time · minutes) with a **pencil** and an **×**; edit mode shows the entry in the form with "Today" in place of the date (the day never changes), the line "You are editing an entry you added today — its minutes and subject can change.", **Update entry** + **Cancel** (toast "Entry updated"; nothing new is logged); delete asks "Delete this entry? — The entry you added today is removed. Timer-tracked sessions are never touched." (Cancel / danger **Delete**; toast "Entry deleted"). The date resets to today whenever the screen is left.
3. **Insights** — subject-wise study time; see the tab above.
4. **Goals** — the Daily Study Goal (default **4 h**; 1 h … 16 h in 15-minute steps, set on Study settings' goal ruler — 61 ticks, a label every hour, 44 px per hour); progress bar; completed time.
5. **To-Do List** — create / complete / track study tasks.
6. **Allowed Apps** — the apps usable during active Study sessions **and breaks** (default Calculator + Notion). Under a strict session nothing is usable (the pill reads "No apps until it ends").
7. *(retired — the Ambient Sound item was removed; see the note above.)*
8. **Timeline** — the chronological Study Session + Break history (inside Insights).
9. **Keep** — mechanism to "hold" / resume a study session or routine; the exact UX is **not detailed — an open spec gap**: build no more than a simple resume-last-session affordance and flag before building anything more.

**Study settings** (`03_UI_Spec.md` §7.8): Pomodoro — Focus 5–90 min (every 5) · Short break **1–14** · Long break **15–30** · Long break every 2–6 sessions; the **Daily Study Goal** card (the figure "4h" + the goal ruler); **Allowed Apps**; and a **Reset** card — a confirm dialog ("Reset study settings?" — Cancel / Reset) that restores **25 / 5 / 15 · every 4, the daily goal 4 h, and the Allowed Apps list (Calculator + Notion)**; subjects, sessions, to-dos and breaks are untouched; while a session runs the reset is refused with a toast.

**Study day boundary — 4:00 AM device local time.** "Studied Xh Ym today", the Daily Study Goal and day-based Study streaks reset at 4 AM, not midnight (one real late-night session is not split into two "days"). **This is specific to Study Mode** — App Blocker's daily limits stay at midnight and the Emergency Allowance at its own configured reset.

**Demo data** (prototype only): the prototype seeds a Study history once per saved state (subjects, 21 sessions over five study days including two manual logs, 14 breaks, four to-dos, three Allowed Apps, a 4 h goal) so the screen can be reviewed with content.

### 9a. Study Timer — Pomodoro State Machine

```
[Idle] --(Start session)--> [Session Review] --(Begin / Continue)--> [Focus Session running]
[Focus Session running] --(complete)--> [Short Break running] (auto-starts)
[Short Break running] --(complete)--> [Focus Session running] (auto-starts)
… repeats; every 4th completed Focus Session --> [Long Break running] (15–30 min, auto-starts)
[Focus Session running] --(pause)--> [Paused] --(resume)--> [Focus Session running]   (not under Strict Focus)
[any running state] --(user stop = Early Exit)--> [Idle], logged as incomplete for that segment
```

- **Session Review:** tapping Start does not launch the session immediately — a review appears first showing the session's **Allowed Apps** list (item 6), a one-line reminder of the break rules, the **Strict Focus** switch (pre-set from the Hub default; its row reads "Strict Focus — no early end, no pause, no other apps · one bypass a day") and the **Begin** confirm. With the Strict Focus switch **on**, **Begin reads "Continue"** and opens the **timer sheet above the review** (`03_UI_Spec.md` §7.7): title "Start the strict session?", the plain figure of the Study timer's length with the line "The Study timer's length — set on the Study tab" (no dial and no ruler — the length is set only on the Study tab), the "hh:mm → hh:mm" card (now → when the focus phase ends), the checkbox "I understand: the session can't be ended early or paused — except once a day with a biometric check or Self-Lock PIN.", **SLIDE TO START** (off until the box is ticked), Cancel (→ back to the review, Strict still on). With Strict Focus **off**, Begin starts the session directly.
- **Running-state screen** (`03_UI_Spec.md` §7.9) — a dedicated full-screen, always-dark view: subject + "Today · ongoing · Session N of M" (the round position; a break names the session just completed; a new round restarts at 1 after the long break) — **under Strict Focus no "Today · ongoing" line**, the "◎ Strict Focus" badge + the subject are the whole header; a desk-and-lamp line drawing; the phase; the big countdown; a thin progress line; the subject's time today and Today's total counting live (the countdown and the two stats flip together on one clock); Pause / Resume (locked and dimmed under Strict Focus — a tap only explains) and a hide-bars control top-right; the bottom bar = rotate (left) · **X** (centre — ends the session only on a **3-second hold**, a ring fills while holding; under Strict Focus it opens the once-a-day bypass sheet, §3b) · minimize (right; non-strict only). To the left of Pause / Resume a round **calm-sound icon** (`audio-lines`): tap → Forest Walk plays through Wave's one engine, tap again → off; the button is lit (forest fill, `volume` icon) while a sound plays. **No player bar on this screen — the icon is the only sound control here.** The bars fade after 6 s without a tap; any tap brings them back. **Rotation is allowed on this screen and the Clock only** — the rotate button, the side panel's button, and on a touch device held sideways the screen lays out landscape by itself; leaving returns the phone to portrait. Landscape = two columns (drawing left, phase + big time + divided stats right). Ending the session returns to the Study tab; the Strict Focus block screen's "Back to the session" opens this view.
- **[Break running]** — only the Allowed Apps are usable (the same list as the focus phase — no separate break whitelist); a non-allowed app triggers the same interception as the other blocks. **[Break running, sound]** — Wave is usable during a break as any other allowed feature (there is no player bar on the session screen itself).
- **Completion:** sound + visual notification on every segment transition (own-notification sound / vibrate per `04_TRD.md` §4).
- **Tracking requirement:** every completed Focus Session writes a record of its duration and, if attached, the Subject (`StudySession`, `05_Schema.md` §2.6) — this feeds the Study reward summary on Home / the Study tab.
- **Early Exit and the shared allowance:** stopping a running session early is one of the four actions sharing the Emergency Allowance pool (§8a) — if the Early Exit is a deliberate, PIN-confirmed bypass of a Break restriction (rather than simply abandoning an incomplete Focus segment with no restriction active), it draws from the pool the way App Blocker / Focus Profile / Reels bypasses do.
- **Under Strict Focus** (§3b): no Stop, no Pause, no other apps (not even the Allowed Apps), the session screen returns to the front through Accessibility, only the timer (or the once-a-day bypass) ends it; a phone restart abandons the session (logged, listed under Protection Health → Needs Attention).

---
## 10. Wave (`Wave` tab)

Single scrollable workspace, no internal sub-tabs. Section order: **Header → the Now Playing hero (with the preset tile row under it) → the Ambient Sound Library (with its category chips and search) → YouTube Audio → My Audio → Quran Audio → Credits.** (The floating island player above the tab bar is the persistent mini-player — §10k.)

**Redesign rule:** any redesign of Wave — layout, visuals, structure, or aligning presets with another app — is **additive only**. No library sound (§10d), no preset (§10c) and no saved My Mix (§10g) may be removed; all existing ones keep working. Renaming or re-composing a preset is a separate explicit decision, never a side-effect of a redesign. **Sound ids never change** — Loved sounds and saved mixes key on them.

### 10a. Header
"**Wave**" + the subtitle "**Your personal sound space**" + a search icon (opens the global Search, §18, which indexes the 60 sounds and the 13 presets; a Sound / Preset result opens Wave with it playing). Minimal — no decorative illustration. The heading band carries a **light tint** of the shown hero photo's top tone (`color-mix(in srgb, <top tone> 30 %, page colour)` over the band's last 12 px, dissolving into the photo); the tint fades out when the hero scrolls under the sticky header and returns when it scrolls back.

### 10b. Now Playing hero
- **The hero photo** (`03_UI_Spec.md` §7.10) is the **loaded preset's** realistic photo (the human-approved set; 13 presets + a dedicated **default photo** — a misty mountain valley — shown with no preset: idle, own mix, saved mix, Quran / My Audio only, after Clear all). A mix loaded over a preset shows that preset's photo. On the photo only a bottom text shade in the photo's own dark tone remains; the photos are never regenerated or tinted.
- **Hero content:** the composed title (below), the playback status, Play / Pause, and the row of preset tiles under the hero.
- **Mix naming (composed from the sounds):** with no preset loaded — two or three sounds → their names joined (e.g. *Light Rain · Thunder · Wind*); more than three → the first three + " · +N"; one sound → its name. A loaded preset → the preset's name. The hero title, the mini-player row and the default name in the save sheet all follow this rule — no "Mix · N" / "My Mix N" placeholders (a saved mix may be renamed to anything).
- **Per-sound volume, master volume, progress (where the source supports it), Clear All** live in the floating "In this mix" mixer (§10f). When multiple sounds are active, all are listed clearly.

### 10c. Sound Presets — 13 ready-made combinations (the human-specified list)

| # | Preset | Sounds · volume |
|---|---|---|
| 1 | **Deep Focus** | Brown Noise 55 · **Binaural Alpha 30** |
| 2 | **Rainy Café** | Light Rain 50 · Café 55 |
| 3 | **Late-night Coding** | Rain on Window 50 · Keyboard 30 · Brown Noise 30 |
| 4 | **Monsoon Night** | Rain on Tent 65 · Crickets 30 · Thunder 30 |
| 5 | **Thunderstorm** | Heavy Rain 65 · Thunder 55 · Wind 20 |
| 6 | **Forest Walk** | Jungle 60 · River 35 · Birds 30 |
| 7 | **Beach** | Waves 65 · Seagulls 20 · Wind 20 |
| 8 | **Cozy Cabin** | Campfire 55 · Rain on Window 45 · Wind 20 |
| 9 | **Study Hall** | Library 60 · Paper 25 · Clock 15 |
| 10 | **Night Train** | Inside a Train 60 · Light Rain 30 |
| 11 | **Garden Dawn** | Birds 45 · Beehive 15 · Wind in Trees 30 |
| 12 | **Riverside** | River 65 · Crickets 20 · Wind 22 |
| 13 | **Rainy Window** | Rain on Window 60 · Light Rain 32 · Keyboard 18 |

Volumes are 0–100. Where the list named a sound outside the library the human chose the substitute: Monsoon Night's "Rain on Tin Roof" → **Rain on Tent**; Forest Walk's "Missouri Woods" → **Jungle** (Tin roof and Forest stay pending candidates, §10e).

- **The preset row** is a horizontally scrolling row of **photo tiles** under the hero: each preset a 132 × 88 px rounded tile (12 px radius) showing its approved realistic photo with the preset icon + name on a dark gradient at the bottom edge; the current preset is ringed in sage. **Tap = load + play** (tap again = pause). Loading a preset is just a starting point — the user customises it freely afterwards. **Saved mixes** (§10g) appear as chips at the end of the same row.
- **Shuffle** is a shuffle icon inside the Now Playing player (not on the tiles) — a **surprise mix**: each tap picks **2–3 random sounds out of the whole 60-sound library at random volumes (30–70 %)**, replaces the current mix and starts playing; every tap gives a new surprise; the button is never dimmed and has no on / off state.

### 10d. Ambient Sound Library — 60 sounds across 8 categories
Searchable (through the header search, §10a) and filterable by category chips. **Category chip order:** **All · Rain · Nature · Animals · Places · Transport · Things · City · Noise · Loved** — Transport sits immediately to the right of Places. Tapping a chip keeps the chip bar where it was (rows keep their horizontal scroll across the re-render; the grid has a min-height so a short category does not pull the page up). Every sound card is the same height — the name is always one line (ellipsis only as a guard).

**Tile sub-line:** a Noise sound shows its **brief** (below); every other tile shows its category name; a sound that is in the current mix shows "**in mix · N %**" in place of either. Per sound: play, add-to-mix, per-sound volume once added, remove from mix, see which are active. The **Loved** chip lists the sounds the user hearted (`AppPreferences.waveLovedJson`).

- **Rain (8):** Light Rain · Heavy Rain · Thunder · Rain on Car Roof · Rain on Umbrella · Rain on Tent · Rain on Leaves · Rain on Window
- **Nature (10)** — tile accent `--olive`: River · Waves · Waterfall · Droplets · Campfire · Wind · Wind in Trees · Jungle · Walk on Leaves · Howling Wind
- **Animals (9):** Birds · Crickets · Owl · Seagulls · Whale · Cat Purring · Beehive · Frog · Horse Gallop
- **Places (9):** Airport · Underwater · Laboratory · Office · Restaurant · Library · Subway Station · Café · Night Village
- **Transport (6)** — chip icon `tb-train`, its own category again immediately right of Places: Train · Inside a Train · Airplane · Sailboat · Rowing Boat · Submarine
- **Things (7):** Keyboard · Typewriter · Paper · Clock · Ceiling Fan · Boiling Water · Vinyl Effect
- **City (5):** Busy Street · Traffic · Highway · Road · Crowd
- **Noise (6)** — chip icon `tb-headphones`: Brown Noise · Pink Noise · White Noise · Binaural Alpha · Binaural Beta · Binaural Gamma

**60 total** (8 + 10 + 9 + 9 + 6 + 7 + 5 + 6). The five additions of the last round (Howling Wind, Horse Gallop, Binaural Alpha / Beta / Gamma) are genuine entries in the Moodist catalogue the Credits caption names, so the caption stays truthful at 60. "Forest" and "Tin roof" are **not** in this 60 — separate, not-yet-verified bonus candidates (§10e).

**The six Noise briefs (the human's exact words — do not reword or translate):** Brown Noise — "deep and warm" · Pink Noise — "soft, like rainfall" · White Noise — "bright, blocks voices" · Binaural Alpha — "10 Hz, calm. headphones" · Binaural Beta — "15 Hz, alert. headphones" · Binaural Gamma — "40 Hz, sharp. headphones". The binaural three are beat frequencies between the two ears (carrier 200 / 220 / 240 Hz, beat 10 / 15 / 40 Hz) and need headphones; on a loudspeaker they are an ordinary tone.

**In the prototype every sound is synthesised in-browser** (`prototype/parts/audio.js` — one recipe per sound; no audio file is shipped). For the Android build two options exist: (a) ship real Moodist recordings once each licence is verified (§10e), or (b) port the synthesised recipes. Either way the sound ids, names, categories and briefs above are the contract; the Credits caption must stay equal to the library count (§10m).

### 10e. Sound Asset Licensing (critical — do not skip)
For every one of the 60 sounds (including Walk on Leaves and the five later additions — **no asset ships until verified**) and the 2 pending bonus candidates (Forest, Tin roof), track: sound name, category, original source, original creator, direct source / download URL, license name, attribution requirements, commercial-use permission, redistribution permission, and a verification status (`pending_verification` / `license_verified` / `approved_for_release` / `rejected`) — the `SoundAsset` table (`05_Schema.md` §2.10b). **Do not bundle or ship any audio asset until it reaches `approved_for_release`.** Moodist's own app code is MIT-licensed, but that does **not** make its third-party audio recordings MIT / CC0 / Pixabay-licensed — each recording's actual license must be checked individually, especially the name-similar entries (Rain on Window, Café, Night Village, Frog, Vinyl Effect) and the two pending candidates.

### 10f. Multi-Sound Mixer
Play multiple ambient sounds simultaneously; adjust individual + master volume; remove individual sounds; **Clear All**; see all active sounds at a glance — compact, never cluttered. The mixer is reachable inside the Now Playing player and, from the floating island player, as the floating **"In this mix"** panel over a blurred screen (`03_UI_Spec.md` §8c) with a **save icon** beside its title (→ §10g), the master volume and **Clear all**.

### 10g. My Mixes — max 3
There is no "My Mixes" card grid. Saved mixes live **at the end of the preset row** (§10c) as chips: save from the icon beside "In this mix" in the floating mixer (a save sheet with the composed default name), **tap = play · pencil = edit · × = delete**, **max 3** (a fourth is refused with a message). The SoundMix rows (`05_Schema.md` §2.11) keep their sound ids; deleting a library sound is impossible (§ the redesign rule), so a saved mix never breaks.

---
### 10h. (reserved — YouTube Audio was removed)
The YouTube Audio card, its actions and state are gone: the sources card holds **My Audio** only. (The hard constraints of the retired feature still apply to anything YouTube-related that may return: never download / extract / redistribute YouTube audio; never promise background playback beyond what the embedded player supports — state any real limitation plainly in the UI.) The Reels & Shorts "YouTube Comments off" toggle (§4) is unaffected.

### 10i. My Audio
The user's own device audio through the **Storage Access Framework only** — a single file (`ACTION_OPEN_DOCUMENT`) or a whole folder as an auto-advancing, looping playlist (`ACTION_OPEN_DOCUMENT_TREE`); no broad storage / media permission is ever requested. Common formats (MP3 / WAV / M4A / OGG where the engine allows), repeat / loop controls, background playback where permitted, mixable with ambient sounds. The playing file's displayed name is its real filename — never blank, garbled or a placeholder.

- **Chip row: File · Folder · Recent.** **Recent** (clock icon + count) unfolds the most recently played **audios — at most 10, newest first, deduped by name** — each row music icon · name · "Audio · time" · ▸; tapping plays that audio. **Folder recents are a separate list — at most 3 — above the audio rows** (folder-open icon · folder name · "N files · time"); tapping plays the folder (its files become the playlist, the first plays). **Clear recent** (right of the RECENT label) empties both lists — toast "Recent cleared"; playback is not stopped. The loaded card's line reads "Folder · <name> · N files" for a folder.
- **A picked file that cannot be played** shows the toast **"This audio file could not be played."** / "এই অডিও ফাইলটি চালানো যায়নি।" (the prototype's browser-worded message is prototype-only, §0b; the pair is in `strings/strings-docs-only.json`).
- The lists persist **by name** (`DeviceAudioPlaylistState.recentJson`); the real app keeps the persisted URI per `05_Schema.md` §2.12a so a row plays directly. A saved entry whose file is not available shows muted with "pick again". Empty state: "Nothing played yet — what you play shows up here (10 audios, 3 folders)."

### 10j. Quran Audio
Streaming through approved Quran Foundation / Quran.com sources (the prototype's live stream is everyayah.com, `quranSource` = `stream`; a device-generated `demo` tone exists for offline checking); Surah selection; reciter selection; Play / Pause / Next / Previous Surah; progress bar; resumes the last position across restarts, tracked per Surah + reciter (`QuranProgress`). Mixable with ambient sounds, but **only on explicit user action** — never auto-mixed without the user choosing to.
- **Offline downloads (D-113):** every one of the 114 surah rows in the Live-stream surah list carries a **download glyph button on its right** (Lucide `arrow-down-to-line` — **not in the prototype's 172-glyph bundle; add it** as the 174th glyph, same outline style and 1.9 stroke; a download is per *surah + selected reciter* — the same URL the stream plays, one file per surah). Tapping it starts the download at once (no confirm, no auto-download, mobile data allowed, no Wi-Fi-only rule); the button becomes a round progress with the percentage (**"Downloading · 45 %"**), and when the file is complete it becomes the existing **`check`** glyph with the label **"Downloaded"** and the toast **"Surah downloaded · {name}"**. A failed download deletes its partial file, returns the button to the download glyph and, if the sheet is open, toasts **"Download failed. Check your connection and try again."** A download keeps running while the user leaves the sheet or the Wave tab; it is cancelled only by **Clear Quran audio** (§16d) or uninstall. Files live in the app's private storage (`filesDir/quran/<reciter>/<NNN>.mp3`) and are listed in `QuranOfflineAudio` (`05_Schema.md` §2.12b).
- **The source segment becomes Live stream · Offline** (the prototype's second option, the device-generated *demo* tone, is prototype-only and is not built): **Live stream** = the 114-row list with the download buttons; **Offline** = only the downloaded surahs — each row *N · name · reciter short name · size* — with **play** and a **remove** glyph (the existing **`trash`**; confirm **"Remove this downloaded surah? {name} ({size})"** → toast **"Removed"**), or the empty state **"No surah downloaded yet. Download one from the Live stream list."** Playing an Offline row plays the local file (no connection) and makes that reciter the current one, so Next / Previous stay within it. In the Live-stream list, a surah that is already downloaded for the selected reciter plays from the phone; every other surah streams exactly as before. Downloads are user-initiated only; nothing is fetched in the background on its own. (Strings: EN | BN pairs in `strings/strings-docs-only.json`; the Bengali is agent-written and flagged for review, like all copy.)
- **Quran × My Audio — they never play at the same time:** starting one pauses the other (both stay loaded in the one player; nothing is unloaded). The ambient mix is **independent** — it keeps playing alongside whichever of the two is playing. The shared play / pause (hero, Home card, the island) resumes the mix plus **the source that was playing when the player was paused**; the per-row buttons in the mixer, the sources card, the Quran sheet and the My Audio sheet each swap between the two. The island sub line shows the paused one as "· paused".
- **The island thumb badge says what leads** (§10k): the round **book** badge while Quran audio leads, the round **music** badge only while My Audio is loaded and leads (it opens the My Audio sheet) — exactly one badge.

### 10k. Background Playback & the Persistent Mini-Player
- A proper Android media-playback service (Media3 / MediaSession): persistent media notification, lock-screen controls, audio-focus management, correct interruption handling, resume where appropriate, no unnecessary battery drain. Crossfade may be supported between compatible local / ambient tracks.
- **The in-app island player** (`03_UI_Spec.md` §8c) — app-wide: whenever Wave audio is playing and the user is anywhere outside the Wave screen, a **thin one-row player** sits just above the bottom nav: the hero photo as its thumb (with the one badge, §10j), the title (composed name or preset), the sub line (the sounds or the source, "· paused"), Play / Pause, and a close ✕. Tapping it jumps into Wave. It is absent on the Study **session** full screen only (which has the calm-sound icon, §9a); the Study tab, Manual Log and Study settings show it like every other screen.
- **One engine** (§10l): stopping / adjusting from the island, the Wave screen and the system notification all stay in sync.

### 10l. Unified Engine (reaffirmed)
Exactly one audio engine in the whole app — the Wave tab, the mini-player, the session screen's calm-sound icon, the lock screen's preset card (§3i) and the system notification all drive the same underlying session. Never a second library, a duplicate white-noise player, a second mixer or a second engine.

### 10m. Credits
Placed at the very end of the Wave screen, after every sound category — clear, readable, unobtrusive (not copying Moodist's or any reference app's credits design). Content: credit **Moodist** (MIT-licensed app code; third-party recordings under their own respective licenses — Pixabay Content License, CC0, individually verified — never a blanket claim that every sound is Moodist / CC0) with links to `https://moodist.mvze.net/` and `https://github.com/remvze/moodist`, plus any per-asset creator credit a specific license requires (§10e). **Never imply a sound is Moodist-sourced unless it actually is.**

**The caption in the prototype (EN):** "**60 recordings come from Moodist, an open-source ambient sound app by remvze. Its sounds are under the Pixabay License or CC0.**" with the two links. **Hard rule: the figure in the caption always equals the library count** — 60 today; if a sound is ever added or removed the caption changes with it. (The Bengali copy of the caption is agent-written — human review before any store listing.)

---
## 11. Calm Space / Craving Support (Home → Quick Access → Calm Space AND Focus Hub)
Six activities plus the Panic Mode card — a craving / urge-resistance tool, **not an emergency feature**: no emergency contacts, calling, SMS or location sharing anywhere in this flow. **Two entry points, one single feature** — Home's Quick Access and Focus Hub open the same Calm Space. The Calm Space icon is `mdi-sprout` everywhere (the Breathing Exercise row inside Calm Space keeps `wind`); the Panic Mode card uses the siren glyph on a clay tint.

### Entry
- A single tap from either entry point opens Calm Space directly (the activity picker — no confirmation modal, no forced activity).
- **Panic Mode (§3g)** is the first card under the intro line — *Panic Mode · One tap · 60 s calm-down · then back here* with a **Calm me down** button (clay tint). One tap runs §3g: the app in front is closed (none, when started from here), the 60-second calm-down screen takes over, then Calm Space opens again on Breathing. It is not a seventh activity and is not counted among the six.
- **No special Android permission is required for any of the six activities.**

### The activities
1. **Breathing Exercise** — Guided Breathing (the 4 s inhale / 4 s exhale loop), Box Breathing and other simple patterns. **Fixed 10 minutes, zero persistence** — nothing changed about its duration or privacy.
2. **Mindful Pause** — a pause with no prescribed breathing pattern — just consciously stopping. Durations **1 / 3 / 5 minutes** (user picks). Zero persistence.
3. **Grounding Exercise** — 5-4-3-2-1 sensory grounding: 5 things you can see, 4 you can feel, 3 you can hear, 2 you can smell, 1 you can taste. Each step has **Found one** and a second button that follows the state: **"Skip this step"** / "এই ধাপ এড়ান" until **all n** things of the step are found (one "Found one" is not enough; "Found one" stops counting at n), **"Next step"** / "পরের ধাপ" once all n are found, and **"Done"** / "হয়ে গেছে" on the last step once all are found. Moving on with nothing found also moves on — nothing is scored (footer "1 / 5 · found or moving on — nothing is scored"). After the fifth step a **completion screen** replaces the steps: a sage ring with the hand icon that pops in once (no confetti, Calm Space's own colours only), "Grounding complete — well done" / "গ্রাউন্ডিং শেষ — সাবাস", five filled dots, "Five steps, one at a time. Take one more slow breath and notice where you are now. Nothing was saved.", and **Back to Calm Space**. Leaving Grounding any way (Back, X, the tab bar — also mid-session) resets the counter, so opening it again always starts a fresh session at 5. Zero persistence.
4. **Brain Dump / Worry Journaling** — free-form writing (thoughts, fears, worries, unfinished tasks, feelings) with Save / Edit / Delete; no mandatory format. **Persisted, local-only** — the deliberate exception to the zero-persistence rule, because its value requires it.
5. **Thought Labeling / Reality Check** — treat a negative thought as a thought to examine, not a confirmed fact — prompts like "What am I thinking?", "Is this a fact or a worry?", "What evidence do I have?", "Is there another explanation?" Zero persistence (no saved answers) unless the user is actively using Brain Dump alongside it.
6. **Worry Time** — schedule a specific time + duration to deliberately think about worries later rather than right now: custom time, custom duration (− 15 + minutes), optional reminder notification, save worries for later. **Persisted, local-only**, like Brain Dump.

### Calm Space Settings
Two independent toggles:
- **Thought Labeling / Reality Check:** ON shows the activity; OFF hides it entirely.
- **Worry Time:** ON keeps the activity and its scheduled reminder active; OFF hides the activity **and cancels the reminder**. Re-enabling is always available.
- **Daily worry time:** a centred **TIME card** in the middle of the Daily worry time card (label "Time" / "সময়", the chosen time large, no icon) that opens the Focus Profile's wheel time picker — title "Worry Time" / "দুশ্চিন্তার সময়", 12-hour HOURS / MINUTES columns under one big readout, AM / PM, Cancel / Done; Done writes the time and the card and the "7:30 PM · 15 min" header update in place. Default 18:00, 15 min, reminder on.

### Calm Sounds Integration
Not a seventh activity — the **"Play Calm Sound"** card reuses Wave's one audio engine (§10) and **plays right here** (it no longer opens Wave). The card is the control: *Play Calm Sound · Forest Walk preset · plays right here* with a round play button → tap loads and plays **Forest Walk** (jungle · river · birds) and the card reads **Playing · Forest Walk** (*Woods, river, birds · tap to pause*, pause button, sage tint) → tap pauses the whole player (**Forest Walk · Paused · tap to resume**) → tap resumes. While it plays, the island player shows at the bottom as on every other screen; paused off Wave it hides, so the card is the control. No separate sound player is built for Calm Space.

### UX rules (all six activities)
- Opens quickly; no mandatory setup.
- No streak, score or mandatory goal of any kind.
- Any activity can be stopped mid-way, any time.
- **No activity may be presented as a medical treatment or a guaranteed anxiety cure** — simple self-help tools, not clinical claims.

### Privacy rule (hard constraint)
- **Breathing Exercise, Mindful Pause and Grounding Exercise remain fully zero-persistence** — no database row, no analytics event, no Reports metric, no Dashboard count, no streak (`01_PRD.md` US-31).
- **Brain Dump and Worry Time are the sole exceptions**, storing data **locally on-device only, never cloud-synced**, because their value requires persistence. A deliberate, scoped carve-out — not a reopening of the rule for the other activities (Calm Sounds is a Wave shortcut, not its own persisted activity).
- Journal content is treated with particular care: **no analytics on journal content, no export without explicit user action** (no export feature exists).

---
## 12. Clock, Timer & Stopwatch (Home → Quick Access → Clock, and Focus Hub → More focus tools → Clock)
Three independent, distraction-free, full-screen utilities — Clock, Timer, Stopwatch — one shared implementation with two entry points.

### 12a. Full-screen immersive mode (all three)
- Hides the app header, the bottom nav **and the phone's own status bar** (true immersive — both system bars).
- The default state shows only the utility's main display — no Settings, no section name, no nav controls, no labels.
- Exit via the Back gesture or a temporarily revealed exit control (below).
- Entering / exiting this mode does not affect bar visibility anywhere else.

### 12b. Auto-hide controls (shared across all three)
- **Tap anywhere** → reveals the **Clock / Timer / Stopwatch switcher** (a pill segment), a **rotate** button, a **settings** entry (the sheet "Clock, Timer & Stopwatch") and a round **✕ exit**.
- Controls stay visible for **2 seconds** after the latest interaction; every new tap restarts the countdown. Interacting with a visible control never hides it mid-interaction — the countdown resumes once the interaction finishes.
- Auto-hide never pauses or interrupts a running Timer / Stopwatch.
- **Exception — Timer completion:** when the Timer hits zero, controls (and the completion readout) **stay visible** until the user dismisses or resets. A sound alert plus the original set duration (e.g. "Timer complete — was set for 10m 00s").

### 12c. Clock
- **Three styles: Digital · Analog · Flip** (`AppPreferences.clockStyleJson.clock`; default Digital). Switch by **long-press on the face** (cycles Digital → Analog → Flip) or in Clock settings; the choice is remembered per mode.
- **Digital** — large time (hours / minutes primary, seconds smaller), the date below; bold tabular numerals (no digit-width shifting), no decorative / thin fonts.
- **Analog** — a dial with hour / minute hands, the exact readout and the date beside it.
- **Flip** — two dark flip cards (hours · minutes) with a split line and a date row on the first card, the top flap folding on every change; the digits centred on the split line (measured font metrics); stacked in portrait, side by side in landscape.
- Landscape: a larger clock, centred, the date in a subtle smaller format.

### 12d. Timer
- **Three styles: Ring (default) · Digital · Flip** (`clockStyleJson.timer`). Ring — a large countdown with a circular progress indicator; Digital — big digits, the total underneath, a thin progress bar; Flip — minutes over seconds cards (an hours card when ≥ 1 h).
- Controls: Start / Pause / Resume / Reset. Presets **1 m · 5 m · 10 m · 25 m · Custom** (inline − min +), inside the seconds card (flip) or beside the display.
- **Only one Timer can run at a time** — no multi-timer in this phase.
- Portrait: large display, controls within thumb reach below the cards (never overlapping them). Landscape: display and controls side by side (presets / pause-reset always reachable).
- Runs accurately through auto-hide, orientation change and screen-off (§12f).

### 12e. Stopwatch
- **Three styles: Digital (default) · Analog · Flip** (`clockStyleJson.stopwatch`). Digital — hours / minutes / seconds / centiseconds, tabular numerals; Analog — a dial with a sweep second hand and a minute hand, the exact readout underneath; Flip — compact minutes / seconds cards, centiseconds underneath, an hours card after 1 h; the latest lap + centiseconds in the same slot.
- Controls: Start / Pause / **Lap** (⚑) / Reset (↻); laps in a sheet — lap number, individual lap time, total elapsed, the latest highlighted.
- Portrait: display above, controls below, laps vertical. Landscape: display one side, laps the other.
- Laps and elapsed time survive orientation changes without resetting.

### 12f. Orientation & wake behaviour
- **Rotation is allowed on this screen and the Study session screen only** — nowhere else in the app. The screen follows the physical orientation even with system Auto-Rotate off; on a touch device held sideways the two rotatable screens lay out landscape by themselves; each has its own portrait / landscape layout (not a stretched portrait); leaving returns the phone to portrait.
- Orientation changes never reset a running Timer / Stopwatch or clear laps.
- **Screen wake-lock:** held only while a Timer or Stopwatch is actively running (not for a static Clock, not when idle / paused-and-abandoned). State stays correct even if the screen turns off mid-run.

### 12g. Explicitly separate from the Study Timer
This Timer / Stopwatch is a **general-purpose utility, fully separate from the Pomodoro engine** (§9a): no shared timer engine, running-state flag or notification channel; starting / stopping one has no effect on the other. Do not refactor them into a shared engine without explicit sign-off — they are kept separate on purpose (Pomodoro auto-cycles Focus / Break segments and ties into Study tracking; this Timer is a single flat countdown with no segments or tracking).

### 12h. Design system
The existing Focus Harbor palette only (`03_UI_Spec.md` §2) in both themes — no new colours for this section. Sizes: Clock Digital 160 px digits (150 px rotated), Analog dial 210 px, Timer flip 280 × 230 portrait / 230 × 200 rotated, Stopwatch flip 240 × 190 / 200 × 170, Stopwatch analog dial 200 px, Stopwatch portrait digits 92 px (centiseconds 56 px); flip cards 308 px with 284 px digits in portrait.

---

## 13. Reports & Insights — the Productivity Overview
**Entry point:** Home's Hero Stat Row (§2b) is the single entry point — there is no tab and no separate Settings entry.

- **Tabs: Daily / Weekly / Monthly.** Daily: Total Screen Time, Per-App Usage, Blocked Attempts, Ads / Websites Blocked, Focus Time, Study Time, Daily Progress. Weekly: Weekly Summary, Usage Trends, Focus Trends, Study Progress, Weekly Productivity. Monthly: Monthly Usage, Monthly Focus, Productivity Trends.
- **Additional:** progress bars, a Digital-Wellbeing-style usage graph, the Focus Streak counter, Time Saved, To-Do Progress, the hourly usage distribution, notifications silenced.
- **[Empty state]** no data in the selected range: "No activity yet in this period."
- The screen time and time-saved figures are the same the Hero Stat Row shows.

---

## 14. Notification Control (Settings → Notification Settings)
- **App-specific notification silencing:** a searchable app list, each with a toggle to silence its notification banners — the App Blocker list pattern (§6) but a fully independent toggle set: silencing an app's notifications does not block / limit the app, and vice versa. Default silenced: Reddit, X; every other app OFF.
- **"Silence during Focus Session" toggle** (default ON): when ON, all non-whitelisted apps' notifications are suppressed for the duration of any running Pomodoro Focus Session (§9a) or an active Focus Profile window (§7); whitelisted apps (§6) are exempt. A Focus Profile's own **Notification Block** switch (§7) silences the same way while it runs ("active now" is shown here).
- **Focus Harbor's own notifications** (a separate section, always shown, never affected by the silencing rules): Focus Session segment transitions (start / end of Focus / Break) · Study Session completion · Timer completion (§12) — each with its own **Sound** and **Vibration** toggle (all default ON).
- **[Conflict state]** an app both notification-silenced and whitelisted: both rules apply independently — do not treat whitelisting as "never silence notifications".
- **[Lock My Phone on]** every in-app notification is held back while the phone is locked (§3i).

---

## 15. Protection Health & Quick Fix
Reachable from Focus Hub (the Quick Fix card) and Settings (the Protection Overview), and from a "Fix a problem" link anywhere a blocking feature shows an unexpected failure.

### 15a. Overview status (3-tier)
- **Healthy** — every required component works.
- **Needs Attention** — something is wrong and needs the user's attention, but protection is still partially functioning (an abandoned strict session is listed here until acknowledged, §3b).
- **Error** — a critical component is down and protection is meaningfully broken.

Distinct from each feature's own Active / Inactive / Scheduled / Paused status (§17) — never merged into one indicator.

### 15b. Detailed diagnostic statuses (per component)
Each diagnosed component shows one of: **Active** (working) / **Inactive** (off) / **Permission Required** / **Service Not Running** / **Configuration Error** / **Checking** (in progress).

### 15c. Diagnosed components
1. **Private DNS** — is AdGuard Family DNS actually active.
2. **Accessibility Service** — granted **and** actually running (not granted-but-dead).
3. **Display Over Other Apps** — permission present.
4. **Main Protection** — are its required components all functioning together.
5. **Individual Blocker Health** — App Blocker, Focus Profiles, Reels & Shorts, each checked independently.

### 15d. Quick Fix action (per diagnosed problem)
For each problem: the cause / explanation, the current status, a **Fix Now** button, a direct link to the relevant Android settings screen, and an automatic re-check on return.
- **Grant** (not granted) → deep-links to the OS settings screen, same as §16's Permissions screen.
- **Repair** (granted but still not working) → an **in-app soft reset only** (re-registers AccessibilityService listeners, clears stuck foreground-service / detection-state flags). **Honest framing, locked:** Repair fixes Focus Harbor's own stuck state; it never changes an OS permission or a manufacturer's battery policy, and the copy must never imply otherwise.
- The app cannot grant a permission on its own — it can only deep-link there. After the user returns from Android Settings the app **re-checks** rather than assumes success, and never displays Healthy until the problem is confirmed resolved.

This screen does not replace §1's First-Time Setup or §16's Permissions screen — it is the ongoing troubleshooting companion.

---

## 16. Settings (`Settings` tab)
**Grouped, not flat** — the items render under clear section headers with visual differentiation between groups (`03_UI_Spec.md` §8d); the grouped structure is locked, the exact icon / spacing treatment is a UI pass.

| Group | Rows |
|---|---|
| **Protection** | Protection Overview · Protection Settings · Adult Content Protection |
| **Productivity** | Study Settings |
| **App Experience** | Appearance · Language · Splash animation · Notification Settings · Dashboard Customization · Customize Focus Hub |
| **Account & Security** | Permissions · Commitment & Security |
| **Data & Privacy** | Data & Storage · Privacy Policy |

- **Protection Overview** — §3-0 (live verified status of Main Protection, App Blocker, Focus Profiles, Reels & Shorts, Protection Health; warning + inline Fix Now).
- **Protection Settings** — the adult-content response mode and scan frequency (§5), the redirect site (§6), the battery-optimisation exemption guide (§1).
- **Study Settings** — §9 (Pomodoro, the daily goal, Allowed Apps, Reset).
- **Appearance** — Dark / Light / System Default, each with an icon (the Green theme is out of scope).
- **Language** — English / বাংলা / **System default**, its own screen like Appearance: three radio rows, each with an icon ("Aa", "অআ", the phone) and a one-line note; System follows the phone's language and the row says which one is on now (" · English now"). The Home header button shows the language in use ("EN" / "BN") and switches English ↔ বাংলা directly (an explicit choice — it leaves System).
- **Splash animation** — one switch, ON by default (§0a). OFF = the logo with the light sweep (≈ 1.3 s); the first boot always plays the scene.
- **Notification Settings** — §14.
- **Dashboard Customization** — §2g (the top card swap, the greeting, the Quick Access order).
- **Customize Focus Hub** — §3-2 (the same screen as the Hub's sliders icon).
- **Permissions** — a dedicated screen listing **exactly the eight permissions of `04_TRD.md` §4a** (Accessibility, Display Over Other Apps, Usage Access, Notification Access, Device Admin, POST_NOTIFICATIONS, Ignore Battery Optimizations, Background Running), each with its current status (Granted / Not Granted) and a one-line "why we need this", plus a direct link into the OS settings screen. Nothing beyond those eight.
- **Commitment & Security** — Uninstall Protection toggle (Phase 4), Device Admin setup (Phase 4), Commitment Mode toggle (Phase 4), and **Self-Lock PIN** management (set / verify-then-change PIN, **Biometric unlock** switch, **First unlock method**, and **Forgot PIN?**). **No separate Parent / Guardian PIN** — the Self-Lock PIN is the only PIN mechanism; do not build a guardian-PIN flow.
- **The PIN is 5 digits, mandatory. Biometric unlock and First unlock method are optional preferences** — the local switch is labelled "Biometric unlock" and is ON by default; Android's native BiometricPrompt is an alternative to typing the PIN and may use any enrolled system modality, including face (Focus Harbor never handles raw biometric data and builds no face recognition or authentication; the existing `fingerprintUnlockEnabled` storage column name is retained for compatibility). Under **First unlock method** (`pinUnlockFirstMethod`, default `"pin"` for both new and migrated installs), the user chooses between **PIN first** (shows the PIN keypad immediately while keeping the optional biometric button available) and **System biometric prompt first** (auto-launches Android's generic `BiometricPrompt` once when biometric unlock is on, hardware biometric is usable, and the PIN is not locked out, falling back cleanly to the PIN keypad on cancel, failure, or unavailability without counting retries or overwriting the setting). No Google Sign-In or Verification.
- **Data & Storage** — §16d. **Privacy Policy** — §16e.
- *(There are no Settings rows for App Blocker, Focus Profiles, Focus or Ambient Sound — those are reached from Home / Focus Hub / Wave.)*

### 16a. Self-Lock PIN Lockout Policy

> *Android note:* the restart reset is implemented with RECEIVE_BOOT_COMPLETED (LOCKED_BOOT_COMPLETED is also received so the reset happens before the first unlock); the app needs no additional user grant for it. Booting the app alone never resets the counter (§0a).

| Wrong attempts | Behaviour |
|---|---|
| First 2 | "Incorrect PIN" only — **no lockout** |
| Next 6 (3rd–8th) | Each wrong attempt triggers its own **15-second** lockout |
| 1 further (9th) | The **Recovery** option is shown |

**Retry-counter rules:** resets on a correct PIN or a successful Android system biometric authentication. Does **not** reset on app close / reopen or force-stop (the counter and any remaining lockout persist). A **full phone restart zeroes the counter and clears any remaining delay**. The Recovery option being *shown* never resets the counter; a cancelled or failed Recovery attempt does not either — only a successfully saved new PIN (§16c) zeroes it and ends the prior lockout.

**During lockout:** PIN entry is disabled; **system biometric authentication is disabled too** (and biometric-first auto-launch never fires while locked out); the remaining countdown is shown and persists across app close / reopen; the Recovery option is visible but disabled until the lockout ends. Once the lockout ends, authentication re-enables per the user's system biometric preference and whatever modalities Android supports.

**PIN unlock modal & full-screen overlays (D-127):** `PinModal` (`03_UI_Spec.md` §7.13) applies the **First unlock method** preference (`pin` default vs `biometric` auto-launch with clean fallback to the keypad — never in Set New PIN or Recovery). When Set New PIN (§16c, Step 1 and Step 2) or Recovery (§16b) opens from any entry point (Home Protection Card or Settings → Commitment & Security), the app bottom navigation bar hides while Android system status, navigation, and gesture bars stay visible, and restores cleanly on Cancel or Save.

**Biometric lockout stays distinct:** during Recovery, Android's own BiometricPrompt lockout policy governs biometric attempts — Focus Harbor layers no separate biometric threshold on top, and a biometric failure during Recovery never resets the PIN counter (independent counters).

### 16b. Self-Lock PIN Recovery Flow
Triggered when the user has forgotten the PIN, or reaches the 9th-attempt state. The identity check is always the device's own — never a second person / Guardian PIN, never Focus Harbor's own PIN.
- **Primary method:** Android's own **System Authentication Prompt** — when a device lock screen credential (`KeyguardManager.isDeviceSecure`) is set, invoke `BiometricPrompt` with `DEVICE_CREDENTIAL | BIOMETRIC_STRONG` (no negative button); when no device lock screen credential exists (`!isDeviceSecure`) but Android supports enrolled system biometrics (`BIOMETRIC_STRONG | BIOMETRIC_WEAK == BIOMETRIC_SUCCESS`), invoke `BiometricPrompt` with `BIOMETRIC_STRONG | BIOMETRIC_WEAK` and an explicit Cancel negative button. Android decides the modality (including face or fingerprint). **Focus Harbor builds no method-selection screen** — it invokes Android's prompt and lets the OS decide.
- **Fallback, only if neither a usable device credential nor any supported system biometric exists on the device:** the user types the exact uppercase word **`RECOVERY`** as a confirmation of intent — **not an identity check**, a last resort; it must never be offered when real device authentication or system biometric is available.
- **Android prompt cancelled** → return to the previous Recovery screen; the counter and security state stay unchanged; the user can try again.
- **Biometric failure** → Android's own lockout policy (§16a); never resets the PIN counter.
- **Device authentication failure** → an error message for exactly 2 seconds, then back to the previous Recovery screen; counter and state unchanged; Recovery is not cancelled; a **Try Again** button starts the prompt again — never auto-relaunched.
- **Success** (or `RECOVERY` typed in the fallback case) → straight to **Set New PIN** (no intermediate "Recovery Success" screen); setting a new 5-digit PIN is mandatory.
- **Navigation during Recovery:** Back is disabled throughout; app bottom navigation stays hidden while system bars stay visible. Minimizing / switching apps does not cancel an in-progress Recovery while the process lives; the process being terminated cancels an incomplete Recovery.

### 16c. Set New PIN Screen — two steps, one box at a time
- **Step 1** shows only the **New PIN** box with the hint "Choose a 5-digit PIN. Nothing is saved yet." and a **Next** button (enabled only with exactly 5 digits; a 6th digit is ignored; nothing jumps ahead on its own). **Step 2** shows only the **Confirm PIN** box with the hint "Now enter the same 5 digits again." and a **Save** button (enabled only with 5 digits). Both steps hide the app bottom navigation bar (keeping system bars visible) and restore it on Cancel or Save. The New PIN is never visible on step 2 and the Confirm PIN never on step 1.
- Numeric keyboard; digits hidden by default with an eye toggle to show / hide. Backspace deletes the last digit; **Clear** empties the field. Backspace on an *empty* Confirm box goes back to step 1 **with the chosen PIN kept**. **Copy / paste is disabled** on these fields.
- **No automatic submit** — the user taps Next / Save.
- **Mismatch:** "The two PINs don't match — start again with a new PIN" — clear both boxes and return to step 1.
- **No inactivity timeout.**
- **Screenshots and screen recording are explicitly allowed here — `FLAG_SECURE` is deliberately not applied to this screen** (the approved decision; do not "correct" it).
- **Save:** a loading indicator and the button disables until the operation finishes (prevents duplicate saves). On failure: an error, the old PIN stays active, the user can retry.
- **Atomic save, hard requirement:** the old PIN stays authoritative until the new PIN's save fully succeeds; a partial save never activates a new PIN; a crash mid-save leaves the old PIN active and discards the incomplete data; a crash *after* a successful save keeps the new PIN. The system biometric preference is preserved and saved consistently with the new PIN.
- **On success:** the new PIN is authoritative; the Retry Counter resets to zero and any prior lockout ends; the system biometric preference carries over; a success message shows for exactly 2 seconds and the app returns to the screen the user was on before Recovery started.

### 16d. Data & Storage
Settings → **Data & Storage** — one screen:
- A card **Storage used by Focus Harbor** with the total on the right and a 10 px two-segment bar — app data (forest) and cache (sage); under it: "Settings, profiles, study log and mixes stay on this phone only — nothing is uploaded."
- Three rows (D-114): **App data** (settings · profiles · study log · mixes · pause history — the Room / DataStore data, with its size), **Quran audio** (downloaded surahs · N files, with their total size or "None"; empty until the user downloads a surah, §10j) and **Cache** (thumbnails · audio buffers · temporary files, with its size or "Cleared"). The storage bar has one segment per row (app data forest · Quran audio the Wave accent · cache sage).
- **Clear cache** (secondary, full width): a confirm box ("Clear cache? — temporary files are removed; settings, profiles, study log, mixes and pause history stay") → only the cache is deleted; toast "Cache cleared"; the row reads "Cleared"; the button is disabled until the cache fills again. **Clear cache never touches the downloaded Quran audio.**
- **Clear Quran audio** (D-114) — a second, separate secondary button **beside** Clear cache (the two never do each other's work): disabled while no surah is downloaded; confirm box (**"Clear Quran audio?"** — "All downloaded surahs ({size}) are removed. Settings, profiles, study log, mixes and pause history stay.") → cancels any running download, deletes every downloaded file and its `QuranOfflineAudio` row, leaves Room / DataStore / cache untouched; toast **"Quran audio cleared"**; the row reads "None"; the Offline list (§10j) shows its empty state. **Hard rule: neither button ever touches Room / DataStore / the PIN hash / the Keystore entry; there is no "clear data" button** — uninstall is the only full wipe.

### 16e. Privacy Policy
Settings → **Privacy Policy** — a readable page inside the app, English and Bengali (the text of `09_PrivacyPolicy.md`). Sections: **The short version** · **What Focus Harbor stores — on this phone only** · **Permissions and why** (Accessibility, Display over apps, Usage access, Notification access, Device admin, Battery optimisation / background running, user-picked audio files; never camera, microphone, location, contacts, calls or messages) · **What leaves the phone** (nothing of the user's — only the Private DNS lookups to AdGuard Family DNS that adult-content protection needs, and the Quran audio stream the user presses play on in Wave) · **Deleting your data** (Data & Storage clears the cache; uninstall removes everything) · **Changes to this policy** (any future off-device data flow is announced here first and needs explicit human approval — `04_TRD.md` §5 item 8). **Rule: the page stays in sync with `04_TRD.md` §4 / §4a / §5 — a change there is a policy change.** The page carries the date **6 December 2026** and both languages at once.

---

## 17. Universal Feature Status System
One consistent status vocabulary across every applicable feature: **Active / Inactive / Scheduled / Paused / Permission Required / Error**. Rules:
- Each feature shows only the statuses relevant to it.
- Status always reflects **real, verified system state**, never just a toggle's position — the same principle as the Protection Overview (§3-0), generalised app-wide.
- Main Protection being off does not blanket-override individual blockers' own real status — each is shown independently.
- This system and the Protection Health Overview (§15a) serve different jobs and are never merged.

Apply it everywhere a toggleable feature's state could be ambiguous: the Protection Card, Focus Profiles, App Blocker (per app), Reels & Shorts, adult-content detection, Mindful Scroll, Notification Control, every Focus Hub card (`03_UI_Spec.md` §8a).

## 18. Global Feature Search
The Focus Hub's search entry searches the **entire app**; Wave's own search pill filters the sound grid in place (§10d).

- **Coverage:** Focus Hub (Main Protection, App Blocker, Focus Profiles, Reels & Shorts, Calm Space, Clock, Protection Health, Strict Focus, Keep Me Out, Safety Mode, Lock My Phone, Honesty Reminder, Mindful Scroll) · Study (Subjects, Goals, Timer, Study Tools, Insights, Manual Log) · Wave (the 60 sounds, the 13 presets, audio controls, My Mixes) · Settings (the settings entries) · Help (the Tutorial & Guide, Troubleshooting → the `tutorial` route).
- **Behaviour:** works in both Bengali and English; searches features, settings and help content together; tapping a result **navigates** — search never changes a setting on the user's behalf. **Ranking:** exact match → name match → keyword match → description match. **Category filters:** All / Features / Settings / Study / Wave / Help.
- **Search history:** local-only, **max 10 recent queries**, oldest evicted, tappable to re-run, with a Clear History option. No cloud sync, no account-based history.

## 19. Accessibility & Small-Screen Support
- Follows the Android system font-size setting: card / container heights grow, text wraps, nothing is clipped, layouts never break.
- Required: Bengali + English text-overflow handling, adequately sized touch targets, TalkBack support, sufficient contrast in both themes, correct portrait and landscape layouts, no icon / text clipping in grid cards, support across small and large screens.
- **Designated layout-test device:** Honor 400 Lite (`06_Plan.md`) — the small-screen accessibility test target as well as the OEM / NSFW benchmarking device.

## 20. Global Error / Empty-State Conventions
- Any screen dependent on a revoked permission shows an inline blocking banner linking back to the relevant setup step — never a silent failure.
- Destructive or tamper-relevant actions (disabling protection, deleting a profile, clearing pause history) require explicit confirmation; PIN-gated where specified.
- Empty states always include a clear next action, never a bare blank screen.
- Any feature area explicitly marked "pending" or "HOLD" in `01_PRD.md` or this document renders a minimal, honest placeholder rather than a guessed full implementation.

---
