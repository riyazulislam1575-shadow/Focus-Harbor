# Wave sound sources — the 60 sounds and where each one comes from

Companion to `docs/02_AppFlow.md` §10d–§10e and `docs/05_Schema.md` §2.10b. One row per sound of the prototype's library (`prototype/parts/audio.js`, `SOUNDS`), matched against the public Moodist catalogue (`github.com/remvze/moodist`, branch `main`, `src/data/sounds/*.tsx`, read on 6 December 2026). **All 60 match** — 56 by identical id, 4 by name (the id differs; see the Notes column).

- **Our id never changes** (loved sounds and saved mixes key on it). The Moodist id / file name is given only so the right recording can be fetched; it is *not* our id.
- **Moodist file** = the path inside the Moodist project; the Moodist web app serves it from its own origin (`moodist.mvze.net` + path). The repository does not contain the audio. Fetch each file from the running app or its release bundle, and record the exact URL + SHA-256 you used in the licence tracker (`02_AppFlow.md` §10e) before it ships.
- **Licence:** Moodist's code is MIT. Its README states that its sounds come from third-party providers under the **Pixabay Content License** or **CC0**, *per recording*. Which of the two applies to each of these 60 files is **not stated per file** by Moodist — that per-recording verification is still open (`RECONCILIATION.md` §4 item 5, `06_Plan.md` task 0.10). Nothing here is a licence grant; it is a map.
- **Prototype:** every sound is synthesised in-browser (`audio.js`); no audio file is shipped in this package.


