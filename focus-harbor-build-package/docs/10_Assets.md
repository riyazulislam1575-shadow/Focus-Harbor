# 10_Assets.md — every photo, logo and art file the build needs, and where it is used

The prototype (`prototype/index.html`) loads **nothing external**: its 42 images are inline base64 data URIs. This package ships the same 42 as files (plus the full-size originals and the logo exports), so the Android build can use them directly. Every file below was decoded from the prototype and matched by SHA-256 to the prototype's embedded copy (42/42 — see `reference/photos-MANIFEST.txt`; the decoded bytes are in `assets/proof/decoded-from-index.html/` so anyone can re-verify without the app).

## 1. The logo — `assets/logo/`

| File | Use |
|---|---|
| `in-use/icon-128.png` | **The one logo** (128 × 128 px PNG, RGBA, transparent corners): a rounded-square tile in deep forest green (`#08140F` → `#133023`) carrying a mint "harbor arc" (`#55DA99`) with a `#96F6CA` dot on two small feet. Used by: the boot splash in OFF mode (faded / scaled, light sweep clipped to its shape — never re-drawn or tinted, `02_AppFlow.md` §0a), the simulated launcher icon, the Play Store icon (`03_UI_Spec.md` §1a). A copy is also at `docs/icon-128.png` for quick viewing. |
| `exports/focus-harbor-app-icon.svg` | the vector recreation of the mark (geometry and colours measured from the PNG) — the source for every size |
| `exports/focus-harbor-app-icon-192.png` / `-512.png` / `-1024.png` | the store / launcher sizes |
| `exports/focus-harbor-adaptive-bg.svg` + `-324.png` / `-432.png` | the Android adaptive-icon background layer (108 dp full-bleed, the gradient mapped to the central 72 dp) |
| `exports/focus-harbor-adaptive-fg.svg` + `-324.png` / `-432.png` | the adaptive-icon foreground layer (the arc + dot + feet) |
| `exports/focus-harbor-adaptive-mono.svg` + `-324.png` / `-432.png` | the monochrome (themed-icon) layer |
| `exports/adaptive-preview.png` | a preview of the composed adaptive icon |

**Rule:** the logo is a bitmap mark, not a recolourable glyph — never re-draw it from an icon set, tint it, or mask it into another shape. The storm → shelter splash scene (ON mode) shows **no logo**.

## 2. Wave preset photos — `assets/preset-photos/`
13 human-approved realistic photographs (one per Sound Preset) plus a **default** photo (a misty mountain valley) for the no-preset case. Each exists in three builds:

| Size | Count | Used in the prototype | Use in the app |
|---|---|---|---|
| `<slug>-192.jpg` (14) | mixer-thumb size | the island player's thumb (`.wv-thumb`); the Lock My Phone lock screen's Wave preset card background (`lkWavePaint`) | the mini-player thumbnail; the lock-screen preset card |
| `<slug>-320.jpg` (13) | tile size | the preset row tiles (`.wv-ptile`, 132 × 88 px) | the preset tile row |
| `<slug>-640.jpg` (14) | hero size | the Now Playing hero (`#npCard`) | the Wave hero |
| `source-full-size/<slug>.jpg` + `default.jpg` (14) | the chosen originals (various sizes) | not used at runtime | the source for any other density |

Slugs (in preset order): `deep-focus` · `rainy-cafe` · `late-night-coding` · `monsoon-night` · `thunderstorm` · `forest-walk` · `beach` · `cozy-cabin` · `study-hall` · `night-train` · `garden-dawn` · `riverside` · `rainy-window` · plus `default`.

Rules from the directives: every preset photo was **chosen by the human** from generated options (approval before anything goes into the app); a new photo needs the same approval; the photos are never regenerated, tinted or re-drawn — the hero only carries a bottom text shade in the photo's own dark tone (`02_AppFlow.md` §10b).

## 3. The 8 former Wave scene photos — not in this package
The category scene photos of the first Wave redesign (8 categories + an idle landscape) were **deleted on the human's directive** when the hero switched to the preset photos. They survive only inside the version backups of the design workspace. Do not reintroduce them.

## 4. Icons — no image files
Every icon in the app is an inline SVG glyph from three libraries (Lucide outline, Tabler, MDI filled) — `prototype/parts/icons.js` holds the 172 glyphs (174 declarations — `users` and `camera` twice, the last wins; 367 path elements; see `RECONCILIATION.md` `P-21`), and `handoff-work`-style inventories are in `docs/03_UI_Spec.md` §5. The Android build uses the same glyphs (Lucide / Tabler / MDI are bundled as Compose `ImageVector`s in `IconVectorRegistry.kt`). There is **no PNG icon sheet**; the only bitmap icon is the logo.

## 5. Audio — no audio files
All 60 Wave sounds are **synthesised in the browser** in the prototype (`prototype/parts/audio.js` — one recipe per sound, e.g. Binaural Alpha = two sine oscillators hard-panned, carrier 200 Hz, beat 10 Hz). No audio file is shipped anywhere in this package. For the Android build see `RECONCILIATION.md` §4 item 4 and `reference/sound-sources.md` (real Moodist recordings after per-recording licence verification, or port the recipes).

## 6. Reference screenshots — `assets/proof/`
`assets/proof/decoded-from-index.html/01-…42-*.jpg` are the 42 images decoded from the prototype in the order they appear in it — a proof set, not an extra asset library. (The human's own reference screenshots and the preset mood grid were deleted on directive D-108 / D-109 and are not part of the package.)

## 7. Fonts — bundled in Android (`android/app/src/main/res/font/`)
The prototype declares no `@font-face`; it relies on Inter and Noto Sans Bengali / Hind Siliguri being present on the system. The Android build bundles the open-source font families (SIL Open Font License 1.1) directly in `android/app/src/main/res/font/` (`03_UI_Spec.md` §3, `06_Plan.md` task 1.4; provenance recorded in `android/FONT_LICENSES.md`):
- **Inter v4.1** (`4.001;git-9221beed3`, SIL OFL 1.1) — static TTFs: `inter_regular.ttf`, `inter_medium.ttf`, `inter_semibold.ttf`, `inter_bold.ttf`, `inter_extrabold.ttf`.
- **Noto Sans Bengali v3.011** (`NotoSansBengali-v3.011`, SIL OFL 1.1) — static hinted TTFs: `noto_sans_bengali_regular.ttf`, `noto_sans_bengali_medium.ttf`, `noto_sans_bengali_semibold.ttf`, `noto_sans_bengali_bold.ttf`, `noto_sans_bengali_extrabold.ttf`.
