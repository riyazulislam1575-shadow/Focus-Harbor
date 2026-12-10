# 03_UI_Spec.md — Design System (Android) — FINAL STATE

> **How to read this document.** It is the consolidated design specification of Focus Harbor as the human approved it in the working prototype (`prototype/index.html`, the reference build). Every "was / before / amended" history is gone — what is written here is the current rule. Pixel values are the prototype's CSS pixels on a 390 px-wide phone frame; treat them as **dp** (1 px ≈ 1 dp at the prototype's scale). Class names in backticks (`.lk-slide`, `.hub`) are the prototype's CSS/JS hooks — use them to find the exact rule in `prototype/parts/app.css` or the exact markup in `prototype/parts/views*.js` when a detail here is not enough. Where this document and the prototype disagree, the prototype wins (it is what the human saw and approved); tell the human rather than guessing.

## 1. Brand Direction
**Natural & Organic.** Warm cream / beige backgrounds with sage / forest green as the accent — not a green-dominant UI. iOS-inspired glass effect applied broadly (frosted / translucent cards, subtle blur, soft edge) but restrained: no excessive blur, no neon glow. A decorative rolling-hills / tree-silhouette illustration **is allowed** on Home as a background or footer element (muted sage / forest tones, low visual weight, never competing with foreground text or cards for contrast).

### 1a. App logo, launcher icon and boot splash
![Focus Harbor logo](./icon-128.png)

- **The mark** (`assets/logo/in-use/icon-128.png`, 128 × 128 px PNG, RGBA with transparent corners): a rounded-square tile in deep forest green (a soft `#08140F` → `#133023` gradient) carrying a mint "harbor arc" mark (`#55DA99` arc, `#96F6CA` dot) on two small feet. It is a bitmap, not a recolourable glyph: never re-draw it from an icon set, tint it, or mask it into another shape.
- **One logo everywhere** (decided by the human): boot splash, launcher icon and Play Store icon are the same picture.
  - Boot splash: the 128 px PNG at its native size (≈ 128 dp), centred, on the dark background token `#1B2B21`.
  - Launcher / store icon: the **vector recreation** `assets/logo/exports/focus-harbor-app-icon.svg` (same tile, arc, feet and dot; geometry and colours measured from the PNG — tile `rx` 25 %, arc centre (63.5, 64), outer r 36.5 / inner r 23 cut radially 52° below the horizontal, two-tone arc `#55D99E` left / `#2C966E` right split at the top centre, feet and dot `#96F6CA`, tile gradient `#1D4A37` top-right → `#050C09` bottom-left) with PNG exports 192 / 512 / 1024 px.
  - **Adaptive icon layers** (in `assets/logo/exports/`): `focus-harbor-adaptive-bg.svg` (full-bleed 108 dp background, the same gradient mapped to the central 72 dp visible area), `focus-harbor-adaptive-fg.svg` (the mark on a transparent canvas, centred in the 66 dp safe zone — the artwork scaled 72/128), `focus-harbor-adaptive-mono.svg` (one flat colour, no shadow — Android 13 themed icons); PNG exports at 324 px (xxhdpi) and 432 px (xxxhdpi) beside each; `adaptive-preview.png` shows the layers under circle, squircle and rounded-square masks.