| # | Our category (count) | Our name (EN) | Our id | Moodist label | Moodist id | Moodist category | Moodist file | Notes |
|---|---|---|---|---|---|---|---|---|
| 1 | Rain (8) | Light Rain | `light-rain` | Light Rain | `light-rain` | Rain | `/sounds/rain/light-rain.mp3` |  |
| 2 | Rain (8) | Heavy Rain | `heavy-rain` | Heavy Rain | `heavy-rain` | Rain | `/sounds/rain/heavy-rain.mp3` |  |
| 3 | Rain (8) | Thunder | `thunder` | Thunder | `thunder` | Rain | `/sounds/rain/thunder.mp3` |  |
| 4 | Rain (8) | Rain on Car Roof | `rain-on-car-roof` | Rain on Car Roof | `rain-on-car-roof` | Rain | `/sounds/rain/rain-on-car-roof.mp3` |  |
| 5 | Rain (8) | Rain on Umbrella | `rain-on-umbrella` | Rain on Umbrella | `rain-on-umbrella` | Rain | `/sounds/rain/rain-on-umbrella.mp3` |  |
| 6 | Rain (8) | Rain on Tent | `rain-on-tent` | Rain on Tent | `rain-on-tent` | Rain | `/sounds/rain/rain-on-tent.mp3` |  |
| 7 | Rain (8) | Rain on Leaves | `rain-on-leaves` | Rain on Leaves | `rain-on-leaves` | Rain | `/sounds/rain/rain-on-leaves.mp3` |  |
| 8 | Rain (8) | Rain on Window | `rain-on-a-window` | Rain on Window | `rain-on-window` | Rain | `/sounds/rain/rain-on-window.mp3` | Moodist id is rain-on-window (same recording) |
| 9 | Nature (10) | River | `river` | River | `river` | Nature | `/sounds/nature/river.mp3` |  |
| 10 | Nature (10) | Waves | `waves` | Waves | `waves` | Nature | `/sounds/nature/waves.mp3` |  |
| 11 | Nature (10) | Waterfall | `waterfall` | Waterfall | `waterfall` | Nature | `/sounds/nature/waterfall.mp3` |  |
| 12 | Nature (10) | Droplets | `droplets` | Droplets | `droplets` | Nature | `/sounds/nature/droplets.mp3` |  |
| 13 | Nature (10) | Campfire | `campfire` | Campfire | `campfire` | Nature | `/sounds/nature/campfire.mp3` |  |
| 14 | Nature (10) | Wind | `wind` | Wind | `wind` | Nature | `/sounds/nature/wind.mp3` |  |
| 15 | Nature (10) | Howling Wind | `howling-wind` | Howling Wind | `howling-wind` | Nature | `/sounds/nature/howling-wind.mp3` |  |
| 16 | Nature (10) | Wind in Trees | `wind-in-trees` | Wind in Trees | `wind-in-trees` | Nature | `/sounds/nature/wind-in-trees.mp3` |  |
| 17 | Nature (10) | Jungle | `jungle` | Jungle | `jungle` | Nature | `/sounds/nature/jungle.mp3` |  |
| 18 | Nature (10) | Walk on Leaves | `walk-on-leaves` | Walk on Leaves | `walk-on-leaves` | Nature | `/sounds/nature/walk-on-leaves.mp3` |  |
| 19 | Animals (9) | Birds | `birds` | Birds | `birds` | Animals | `/sounds/animals/birds.mp3` |  |
| 20 | Animals (9) | Crickets | `crickets` | Crickets | `crickets` | Animals | `/sounds/animals/crickets.mp3` |  |
| 21 | Animals (9) | Owl | `owl` | Owl | `owl` | Animals | `/sounds/animals/owl.mp3` |  |
| 22 | Animals (9) | Seagulls | `seagulls` | Seagulls | `seagulls` | Animals | `/sounds/animals/seagulls.mp3` |  |
| 23 | Animals (9) | Whale | `whale` | Whale | `whale` | Animals | `/sounds/animals/whale.mp3` |  |
| 24 | Animals (9) | Cat Purring | `cat-purring` | Cat Purring | `cat-purring` | Animals | `/sounds/animals/cat-purring.mp3` |  |
| 25 | Animals (9) | Beehive | `beehive` | Beehive | `beehive` | Animals | `/sounds/animals/beehive.mp3` |  |
| 26 | Animals (9) | Horse Gallop | `horse-gallop` | Horse Gallop | `horse-gallop` | Animals | `/sounds/animals/horse-gallop.mp3` |  |
| 27 | Animals (9) | Frog | `frogs` | Frog | `frog` | Animals | `/sounds/animals/frog.mp3` | Moodist id is frog (same recording) |
| 28 | Places (9) | Airport | `airport` | Airport | `airport` | Places | `/sounds/places/airport.mp3` |  |
| 29 | Places (9) | Underwater | `underwater` | Underwater | `underwater` | Places | `/sounds/places/underwater.mp3` |  |
| 30 | Places (9) | Laboratory | `laboratory` | Laboratory | `laboratory` | Places | `/sounds/places/laboratory.mp3` |  |
| 31 | Places (9) | Office | `office` | Office | `office` | Places | `/sounds/places/office.mp3` |  |
| 32 | Places (9) | Restaurant | `restaurant` | Restaurant | `restaurant` | Places | `/sounds/places/restaurant.mp3` |  |
| 33 | Places (9) | Library | `library` | Library | `library` | Places | `/sounds/places/library.mp3` |  |
| 34 | Places (9) | Subway Station | `subway-station` | Subway Station | `subway-station` | Places | `/sounds/places/subway-station.mp3` |  |
| 35 | Places (9) | Café | `cafe` | Cafe | `cafe` | Places | `/sounds/places/cafe.mp3` |  |
| 36 | Places (9) | Night Village | `village-at-night` | Night Village | `night-village` | Places | `/sounds/places/night-village.mp3` | Moodist id is night-village (same recording) |
| 37 | Transport (6) | Train | `train` | Train | `train` | Transport | `/sounds/transport/train.mp3` |  |
| 38 | Transport (6) | Inside a Train | `inside-a-train` | Inside a Train | `inside-a-train` | Transport | `/sounds/transport/inside-a-train.mp3` |  |
| 39 | Transport (6) | Airplane | `airplane` | Airplane | `airplane` | Transport | `/sounds/transport/airplane.mp3` |  |
| 40 | Transport (6) | Sailboat | `sailboat` | Sailboat | `sailboat` | Transport | `/sounds/transport/sailboat.mp3` |  |
| 41 | Transport (6) | Rowing Boat | `rowing-boat` | Rowing Boat | `rowing-boat` | Transport | `/sounds/transport/rowing-boat.mp3` |  |
| 42 | Transport (6) | Submarine | `submarine` | Submarine | `submarine` | Transport | `/sounds/transport/submarine.mp3` |  |
| 43 | Things (7) | Keyboard | `keyboard` | Keyboard | `keyboard` | Things | `/sounds/things/keyboard.mp3` |  |
| 44 | Things (7) | Typewriter | `typewriter` | Typewriter | `typewriter` | Things | `/sounds/things/typewriter.mp3` |  |
| 45 | Things (7) | Paper | `paper` | Paper | `paper` | Things | `/sounds/things/paper.mp3` |  |
| 46 | Things (7) | Clock | `clock` | Clock | `clock` | Things | `/sounds/things/clock.mp3` |  |
| 47 | Things (7) | Ceiling Fan | `ceiling-fan` | Ceiling Fan | `ceiling-fan` | Things | `/sounds/things/ceiling-fan.mp3` |  |
| 48 | Things (7) | Boiling Water | `boiling-water` | Boiling Water | `boiling-water` | Things | `/sounds/things/boiling-water.mp3` |  |
| 49 | Things (7) | Vinyl Effect | `vinyl-crackle` | Vinyl Effect | `vinyl-effect` | Things | `/sounds/things/vinyl-effect.mp3` | Moodist id is vinyl-effect (same recording) |
| 50 | City (5) | Busy Street | `busy-street` | Busy Street | `busy-street` | Urban | `/sounds/urban/busy-street.mp3` |  |
| 51 | City (5) | Traffic | `traffic` | Traffic | `traffic` | Urban | `/sounds/urban/traffic.mp3` |  |
| 52 | City (5) | Highway | `highway` | Highway | `highway` | Urban | `/sounds/urban/highway.mp3` |  |
| 53 | City (5) | Road | `road` | Road | `road` | Urban | `/sounds/urban/road.mp3` |  |
| 54 | City (5) | Crowd | `crowd` | Crowd | `crowd` | Urban | `/sounds/urban/crowd.mp3` |  |
| 55 | Noise (6) | Brown Noise | `brown-noise` | Brown Noise | `brown-noise` | Noise | `/sounds/noise/brown-noise.wav` | Moodist ships this one as .wav (the other sounds are .mp3) |
| 56 | Noise (6) | Pink Noise | `pink-noise` | Pink Noise | `pink-noise` | Noise | `/sounds/noise/pink-noise.wav` | Moodist ships this one as .wav (the other sounds are .mp3) |
| 57 | Noise (6) | White Noise | `white-noise` | White Noise | `white-noise` | Noise | `/sounds/noise/white-noise.wav` | Moodist ships this one as .wav (the other sounds are .mp3) |
| 58 | Noise (6) | Binaural Alpha | `binaural-alpha` | Alpha | `binaural-alpha` | Binaural Beats | `/sounds/binaural/binaural-alpha.wav` | Moodist labels it 'Alpha' in its own 'Binaural Beats' category; our name adds the word Binaural and it sits in our Noise category (6 = 3 noise + 3 binaural) |
| 59 | Noise (6) | Binaural Beta | `binaural-beta` | Beta | `binaural-beta` | Binaural Beats | `/sounds/binaural/binaural-beta.wav` | Moodist labels it 'Beta' (Binaural Beats category); same note as Alpha |
| 60 | Noise (6) | Binaural Gamma | `binaural-gamma` | Gamma | `binaural-gamma` | Binaural Beats | `/sounds/binaural/binaural-gamma.wav` | Moodist labels it 'Gamma' (Binaural Beats category); same note as Alpha |

## Totals

| Category | Ours | Moodist category | Moodist category size (whole catalogue) |
|---|---|---|---|
| Rain | 8 | Rain | 8 |
| Nature | 10 | Nature | 12 |
| Animals | 9 | Animals | 16 |
| Places | 9 | Places | 16 |
| Transport | 6 | Transport | 6 |
| Things | 7 | Things | 16 |
| City | 5 | Urban | 7 |
| Noise | 6 | Binaural Beats + Noise | 5 + 3 |
| **Total** | **60** | | **89 (whole Moodist catalogue)** |

Moodist's catalogue is larger (89 sounds in 9 categories when read); Focus Harbor uses 60 of them. The Credits caption in the app ("60 recordings come from Moodist …") therefore stays truthful.

## Bonus candidates (not in the library)

`02_AppFlow.md` §10d names two pending candidates: **Forest** and **Tin roof**. Neither is in the Moodist catalogue under that name today (Nature: River · Waves · Campfire · Wind · Howling Wind · Wind in Trees · Waterfall · Walk in Snow · Walk on Leaves · Walk on Gravel · Droplets · Jungle; Things has no tin-roof entry). If they are ever added they need their own source and licence record, and the Credits figure must be raised with them.

## The 13 presets

Preset definitions are in `02_AppFlow.md` §10c (`PRESETS` in `audio.js`). A preset is a mix of sound ids + volumes; the ids above are the ones it references. Deep Focus = `brown-noise` 55 · `binaural-alpha` 30.