- **Boot-splash behaviour** (two modes, a setting "Splash animation"):
  - **ON** (default): the "storm → shelter" scene **alone** — a dark sky (`#070D0A` → `#122019`), rain (`#D6E8DE`), a house (`#2E4A3A` / `#3C5E49`) with a clay door (`#B58B70`) and a lit window (the logo's dot colour `#96F6CA`), and a drifting orb in the same mint; the logo is **not** shown. These scene colours are one-off, not tokens.
  - **OFF**: the logo with a fade-in (opacity 0 → 1, scale .96 → 1, 400 ms) then one light sweep clipped to the logo's shape (0.7 s sweep starting at 0.3 s; the splash holds until ≈ 1.3 s).
  - Reduce-motion: nothing animates — the plain logo.

### 1b. No visible scrollbars
Every scroll area in the phone — screens, sheets, inner lists (surah list, chips) — scrolls normally but **never shows a scrollbar**. Scrolling is by touch / wheel / trackpad only; nothing else about the scroll behaviour changes.

### 1c. System font scale
When the device's system font size increases, card / container heights grow to fit: text wraps rather than clipping and no layout breaks. Verify at larger font-scale settings on the test device before calling a screen done.

## 2. Colour Tokens

### Light Theme
| Token | Hex | Usage |
|---|---|---|
| Primary Sage Green | `#78947B` | Primary accent |
| Primary Forest Green | `#405D46` | Primary container / emphasis |
| Secondary Olive Green | `#87936A` | Secondary accent (also the Nature tile accent) |
| Tertiary Moss Green | `#A3AD88` | Tertiary accent |
| Background | `#F5F3E9` | App background (warm cream) |
| Surface | `#E8E2D3` | Cards, sheets |
| Surface Variant | `#E8EDE2` | Alternate surface |
| Primary Text | `#344139` | Headlines, body |
| Secondary Text | `#718171` | Captions, helper text |
| Disabled | `#A5AAA2` | Disabled states; also the Protection-OFF shield grey |
| Outline | `#D5DCCF` | Borders, dividers |
| Clay | `#B58B70` | Supplementary accent |
| Soft Sky | `#A8C3C0` | Supplementary accent |
| Sand | `#D7C7A7` | Supplementary accent |

### Dark Theme
| Token | Hex | Usage |
|---|---|---|
| Primary Sage | `#A6B99D` | Primary accent |
| Primary Container | `#405D46` | Primary container |
| Secondary Olive | `#B5BE91` | Secondary accent |
| Background | `#1B2B21` | App background |
| Surface | `#26392C` | Cards, sheets |
| Elevated Surface | `#304535` | Raised cards / modals |
| Surface Variant | `#35483A` | Alternate surface |
| Primary Text | `#F1F0E6` | Headlines, body |
| Secondary Text | `#B8C2B3` | Captions, helper text |
| Outline | `#526352` | Borders, dividers |
| Clay | `#D0A58A` | Supplementary accent |
| Soft Sky | `#9CBAB7` | Supplementary accent |

### Semantic Colours
| Token | Light | Dark |
|---|---|---|
| Success | `#347A50` | `#8BC99A` |
| Warning | `#94621F` | `#E5B96D` |
| Error | `#B54743` | `#F08A83` |
| Info | `#426F8A` | `#8DB9D2` |
| Disabled | `#A5AAA2` | `#657268` |

### Two special-case colours
- **Wave player accent green** `#0F9459` (both themes; the play button's gradient stops `#22A86A → #0A7F4F → #075234`). Used **only** by the Wave island player (play button, EQ bars) and the floating mixer's fill. Everything else stays on the tokens above.
- **Protection status indicator** — ON: `shield-check` in Primary Sage / Forest Green. OFF: `shield-exclamation-point` rendered **grey** (`#A5AAA2`) on a **red circular background** (`#B54743`). This grey-on-red composition is locked — never a plain red icon.

## 3. Typography and Icon Library
| Use | Font |
|---|---|
| English UI text | Inter |
| Bengali UI text | Noto Sans Bengali (the prototype also lists Hind Siliguri as a fallback) |
| Monospace (codes, PIN-like readouts) | system monospace |

- **Type scale:** the prototype's CSS is the de-facto final scale (its `.h2`, `.h3`, body, `.xs`, `.sm` classes — e.g. card titles 13–15.5 px, descriptions 11 px, captions 10.5–12 px, large figures 34–70 px, all named in §7 per screen). The nominal Material 3 tiers used while the spec was written are display 48 / h1 32 / h2 24 / h3 18 / body 16 / body-sm 14 / caption 12 (sp), with the mobile scale-down display → 36 sp and h1 → 26 sp under ~480 dp width (`07_BugFixes.md` §3). Where a screen in §7 names a size, that size wins.
- **Icons — the library rule and its exceptions:** the base set is **Lucide, outline style only, one consistent stroke weight** (the prototype draws them at a 1.9 px stroke). Never mix icon packs or emoji into functional iconography, **except** for the human-chosen exceptions below, which are final:
  - **Tabler Icons (outline)** for every Wave sound tile, mixer row and Search row (§5.4) — keys `tb-*`.
  - **`apps-off` (Tabler outline)** = App Blocker everywhere (one glyph for one feature).
  - **`mdi-cellphone-lock` (Material Design Icons, filled)** = Lock My Phone — the one filled feature glyph.
  - **`mdi-sprout` (Material Design Icons, filled)** = Calm Space — the second filled glyph.
  - **`vertical-video` (a new glyph drawn in the Lucide style — 24 grid, outline, 1.9 stroke, round caps and joins) = Reels & Shorts everywhere** (D-115, human-chosen from the two option sheets in `reference/icon-options/`). It replaces the prototype's `tv-minimal-play`. Path: `<rect x="6" y="2" width="12" height="20" rx="3"/><path d="m10 9 5 3-5 3z"/>`. It is the third approved exception — a custom glyph, not a library one.
  Both MDI glyphs are drawn with `fill = currentColor, stroke = none` so they inherit the colour of every other icon. Bundle every glyph as a local vector asset (`prototype/parts/icons.js` holds all 172 glyphs of the prototype — 174 key declarations of which `users` and `camera` appear twice (JavaScript keeps the LAST declaration; port the last one), 367 `<path>` elements in total, several glyphs having more than one path — copy them verbatim); no runtime-fetched icon font. Centralise icon references in one map (the prototype's `ICONS` object) so a glyph can be swapped in one place.

## 4. Bottom Navigation
- Shape: a soft rounded rectangle ("soft boxy") — not a pill, not a circle. Corner radius 18 dp.
- Frosted glass effect (§6), subtle border, soft shadow. **No vertical dividers** between the items.
- Exactly **5** items, fixed order: **Home · Focus · Study · Wave · Settings** (`02_AppFlow.md` §0). The bar hides on immersive Clock / Timer / Stopwatch screens (§8b), under full-screen block overlays, and across **Set New PIN** (Steps 1 and 2) and **PIN Recovery** flows from any entry point (restoring cleanly on Cancel or Save while keeping system status and navigation bars visible).
- The Wave mini-player (§8c) sits just above the bar; it never pushes the bar off-screen.

## 5. Icon Map (final)

### 5.1 Navigation, features and shared glyphs
| Element | Icon | Notes |
|---|---|---|
| Home (nav) | `house` | |
| Focus (nav) | `target` | |
| Study (nav) | `book-open` | |
| Wave (nav) | `audio-lines` | The Wave identity icon (nav tab, mini-player, Settings row, Tutorial topic, the session screen's calm-sound button) is always `audio-lines` |
| Settings (nav) | `settings` | |
| Focus Profile | `layers` | everywhere the feature is referenced: Home Quick Access, Settings row, Protection Overview, Insights source icons, block screen, "Create a profile", the profile form's name field. The profile cards themselves carry a round **clock** glyph (`02_AppFlow.md` §8e) |
| Reels & Shorts | `vertical-video` — a tall 9:16 rounded frame with a play triangle (new glyph, Lucide style; D-115) | Replaces the prototype's `tv-minimal-play`. One glyph everywhere: Home Quick Access, Settings row, Protection Overview, Tutorial topic, Reports source icons, the Reels block screen. Path: `<rect x="6" y="2" width="12" height="20" rx="3"/><path d="m10 9 5 3-5 3z"/>` |
| App Blocker | `apps-off` (Tabler outline) | ONE glyph everywhere: Home Quick Access, Focus Hub card, Settings row, Protection Overview, Tutorial, Reports source icons, the health "Choose apps to block" button, the Focus Profile sheet's App Block rule row, the "Blocked by App Blocker" block screen |
| Calm Space | `mdi-sprout` (MDI, filled) | Focus Hub card, Customize Focus Hub row, Home Quick Access, Tutorial topic, the Calm Space page header. The Breathing Exercise row *inside* Calm Space keeps `wind` (it is the activity's own glyph) |
| Keep Me Out | `door-closed` | Focus Hub card, Customize row, the page's "Lock me out" button and Active rows, the Keep Me Out block screen |
| Lock My Phone | `mdi-cellphone-lock` (MDI, filled) | Focus Hub card, Customize row, the Lock My Phone page's status card. The lock screen itself uses the plain `lock` glyph |
| Strict Focus | `crosshair` | Focus Hub card, the Strict Focus page hero, the session badge |
| Honesty Reminder | `heart-handshake` | Focus Hub card, the Focus Profile RULES row |
| Safety Mode | `eye-off` | Focus Hub card |
| Mindful Scroll | `mouse` | Focus Hub card |
| Study Mode | `book-open` | Focus Hub card |
| Clock | `clock` | Focus Hub card, the Clock feature |
| Quick Fix | `wrench` | Focus Hub card |
| Tutorial | `circle-question-mark` | |
| Pomodoro | `timer` | **Proposed** — use it, keep it swappable (see the rule under the table) |
| Reports (the Productivity Overview screen) | `chart` (the spec's original name for it: Lucide `chart-no-axes-combined`) | **Proposed** — use it, keep it swappable |
| Protection ON / OFF | `shield-check` / a broken-shield glyph **grey** on a **red** circle (§2) | The grey-on-red **composition is locked**; the OFF **glyph** is *proposed* — the prototype draws `shield-alert` (Lucide's `shield-exclamation-point` / `shield-off` are not in its bundle). Use `shield-alert`, keep it swappable |
| Settings rows | Protection Overview `shield-check` · Pause `shield-check` · Adult Content `eye-off` · Study settings `book-open` · Appearance `sun` · Language `languages` · Notifications `bell` · Dashboard `grid` · Customize Focus Hub `sliders` · Permissions `accessibility` · Commitment & Security `shield-check` · Data & Storage `device-floppy` · Privacy Policy `shield-check` | |
| Quran audio — download (the Live-stream surah rows) | `arrow-down-to-line` (Lucide outline) | **Added after the prototype** (D-113): not in the 172-glyph bundle — add it as the 174th glyph, same style / 1.9 stroke (the 173rd is `vertical-video`); the downloading state is a drawn progress ring, the downloaded state the existing `check`, remove in the Offline list the existing `trash` |
| Generic glyphs (mean what they are, not a feature) | `lock` (temporary-unlock and local-only badges, "Block entirely", the Self-Lock PIN button, Home's DNS row, the lock screen) · `hand` (Grounding) · `book` (Quran audio badge) · `music` (My Audio badge) · `message` (YouTube Comments-off card) · `parachute` (the Lock My Phone "key") · `volume` (sound playing) · `play` / `pause` / `stop` / `skip-back` / `skip-forward` · `chevron-right` / `chevron-down` / `chevron-up` / `arrow-left` · `search` · `check` · `x` · `plus` / `minus` · `eye` / `eye-off` · `trash` · `pencil` · `fingerprint` (prototype simulation only; not the Android biometric affordance) · `flame` · `hourglass` · `sun` / `moon` · `globe` · `wifi` / `signal` / `battery-charging` · `grip-vertical` (the reorder handle) · `rotate-ccw` / `device-rotate` · `refresh-cw` · `zap` · `alert-triangle` · `info` / `info-circle` · `trending-up` / `trending-down` · `heart-pulse` · `brain` · `notebook-pen` · `alarm-clock` · `tag` · `flag` · `youtube` · `external-link` · `smartphone` · `key-round` | |

**"Proposed" icons** may be used in implementation but must be easy to swap: centralise every icon reference in a single `Icons.kt` mapping object (one place per feature), so a later human decision changes one line. The 18 dp bottom-nav radius (§4) is in the same state — the approved prototype draws 18 px; use 18 dp, confirm before pixel-locking in final QA.

### 5.2 Simulated system apps (the prototype's fake phone — not built; the Lock My Phone screen lists the four as always-open)
Phone `#2F7A5A` (`phone`), Contacts `#3B6EA5` (`users`), Messages `#4C8DD1` (`message`), Camera `#555E6B` (`camera`) — their own glyphs, 26 px in the launcher tile; Focus Harbor itself `#2E4A3A`.

### 5.3 Wave category chips
| Category | Chip glyph | Accent |
|---|---|---|
| Rain (8) | `cloud-rain` | category tint |
| Nature (10) | `trees` | **Secondary Olive** (`#87936A` light / `#B5BE91` dark) — the same family as the other categories' accents; never the dark hero forest `#405D46` |
| Animals (9) | `bird` | category tint |
| Places (9) | `library` | category tint |
| Transport (6) | `tb-train` | category tint |
| Things (7) | `clock` | category tint |
| City (5) | `house` | category tint |
| Noise (6) | `audio-lines` | category tint |
| Loved | `heart` | |

### 5.4 Wave sound tiles — every sound's Tabler outline glyph (also used in the floating mixer and the Wave Search rows)
| Sound | Glyph | Sound | Glyph | Sound | Glyph |
|---|---|---|---|---|---|
| Light Rain | `tb-cloud-rain` | River | `tb-ripple` | Birds | `tb-feather` |
| Heavy Rain | `tb-droplets` | Waves | `tb-beach` | Crickets | `tb-moon-stars` |
| Thunder | `tb-cloud-storm` | Waterfall | `tb-mountain` | Owl | `tb-moon` |
| Rain on Car Roof | `tb-car` | Droplets | `tb-droplet` | Seagulls | `tb-anchor` |
| Rain on Umbrella | `tb-umbrella` | Campfire | `tb-campfire` | Whale | `tb-fish` |
| Rain on Tent | `tb-tent` | Wind | `tb-wind` | Cat Purring | `tb-cat` |
| Rain on Leaves | `tb-leaf` | Howling Wind | `tb-tornado` | Beehive | `tb-flower` |
| Rain on Window | `tb-window` | Wind in Trees | `tb-tree` | Frog | `tb-leaf-2` |
| Train | `tb-train` | Jungle | `tb-plant-2` | Horse Gallop | `tb-horse-toy` |
| Inside a Train | `tb-armchair` | Walk on Leaves | `tb-leaf-2` | Airport | `tb-building-airport` |
| Airplane | `tb-plane-inflight` | Keyboard | `tb-keyboard` | Underwater | `tb-scuba-mask` |
| Sailboat | `tb-sailboat` | Typewriter | `tb-file-text` | Laboratory | `tb-flask` |
| Rowing Boat | `tb-sailboat-2` | Paper | `tb-notes` | Office | `tb-briefcase` |
| Submarine | `tb-submarine` | Clock | `tb-clock` | Restaurant | `tb-tools-kitchen-2` |
| Brown Noise | `tb-wave-saw-tool` | Ceiling Fan | `tb-propeller` | Library | `tb-books` |
| Pink Noise | `tb-wave-sine` | Boiling Water | `tb-teapot` | Subway Station | `tb-building-tunnel` |
| White Noise | `tb-grain` | Vinyl Effect | `tb-vinyl` | Café | `tb-coffee` |
| Binaural Alpha / Beta / Gamma | `tb-headphones` (all three) | Busy Street | `tb-building-community` | Night Village | `tb-home-2` |
| — | — | Traffic | `tb-traffic-lights` | — | — |
| — | — | Highway | `tb-road` | — | — |
| — | — | Road | `tb-car-suv` | — | — |
| — | — | Crowd | `tb-users-group` | — | — |

Other Wave glyphs: Shuffle `tb-arrows-shuffle`, the two player buttons `tb-player-play-filled` / `tb-player-pause-filled`.

## 6. Glass Effect Rules
- Frosted glass / translucent cream surface, a subtle white edge, a soft shadow, gentle blur.
- **Explicitly rejected:** excessive blur, neon glow.
- Applies primarily to the bottom navigation and elevated cards / sheets on Home.

### 6a. Home Protection Card
A horizontal glass card (not a ring composition). Behaviour in `02_AppFlow.md` §2c.

| Element | ON state | OFF state |
|---|---|---|
| Icon badge | rounded-square badge, Primary Forest / Sage fill, `shield-check` | rounded-square badge, grey (`#A5AAA2`) fill with the broken-shield glyph (`shield-off` / `shield-alert`) |
| Title / subtext | "Protection ON" (bold) + "Your focus space is protected." | "Protection OFF" + "Tap to start protecting your focus." |
| Control | toggle switch ON, Primary Forest / Sage track | toggle switch OFF, Outline / Disabled track |
| Status row (below a divider) | "Private DNS Active" (lock icon) + "Permissions Complete" (check icon), both in a positive tone | whichever item has a problem shows a Warning / Error tone instead, tappable to resolve |

The status row is held on **one line**: no wrapping, items `nowrap`, a 12 px gap, no separator; only if it still would not fit, its fonts shrink in 0.5 px steps (items down to 10.5 px, the subtitle down to 11.5 px) — measured 12 px (EN) / 12.5 px (BN). The card is 115 px (EN) / 116 px (BN). Home is never auto-zoomed.

This card plus the Study Goal Card (§6a-i) directly beneath it form the most prominent stack on Home — above Quick Access, below the Hero Stat Row.

### 6a-i. Study Goal Card
Glass card, same family as the Protection Card: `book-open` icon + "Study Goal" title + a trailing chevron (the whole card opens Study) · progress text "{completed} of {goal}" + a horizontal progress bar (filled part Primary Forest Green, track Outline, rounded ends) · a footer line with a small clock icon + "{remaining} minutes remaining • Tap to open Study" in Secondary Text colour and body-sm size.

## 7. Layout Rules, screen by screen

### 7.1 Home
- Header: the two-colour bold wordmark ("Focus" / "Harbor" in two accent tones). Greeting card: "Assalamu Alaikum {name}" — the name field's placeholder is "Guest" / "অতিথি" and the card reads "Assalamu Alaikum Guest" until a name is typed.
- Hero Stat Row, then the Protection Card (§6a), then **the lock banner** while Lock My Phone is active — an info banner under the protection card: lock glyph + "**Phone locked** until hh:mm · Lock screen ›" (opens the lock screen) — then the Study Goal Card (§6a-i), then **Quick Access**.
- **Quick Access grid:** 3 × 2, six cards — Focus Profile · Reels & Shorts · Clock · App Blocker · Calm Space · Tutorial (`QA_DEFAULT`) — all the same height in English and Bengali alike (101 px at the 378 px display; the rows stretch to the tallest card): a 32 px icon, a 12.5 px title (one or two lines, clamped at two), an 11 px description (two lines at most — **one** line on a card whose title takes two lines). No large empty space below the grid. No auto-zoom anywhere on Home.
- Quick Access is **reorder-only**: Settings → Customize Home lists the six cards with a 6-dot grip on the left, the icon tile and the title — no switch; a note under the list says all six cards always stay on Home; the dragged row shows as dragging. (Older "show / hide each dashboard card" behaviour is not part of the final design.)
- Setup & Permissions status lives compactly inside the Protection Card's status row.

### 7.2 Focus Hub
- Head: the `h2` "Focus Hub" alone (no eyebrow).
- Two groups of cards in a **two-column grid** (gap 8 px; group heading margin 14 / 2 / 8):
  - **Focus tools** (2 × 2): Focus Profile · Strict Focus · Calm Space · Lock My Phone.
  - **More focus tools**: Study Mode · Clock · Keep Me Out · Honesty Reminder · Safety Mode · Mindful Scroll · App Blocker · Quick Fix. The group heading's right slot holds the **Customize** button (`iconbtn sm`, `sliders` glyph, title / aria "Customize"); the Focus tools heading has no button.
- **Card** (`.screen.fhub .hub`): padding 10 px, gap 4 px, min-height 104 px; a 38 px icon box (radius 12, 20 px glyph); title 13 px bold; description 11 px / line-height 1.28. Every card reserves the same **two title lines and two description lines**, and the status badge (`.hbadge`) never wraps (ellipsis guard), so all 12 cards measure the same whatever their status: 169 × 114 px with a one-line description, 128 px with two. The Protection Overview's cards (§15a of `02_AppFlow.md`) keep the older, roomier metrics: padding 12, gap 6, min-height 122, a 44 px icon box.
- Each card: icon · English/BN name · one-line description · status badge (`02_AppFlow.md` §3 has the twelve badges). When the Accessibility permission is off, the App Blocker card's badge is the short **"Permission"** pill (BN "অনুমতি") — the full "Permission Required" stays on wider rows.
- **Customize Focus Hub:** a sub-header "Customize Focus Hub" with a **Reset** link in the right slot; an intro line; a "CARD ORDER" tiny-label row with "n / 12" at its right; the twelve rows (grip · small icon box · bold 13 px name + the tiny muted group name "Focus tools" / "More focus tools" · a small secondary button "To Focus tools" / "To More focus tools"); a note under the list; the dragged row is highlighted while dragging.

### 7.3 Focus Profile screens (list, edit sheet, time and date pickers)
- **List:** inset with `WindowInsets.safeDrawing` so the header bar sits cleanly below the status bar and display cutout; a small-caps "Profiles" label with a bordered "+ Add" pill. Each card (18 px radius, padding 10 × 12 px, 94 px tall): a round clock glyph in a 34 px circle (8 % of the text colour), a bold 15.5 px name, one muted 13 px line "Sat–Wed • 9:00 PM - 11:00 PM", a 46 × 27 switch on the right (= `enabled`), and a chip row 24 px tall (6 px gap, 8 px top margin): a "Built-in" lock chip (built-ins only), "Block apps (N)", "Temporary" (temporary profiles), and the Now / next badge right-aligned. When a profile is active, Accessibility enforcement is operational, Main Protection is on and no Quick Pause is active, show a compact **Bypass with PIN** action beside its Now badge; while that profile's bypass is active it reads **Bypass active** and is disabled. A switched-off card is dimmed (opacity .7).
- **Edit sheet:** a `ModalBottomSheet` using `contentWindowInsets = { WindowInsets(0) }` with `WindowInsets.safeDrawing` applied on its inner container so the sticky header (back chevron · 18 px title · a green Success-tinted **Save** pill, 36 px) stays below status bars and display cutouts; small-caps section labels; **START / END cards** (16 px radius, 5 % tint, a 10.5 px label + a 20 px time + a clock icon bottom-right) with a 30 px round arrow between; **42 px day squares** (selected = forest tint 18 % + forest letter) in the order **Sat · Sun · Mon · Tue · Wed · Thu · Fri**, because the week runs Saturday to Friday (D-125); the compact line of the list card compacts day runs in the same order, so Fri-Sat is one run; a bordered "**N days selected**" pill ("**Every day**" when all seven are on); a **RULES card** (18 px radius) with four rows — Schedule type · App Block · Notification Block · Honesty Reminder — each a 34 px round icon tile (success tint) + title + subtitle + a 46 × 27 switch at the right (on = forest, off = muted); the App Block row's sub-row = 24 px app badges in the app's brand colour with the app abbreviation, "N Selected", a bordered **Edit** pill that unfolds the app chips, and a segmented **Regular / Temporary** control; the Notification Block row's subtitle is "Off — notifications arrive as usual" / "Notifications are muted while this profile runs"; the Honesty Reminder row uses `heart-handshake`. A **Temporary** profile gets a **DATE card** in the START / END style (label DATE, the formatted date, calendar icon) that opens the date picker; a past date is refused. A full-width red-outlined **Delete** button (48 px) for the user's own profiles. No closing banner or note.
- **Time picker:** a centred modal (28 px radius, max-width 340): a 21 px title; the big readout in a tinted box (34 px, weight 800); an **AM / PM** segment (62 % wide, the chosen half 14 % tint); **HOURS / MINUTES** columns 150 px tall with exactly three values visible (50 px rows, the centre 27 px bold in the text colour, neighbours 21 px dim, hard edges — no fade mask); text buttons **Cancel** (text colour) and **Done** (Success), both 15 px. The same picker (title "Worry Time") sets Calm Space's daily worry time.
- **Date picker:** the same centred wheel modal with DAY (1–31) / MONTH (short names) / YEAR columns (19 px rows, the chosen one 23 px bold, a 23 px label row above each column) and Cancel / Done; the YEAR column is this year − 5 … this year. Used by the Temporary profile's DATE card and by Manual Log's DATE card (label "Date" / "তারিখ", value in large figures, calendar icon).
- All of it uses only the Light / Dark tokens — no new colours.

### 7.4 Strict Focus page
- One dark **hero card**: radial gradient `120 % 90 % at 50 % 0 %` from `#1C3327` (0 %) to `#0E1A13` (70 %) to `#0A130E` (100 %), radius 22, padding 16, a 1 px `rgba(255,255,255,.06)` border. Top row = the icon box (`crosshair`) · a tiny label ("Timed · ends by itself" when off / "Strict Focus mode" when on) · the `h3` title ("Strict Focus mode" / "On · ends hh:mm") · the badge (Off: `rgba(255,255,255,.08)` on `#A9BDAC`; On: `rgba(159,211,174,.18)` on `#BFE3C6`).
  - **Off:** a sub line, a full-width **Turn on** button (`#9FD3AE` on `#0E1A13`), the caption "5 min … 4 h …".
  - **On:** the time left in 46 px / weight 800 / −1.5 px letter-spacing with an 11 px uppercase "left" under it; a sub line; a ghost **End once a day** button (transparent, `#F2B8B5` text, `rgba(255,255,255,.18)` border) — or the muted caption "Today's bypass is used …" when today's bypass is spent (also shown while nothing runs).
- Under the hero: a **2 × 2 grid** (8 px gap) of rule tiles (radius 16, padding 12, surface colour, a 20 px glyph, a 13.5 px bold label, an 11.5 px line): **No pause · No early stop · No other apps · One bypass a day**. Then the sessions-default card ("Default on / Off" for Study sessions), a *How it works* list (4 steps), **Open Study**, and the try-out button.

### 7.5 Keep Me Out · Safety Mode · Lock My Phone pages
- Keep Me Out / Safety Mode: a status card, one note line (where the duration chips used to be), the fixed system-app rows, the chips, two notes, a numbered list, the try-out button. Keep Me Out's "Lock me out" button and Active rows use `door-closed`.
- Lock My Phone: a status card (on: a row with a small **Lock screen** button (lock glyph, opens the lock screen) and a small danger **End early** button; off: **Turn on**), the four always-open system rows (Phone · Contacts · Messages · Camera, each with an "Always open" badge and no control), the app chips, two notes, a numbered list, the try-out.

### 7.6 Lock My Phone — the lock screen (full-screen overlay)
Background `#0B0F0C`, text `#E8EEE6`, padding 22 / 18, left-aligned; a full-height column:
1. **Brand row** 14 px / 800: the `shield-check` glyph in `#9FD3AE` + "Focus Harbor".
2. **Main block** (takes the slack, centres its content):
   - a closed line, 11.5 px `#8FA893`, 15 px min-height ("<App> is closed while the phone is locked"; blank when nothing is named);
   - the **clock card** — radius 28, `#161D18`, a `rgba(255,255,255,.07)` border, padding 28 / 16 / 20, centred: the time **70 px / 800 / −2.5 px** `#F4F8F2`; "UNLOCKS hh:mm" 11 px / 800 / .16 em uppercase `#8FA893` with the time 14 px `#DDE8DD`; a **3 px `#9FD3AE` progress line** along the bottom edge (the remaining time);
   - a **two-column row** (gap 10): the **key card** — the parachute glyph in a 44 px `rgba(255,255,255,.08)` circle, the key count 22 px / 800, a 10 px / .14 em uppercase label; when there is no key everything dims (circle `rgba(255,255,255,.04)`, `#5E6E62` / `#6E7A70`) — and the **Wave preset card** (a button, min-height 118, radius 24, padding 12 / 12 / 11, the preset's photo as `#161D18` cover background under a `rgba(0,0,0,.2) → rgba(0,0,0,.72)` gradient; opacity .55 → 1 when playing, .25 s): "WAVE PRESET" 9.5 px / 800 / .14 em `#C9D8CB`, the preset name 14.5 px / 800 `#F4F8F2` (one line, ellipsis), 13 dots 5 px (`rgba(255,255,255,.3)`, the current one `#9FD3AE`); **no button inside** — a horizontal pointer move of ≥ 36 px = next / previous preset, a tap anywhere = play / pause;
   - the **"End early · Self-Lock PIN"** pill 10 px under the key row — centred, 28 px high, padding 0 12, radius 14, `rgba(255,255,255,.06)` + a 1 px `rgba(255,255,255,.08)` border, `#B7C9BA` 10.5 px / 700, opacity .55 (1 while pressed), a 13 px lock glyph → the PIN pad;
   - **SLIDE TO EXIT** 10 px under it — a 58 px track, radius 24, `#161D18`, "SLIDE TO EXIT" 12 px / 800 / .18 em `#A9BDAC` centred, and a **46 × 46 knob** (radius 16, `#8A8F8A` on `#111`, a 22 px parachute) at the right edge (5 px inset); a drag moves it left (no transition while dragging, a .28 s return otherwise) and **≥ 85 % of the track exits**; with no key the knob is `#2A332C` / `#5E6E62` and the text `#5E6E62`;
3. **Open-while-locked apps** at the bottom — a centred flex-wrap grid (gap 8 / 6, max-width 340; 280 → four per row when there are more than five tiles, else five) of tiles 62 px wide (padding 6 / 2 / 5, radius 16, transparent, 10.5 px / 600): a 40 px rounded glyph tile (radius 12, the app's colour, a 20 px glyph) + the name under it (11.5 px line-height, min-height 23) — every tile 62 × 81 px. No label, no dialer dock, no extra rows.
- **Always-on display** after 10 s without a touch: the background fades to `#000` (.6 s), everything but the clock card disappears; the clock card sits 110 px from the top, 300 px wide, `#000` with a `#2A2F2A` border, the time 60 px `#6E746E`, the "unlocks" line `#4A504A` (the time `#6E746E`), no progress line. Any touch leaves the AOD state.
- **No notification** is shown while the phone is locked (the "Lock My Phone on / ended" messages are toasts); opening the lock screen clears any banner.

### 7.7 The timer sheet (Strict Focus mode · Keep Me Out · Safety Mode · Lock My Phone · strict Study session) and the bypass sheet
- One wide bottom sheet over its own scrim (above the Session Review when that is open). Top to bottom:
  1. the title — "Start Strict Focus?" / "Lock yourself out?" / "Turn on Safety Mode?" / "Start the strict session?";
  2. **for the four standalone tools:** the Study **minute ruler** (§7.8) under a large figure (34 px / 800) — every tick labelled 11.5 px, 46 px wide tick buttons, the centre needle, scroll-snap, a wheel step = one tick; Strict Focus's caption reads "5 min … 4 h", Lock My Phone's sheet has 11 ticks **5 m … 3 h**. **For the strict Study session:** no picker at all — the read-only figure ("25 min") with a note under it (a 13 px clock glyph + an 11.5 px / 600 line "The Study timer's length — set on the Study tab", centred, 8 px under the figure); the Session Review's button reads **Continue** when the Strict switch is on;
  3. a **range card**: "**03:14 PM → 03:59 PM**" (start → end with an arrow) and a sub line "30 min · only Focus Harbor is usable · no pause, no early end";
  4. an "**I understand**" checkbox row (a round box with a check once ticked);
  5. a "**SLIDE TO START**" pill with a dark square play knob (dimmed until the box is ticked; sliding too early shows a hint line);
  6. **Cancel**.
- **Bypass sheet** ("End Strict Focus?" / "End the strict session?"): a tiny "Once a day" label; "It would end by itself in hh:mm. After this, the next bypass is tomorrow."; a neutral **biometric verification** control labelled "Use biometric" that launches Android's native `BiometricPrompt` (any system-supported modality, including face); no custom sensor UI and no fingerprint-only assumption. A 1-second hold may gate opening the system prompt, but it is not biometric matching. A secondary **"Use the Self-Lock PIN instead"** opens the PIN pad above the sheet; Cancel. The Strict Focus bypass sheet and the Reels / App Blocker **Temporary Bypass** sheet (1 / 5 / 10 min · Custom…) are two different sheets — never render one for the other.

### 7.8 Study screen
- Head: `h2` "Study Mode" + the settings button (no eyebrow).
- **Hero:** compact "You studied …" with a small ring on the right — the ring is 72 px, 8 px thick, drawn as one arc per subject in the subject's colour, each sized by its share of today's minutes × the goal percent, the remainder in outline; the percent label stays in the centre.
- **Pomodoro card:** a 42 px time, the **minute ruler**, three duration chips, three rows (58 px each), a green **Start**.
- **The minute ruler** (shared by the Pomodoro card, the Daily Study Goal card and the timer sheet): a dense 64 px strip — a 1.5 px tick every minute (10 px tall, outline colour), a 2 px major tick every 5 (18 px, secondary text) with a 10.5 px bold label above it (5, 10 … 90), the chosen tick 2.5 × 22 px in the text colour with a soft halo, a 2 px centre needle in the forest colour (6 px from the top and bottom, 16 % halo), 30 px edge fade masks, no scrollbar. The Daily Study Goal card puts the label on the left, the value in 20 px forest figures on the right, and the same ruler under it (ticks every 15 min, hour labels 1h … 16h).
- **Subject row** opens a sheet titled "Subject": rows 58 px (a 24 px colour dot · the name 15 px · "50m today" 12 px muted · a check on the current one), then "No subject — Freeform session" with a neutral dot and a "+ Add subject" row with a plus tile. The Add / Edit sheets show 12 colour dots in one wrapping row (the chosen one ringed).
- Under the timer: **one** compact row — **Manual Log**.
- A **4-button segmented tab row — Insights · Goals · Subjects · To-Do** — with the tab's cards below:
  - **Insights:** a 3-option pill segment (Today / Last 7 days / Last 30 days) on the date row, two half-width stat cards, the donut card, the **Timeline** list (a today's manual row shows the edit / delete buttons in place of its badge).
  - **Goals:** the ring + a progress bar + a 7-circle "Days you hit your goal" row.
- **Manual Log:** the form's **DATE card** (START / END style, label "Date" / "তারিখ", large figures, calendar icon) opens the date picker; a second card "**Today's manual entries**" (a header row with the tiny label + count; one row per entry — a 10 px subject dot, the name 15 px bold over "time · minutes" 12 px muted, and two 30 × 30 px rounded-square buttons: a pencil on sage 18 %, an × on error 14 % in the error colour; the row being edited gets a sage 12 % background). Edit mode: the date row reads "Today", the info banner says the entry is being edited, the footer is "**Update entry**" (block) + "**Cancel**" (secondary).
- **Study settings** end with a **Reset** card (title + a two-line explanation + a danger-styled **Reset** button) → the standard confirm dialog (Cancel / Reset, red text).

### 7.9 Study session screen (full screen)
- Top-right group (10 px gap) with two 42 px round buttons: the **calm-sound** button (`audio-lines`, 18 px; lit = forest fill with the white `volume` glyph while a sound plays) and then **Pause / Resume**; the whole group fades with the other bars.
- **No mini-player** on this screen (the only screen without it).
- A **Strict Focus** session: the Pause button is still rendered but dimmed (opacity .5, not-allowed; title "Strict Focus · no pausing") and a tap only shows the toast "Strict Focus: no pausing — the session runs until the timer ends." No centre sub-line while standalone or strict; the standalone Strict Focus mode shows no title either — the top row is the "◎ Strict Focus" badge pill at the left + the two buttons at the right; a strict Study session keeps the badge + the subject title (26 px, may wrap). Break phases and non-strict sessions pause normally.

### 7.10 Wave
- **Heading band:** the page colour for the first 40 px, grading into 30 % of the hero photo's top tone by the band's last 12 px, then dissolving into the photo; heading and tiny label in the normal colours. Once the hero slides under the sticky header the tint is gone (opacity 0, .25 s) and it returns on scrolling up. On the photo itself only the bottom shade (the photo's dark tone 94 % → 60 % → 26 % → 8 % → transparent at 74 % of the height).
- **Now Playing hero:** the loaded preset's 640 px photo, "NOW PLAYING · {preset}" tiny label with an "● Idle" / "playing" pill, the big title ("Nothing playing" when idle) with the hint "pick a preset below or tap any sound", the line "Plays in the background · media notification controls", and a **Clear all** button when something plays.
- **Sound Presets:** a tiny-label row "Sound Presets · 13"; a horizontal row of **photo tiles** (the 320 px photo, the preset name on a dark gradient with a small icon, the active one ringed).
- **Quran Audio** and **My Audio** rows (list style): "Surah · reciter · live stream or demo" and "Your own files · MP3 / WAV / M4A / OGG".
- **Ambient Sound Library:** the heading row "Ambient Sound Library" + "60 · 8" (sounds · categories) at the right; the **search box** (38 px tall, full width); the **category chip row** — All · Rain 8 · Nature 10 · Animals 9 · Places 9 · **Transport 6** · Things 7 · City 5 · Noise 6 · Loved 0 — horizontally scrollable, the chip bar keeps its position across a re-render, the grid has a min-height so a short category does not pull the page up; the **two-column tile grid** (every card the same height; the name always one line with an ellipsis guard): a category-tinted icon chip, the name, a sub-line, a heart. The sub-line is the **brief** when the sound has one, else the category name; a sound that is in the current mix shows "**in mix · N %**" instead of either, and the tile is highlighted. Only the six Noise sounds carry a brief (§10d of `02_AppFlow.md`).
- **Floating mixer / island player** (`§8c`): title "preset · first sounds …", "N sounds", Play / Pause, the mixer toggle, Stop. The 32 px hero thumb carries exactly **one** 18 px round badge on its top-right corner (2 px surface ring; lit = forest fill, white glyph): the **book** while Quran audio leads, the **music** note only while My Audio leads — never both, never neither; the sub line is "My Audio" or "My Audio · <folder>".
- **My Audio sheet:** a chip row **File · Folder · Recent** (Recent = a clock glyph + the count; the active chip is forest-filled with white text); a loaded card line "Folder · <name> · N files" for a folder; the unfolded **RECENT** block — a label row (RECENT · a "Clear recent" link-button: 11 px caps label + 12 px bold link) and rows of 50 px min-height (10 × 12 padding, a round icon tile, the name bold + "Audio · time" / "N files · time" in the small muted line, a ▸ on the right; the loaded row tinted sage; a dead (moved) entry at 50 % opacity with "pick again"); folders first, then files; the empty text in the small muted style.
- **Credits:** a collapsed row (info icon, "Credits", a chevron) that unfolds a dashed card: "60 recordings come from Moodist, an open-source ambient sound app by remvze. Its sounds are under the Pixabay License or CC0."
- Colours: the Wave accent green (§2) only on the island player's play button / EQ bars and the mixer fill.

### 7.11 Calm Space
- Page header with the `mdi-sprout` glyph; the six activities as rows (Breathing Exercise keeps `wind`); **Panic Mode**.
- **Calm Space settings:** the daily worry time is a **TIME card** centred in its card at its own width (min-width 132 px), **no icon** — label "Time" / "সময়" + the value in large figures — opening the "Worry Time" time picker (§7.3).
- **Grounding (5-4-3-2-1):** the step screen has a five-dot progress row above two buttons side by side (8 px gap): "**Found one**" (secondary, left) and a ghost button whose label follows the state — "**Skip this step**" while fewer than n things of the step are found (the dots show how many), "**Next step**" once all n are found, "**Done**" on the last step; same style in all three states; "Found one" stops counting at n. The footer reads "1 / 5 · …" in the small muted style. The **completion screen**: an 84 px sage ring (sage 22 % fill, a 1.5 px sage 50 % border, a one-time 0.7 s pop) with a 36 px forest `hand` glyph, the `h2` title, the small muted sub line, five 9 px forest dots and a secondary "**Back to Calm Space**" button — no bright colours, no confetti.

### 7.12 Reels & Shorts screen
- **Group avatars show the real installed app's launcher icon (D-124, 8 Dec 2026):** read it with `PackageManager.getApplicationIcon(packageName)` for the group's installed package and draw it as a rounded square of the same size as the prototype's avatar; fall back to the prototype's two-letter avatar (`FB` / `FL` / `IG` / `YT` / `TT` on the brand colour) only when no icon can be loaded. No third-party brand logo is bundled in the app. The same rule applies to every screen that shows an installed app (App Blocker rows, Focus Profile app pickers, the Safety List): one shared composable, real launcher icon, abbreviation only as the fallback.
- Five groups in the order **Facebook · Facebook Lite · Instagram · YouTube · TikTok**; the YouTube group has two rows — **Shorts** (mandatory, "Always") and **Comments off** (an optional toggle, caption "Optional · comments stay closed, videos play normally"). Brand and surface names stay in English in both languages.
- When Main Protection is on, enforcement is operational, at least one supported app is installed and no Quick Pause is active, show a full-width outlined **Bypass with PIN** action below the three-strike information banner; while the global Reels & Shorts bypass is active it reads **Bypass active** and is disabled. A muted note below says a running 10-second hard lock cannot be skipped.
- Simulated device, **YouTube Comments-off card**: the fake YouTube header has a round `message` icon button beside the heart; with Comments off, tapping it opens the standard full-screen block card — `message` icon, "YouTube Comments are off" / "ইউটিউব কমেন্ট বন্ধ", one line of text, a single **Got it** that closes the card and leaves YouTube open (no "Attempt N of 3", no Home). With Comments off, the button toggles a three-comment panel under the feed. The fake apps' Stories / Videos tabs use their own glyphs (`circle` / `youtube`), never the Reels play icon.

### 7.13 Self-Lock PIN modal (unlock and confirmations)
- **Dialog positioning (D-127):** the app-rendered PIN dialog card (`Dialog` with `WindowInsets.safeDrawing` container padding and internal `.verticalScroll(...)`) sits ~24 dp lower than vertical center, clamped safely within container bounds so the keypad, "Use biometric", "Forgot PIN?", and Cancel remain reachable across small screens, large font scales, and landscape. Android's native `BiometricPrompt` sheet stays system-positioned.
- After the 1st–2nd wrong PIN: "Incorrect PIN", the keypad stays enabled, no lockout line. From the **3rd** wrong attempt the keypad is disabled and the error line reads "Too many attempts · try again in N s" (15 s each through the 8th; the 9th offers Recovery — `02_AppFlow.md` §16a).
- The optional **Use biometric** button invokes Android's native `BiometricPrompt`; Android may use any enrolled system modality, including face. Focus Harbor does not build face recognition or authentication. The PIN lockout disables this button too. Bengali: "বায়োমেট্রিক ব্যবহার করুন". When **First unlock method** is set to **System biometric prompt first** (Settings → Commitment & Security, `pinUnlockFirstMethod == "biometric"`) AND Biometric unlock is ON AND hardware biometric is usable AND the PIN is not locked out, `PinModal` auto-launches Android's generic `BiometricPrompt` once on open and falls back cleanly to the keypad on cancel, failure, or unavailability. Default is **PIN first**. The Settings switch is labelled **Biometric unlock** / **বায়োমেট্রিক আনলক**; it controls only whether the system prompt is offered and is not a modality selector.

### 7.14 Set New PIN — two steps, one box at a time
- Title "Set New PIN" (subtitle "Self-Lock PIN"), safe-drawing inset and scrollable, with the app bottom navigation bar hidden (system bars remain visible) across Step 1, Step 2, and Recovery until Cancel or Save completes. **Step 1:** the New PIN box only (one full-width box) with the hint "Choose a 5-digit PIN. Nothing is saved yet." and a **Next** button (enabled at exactly 5 digits; a 6th digit is ignored; nothing advances by itself). **Step 2:** the Confirm PIN box only with the hint "Now enter the same 5 digits again." and a **Save** button (enabled at 5 digits). The footnote changes per step ("… you confirm them on the next step." / "… nothing is saved until you tap Save."). Backspace on an *empty* Confirm box returns to step 1 with the chosen PIN kept; a mismatch clears both boxes and returns to step 1 with "The two PINs don't match — start again with a new PIN". Eye toggle, Clear, copy / paste off, the loading state and the atomic save are as in `02_AppFlow.md` §16c. No `FLAG_SECURE` on this screen.

### 7.15 Privacy Policy page (Settings → Data & Privacy → Privacy Policy)
One card: a bold "**In short**" lead + paragraph; then titled sections — "**What the app keeps**" (a 4-item list), "**Permissions, and what each one is for**" (an 8-item list of *permission name — reason* pairs, then the "never asks for the camera…" line), "**What leaves the phone**" (a 2-item list), "**Deleting your data**" (paragraph), "**If this policy changes**" (paragraph); the dated line "Last updated 6 December 2026 · this page is the complete policy" in the tiny muted style. Plain lists at 12.5 px / 1.5; no new tokens. The text is `09_PrivacyPolicy.md` (English and Bengali).

### 7.16 Tutorial
Cards without any spec / section badge — a title, a subtitle, a chevron; the intro line "Everything the app does, explained plainly. Tap a topic to open it — each one has a button that takes you straight to its screen." Search over titles and text.

### 7.17 Dashboard customisation
Settings → Dashboard: the Home card order (reorder-only, §7.1). Focus Hub: Settings → Customize Focus Hub (§7.2).

## 8. Core Component States (Material 3 conventions, themed with the tokens above)
- **Primary button:** default (Primary Forest / Sage fill), pressed (slightly darker), disabled (Disabled fill, reduced opacity), loading (inline spinner, no layout shift).
- **Card:** Surface background, soft shadow, corners on the 18 dp-family radius system (cards 16–22 px per §7); interactive cards lift slightly on press.
- **Toggle / switch:** ON = Primary Sage / Forest; OFF = Outline / Disabled — **never red** for a simple OFF (Error / red is reserved for the Protection-OFF composition and destructive actions). Hub-sized switches are 46 × 27.
- **PIN entry modal:** Surface / Elevated Surface background; the Error token only for incorrect-PIN feedback.
- **Hard-Lock Countdown screen** (Reels / Shorts 3rd-attempt state): full-screen, high-contrast, a large countdown numeral, no dismiss affordance, Error / Warning tones used sparingly — firm, not punitive.

### 8a. Universal Feature Status Badge
Every applicable feature (Protection Card, Focus Profile, App Blocker per app, Reels & Shorts, Adult Content detection, Mindful Scroll, Notification Control, the Focus Hub cards) shows one consistent small badge, never a bare toggle with no label. Behaviour in `02_AppFlow.md` §17 (the status always reflects the real verified state).

| State | Badge | Colour |
|---|---|---|
| Active | "Active" pill (the hub cards use "On" / "Default on") | Success tone |
| Inactive | "Off" pill | Disabled tone |
| Scheduled | "Scheduled" pill (clock icon) | Info tone |
| Paused | "Paused" pill (pause icon) | Warning tone |
| Permission Required | "Permission Required" pill — **"Permission"** (BN "অনুমতি") on the Focus Hub cards, never wrapping | Warning tone |
| Error | "Error" pill | Error tone |

Each feature shows only the states that can actually apply to it.

### 8a-i. Protection Health Overview tiers
A distinct three-tier indicator used only by the Protection Health Overview (`02_AppFlow.md` §15a): Healthy (Success) · Needs Attention (Warning) · Error (Error). Never merged with the badge above.

### 8a-ii. Focus Hub grid
Two columns of compact cards (§7.2) — the same glass / card language as the rest of the app, sized for comfortable tap targets at two per row.

### 8b. Clock / Timer / Stopwatch — immersive mode
- Full-screen: hides the app header, the bottom navigation **and** the system status bar — true immersive.
- Auto-hide controls: a 2-second reveal-on-tap that restarts on every new tap, never hides mid-interaction and never pauses the Timer / Stopwatch. Timer completion is the exception — controls stay visible until dismissed.
- Timer: a circular progress ring in Primary Sage / Forest Green on an Outline track (the same treatment as the Study Goal Card).
- Typography: bold tabular-numeral digits throughout; no thin or decorative fonts.
- Only the Light / Dark palette — no new colours for this section.

### 8c. Persistent mini-player
A thin glass strip anchored just above the bottom navigation whenever Wave audio plays **outside the Wave tab**: title, Play / Pause, Stop — deliberately low; no volume slider or extra controls (those stay in Wave and in the media notification). It never pushes the bottom navigation off-screen or meaningfully shrinks the content area. It is shown on every screen **except the Study session full screen** (§7.9).

### 8d. Settings grouping
Settings renders as **grouped sections with headers** — **Protection · Productivity · App Experience · Account & Security · Data & Privacy** — not a flat list of identical boxes: a header label plus a slightly larger top margin (optionally a faint divider) between groups. Under Commitment & Security → Self-Lock PIN management, the optional local controls are **Biometric unlock** / **বায়োমেট্রিক আনলক** (Android's native prompt chooses the available modality; do not label as fingerprint-only) and **First unlock method** / **প্রথমে কোনটি দেখাবে** (**PIN first** default vs **System biometric prompt first** with generic biometric fallback helper text).

## 9. Theming
Two selectable themes plus the system default: **Light, Dark, System** (§2). A green theme is out of scope. Every screen uses only the §2 tokens (plus the two special-case colours).

## 10. Bengali copy
The app is fully bilingual (English + Bengali) at launch — no partially localised screen. The Bengali is **meaning-based, in a natural human voice, with feature names kept in English** (Strict Focus, Allowed Apps, Focus Profile, Calm Space, Keep Me Out, Safety Mode, Lock My Phone, Quick Fix, Mindful Scroll, Honesty Reminder, Commitment Mode, Panic Mode, Brain Dump, Worry Time, Thought Labeling, Emergency Allowance …). Brand and surface names on the Reels & Shorts screen and the sound names and briefs in Wave stay English in both languages. The complete string table is `strings/strings.md`; the prototype's `t('English', 'বাংলা')` calls are the authority.
