# Wave Sound Sources — Moodist Reference Table (`02_AppFlow.md` §10e, `05_Schema.md` §2.10b)

This table maps all **60** built-in Wave sounds in Focus Harbor (`prototype/parts/audio.js`) 1:1 to their corresponding Moodist catalogue entries in `github.com/remvze/moodist` (`main`, `src/data/sounds/*.tsx`).

- **Pre-fill state in `SoundAssetEntity` (`sound_assets`)**: all 60 rows are pre-populated with `originalSource = "Moodist"`, `licenseName = ""` (empty until individually verified), and `verificationStatus = "pending_verification"`.
- **Gate (`06_Plan.md` Phase 0.10 / `02_AppFlow.md` §10e)**: **No audio files are fetched or bundled yet.** Nothing may ship or be marked `approved_for_release` until each individual recording's upstream source URL, creator, and Pixabay Content License / CC0 status are verified (Moodist's MIT license covers its app code, not third-party audio recordings).
- **Catalogue diffs flagged (`isNearMatch` / name differences)**:
  - Four id-only / label differences: `rain-on-a-window ↔ rain-on-window`, `frogs ↔ frog`, `village-at-night ↔ night-village`, `vinyl-crackle ↔ vinyl-effect`.
  - Three binaural tones: `binaural-alpha ↔ alpha`, `binaural-beta ↔ beta`, `binaural-gamma ↔ gamma` (Moodist labels `Plain Alpha` / `Plain Beta` / `Plain Gamma` under category **Binaural Beats**).
  - Remaining 53 sounds carry identical `id` values across Focus Harbor and Moodist.

| # | Focus Harbor `id` | Focus Harbor EN `name` | Focus Harbor `category` | Noise `brief` | Moodist `id` | Moodist `label` | Moodist Category (`src/data/sounds/*.tsx`) | Moodist Audio Path (`public`) | Licence / Verification Status |
|---|---|---|---|---|---|---|---|---|---|
| 1 | `light-rain` | Light Rain | `rain` | — | `light-rain` | Light Rain | Rain (`rain.tsx`) | `/sounds/rain/light-rain.mp3` | `pending_verification` |
| 2 | `heavy-rain` | Heavy Rain | `rain` | — | `heavy-rain` | Heavy Rain | Rain (`rain.tsx`) | `/sounds/rain/heavy-rain.mp3` | `pending_verification` |
| 3 | `thunder` | Thunder | `rain` | — | `thunder` | Thunder | Rain (`rain.tsx`) | `/sounds/rain/thunder.mp3` | `pending_verification` |
| 4 | `rain-on-car-roof` | Rain on Car Roof | `rain` | — | `rain-on-car-roof` | Rain on Car Roof | Rain (`rain.tsx`) | `/sounds/rain/rain-on-car-roof.mp3` | `pending_verification` |
| 5 | `rain-on-umbrella` | Rain on Umbrella | `rain` | — | `rain-on-umbrella` | Rain on Umbrella | Rain (`rain.tsx`) | `/sounds/rain/rain-on-umbrella.mp3` | `pending_verification` |
| 6 | `rain-on-tent` | Rain on Tent | `rain` | — | `rain-on-tent` | Rain on Tent | Rain (`rain.tsx`) | `/sounds/rain/rain-on-tent.mp3` | `pending_verification` |
| 7 | `rain-on-leaves` | Rain on Leaves | `rain` | — | `rain-on-leaves` | Rain on Leaves | Rain (`rain.tsx`) | `/sounds/rain/rain-on-leaves.mp3` | `pending_verification` |
| 8 | `rain-on-a-window` | Rain on Window | `rain` | — | `rain-on-window` | Rain on Window | Rain (`rain.tsx`) | `/sounds/rain/rain-on-window.mp3` | `pending_verification` *(id diff)* |
| 9 | `river` | River | `nature` | — | `river` | River | Nature (`nature.tsx`) | `/sounds/nature/river.mp3` | `pending_verification` |
| 10 | `waves` | Waves | `nature` | — | `waves` | Waves | Nature (`nature.tsx`) | `/sounds/nature/waves.mp3` | `pending_verification` |
| 11 | `waterfall` | Waterfall | `nature` | — | `waterfall` | Waterfall | Nature (`nature.tsx`) | `/sounds/nature/waterfall.mp3` | `pending_verification` |
| 12 | `droplets` | Droplets | `nature` | — | `droplets` | Droplets | Nature (`nature.tsx`) | `/sounds/nature/droplets.mp3` | `pending_verification` |
| 13 | `campfire` | Campfire | `nature` | — | `campfire` | Campfire | Nature (`nature.tsx`) | `/sounds/nature/campfire.mp3` | `pending_verification` |
| 14 | `wind` | Wind | `nature` | — | `wind` | Wind | Nature (`nature.tsx`) | `/sounds/nature/wind.mp3` | `pending_verification` |
| 15 | `howling-wind` | Howling Wind | `nature` | — | `howling-wind` | Howling Wind | Nature (`nature.tsx`) | `/sounds/nature/howling-wind.mp3` | `pending_verification` |
| 16 | `wind-in-trees` | Wind in Trees | `nature` | — | `wind-in-trees` | Wind in Trees | Nature (`nature.tsx`) | `/sounds/nature/wind-in-trees.mp3` | `pending_verification` |
| 17 | `jungle` | Jungle | `nature` | — | `jungle` | Jungle | Nature (`nature.tsx`) | `/sounds/nature/jungle.mp3` | `pending_verification` |
| 18 | `walk-on-leaves` | Walk on Leaves | `nature` | — | `walk-on-leaves` | Walk on Leaves | Nature (`nature.tsx`) | `/sounds/nature/walk-on-leaves.mp3` | `pending_verification` |
| 19 | `birds` | Birds | `animals` | — | `birds` | Birds | Animals (`animals.tsx`) | `/sounds/animals/birds.mp3` | `pending_verification` |
| 20 | `crickets` | Crickets | `animals` | — | `crickets` | Crickets | Animals (`animals.tsx`) | `/sounds/animals/crickets.mp3` | `pending_verification` |
| 21 | `owl` | Owl | `animals` | — | `owl` | Owl | Animals (`animals.tsx`) | `/sounds/animals/owl.mp3` | `pending_verification` |
| 22 | `seagulls` | Seagulls | `animals` | — | `seagulls` | Seagulls | Animals (`animals.tsx`) | `/sounds/animals/seagulls.mp3` | `pending_verification` |
| 23 | `whale` | Whale | `animals` | — | `whale` | Whale | Animals (`animals.tsx`) | `/sounds/animals/whale.mp3` | `pending_verification` |
| 24 | `cat-purring` | Cat Purring | `animals` | — | `cat-purring` | Cat Purring | Animals (`animals.tsx`) | `/sounds/animals/cat-purring.mp3` | `pending_verification` |
| 25 | `beehive` | Beehive | `animals` | — | `beehive` | Beehive | Animals (`animals.tsx`) | `/sounds/animals/beehive.mp3` | `pending_verification` |
| 26 | `horse-gallop` | Horse Gallop | `animals` | — | `horse-gallop` | Horse Gallop | Animals (`animals.tsx`) | `/sounds/animals/horse-gallop.mp3` | `pending_verification` |
| 27 | `frogs` | Frog | `animals` | — | `frog` | Frog | Animals (`animals.tsx`) | `/sounds/animals/frog.mp3` | `pending_verification` *(id diff)* |
| 28 | `airport` | Airport | `places` | — | `airport` | Airport | Places (`places.tsx`) | `/sounds/places/airport.mp3` | `pending_verification` |
| 29 | `underwater` | Underwater | `places` | — | `underwater` | Underwater | Places (`places.tsx`) | `/sounds/places/underwater.mp3` | `pending_verification` |
| 30 | `laboratory` | Laboratory | `places` | — | `laboratory` | Laboratory | Places (`places.tsx`) | `/sounds/places/laboratory.mp3` | `pending_verification` |
| 31 | `office` | Office | `places` | — | `office` | Office | Places (`places.tsx`) | `/sounds/places/office.mp3` | `pending_verification` |
| 32 | `restaurant` | Restaurant | `places` | — | `restaurant` | Restaurant | Places (`places.tsx`) | `/sounds/places/restaurant.mp3` | `pending_verification` |
| 33 | `library` | Library | `places` | — | `library` | Library | Places (`places.tsx`) | `/sounds/places/library.mp3` | `pending_verification` |
| 34 | `subway-station` | Subway Station | `places` | — | `subway-station` | Subway Station | Places (`places.tsx`) | `/sounds/places/subway-station.mp3` | `pending_verification` |
| 35 | `cafe` | Café | `places` | — | `cafe` | Cafe | Places (`places.tsx`) | `/sounds/places/cafe.mp3` | `pending_verification` |
| 36 | `village-at-night` | Night Village | `places` | — | `night-village` | Night Village | Places (`places.tsx`) | `/sounds/places/night-village.mp3` | `pending_verification` *(id diff)* |
| 37 | `train` | Train | `transport` | — | `train` | Train | Transport (`transport.tsx`) | `/sounds/transport/train.mp3` | `pending_verification` |
| 38 | `inside-a-train` | Inside a Train | `transport` | — | `inside-a-train` | Inside a Train | Transport (`transport.tsx`) | `/sounds/transport/inside-a-train.mp3` | `pending_verification` |
| 39 | `airplane` | Airplane | `transport` | — | `airplane` | Airplane | Transport (`transport.tsx`) | `/sounds/transport/airplane.mp3` | `pending_verification` |
| 40 | `sailboat` | Sailboat | `transport` | — | `sailboat` | Sailboat | Transport (`transport.tsx`) | `/sounds/transport/sailboat.mp3` | `pending_verification` |
| 41 | `rowing-boat` | Rowing Boat | `transport` | — | `rowing-boat` | Rowing Boat | Transport (`transport.tsx`) | `/sounds/transport/rowing-boat.mp3` | `pending_verification` |
| 42 | `submarine` | Submarine | `transport` | — | `submarine` | Submarine | Transport (`transport.tsx`) | `/sounds/transport/submarine.mp3` | `pending_verification` |
| 43 | `keyboard` | Keyboard | `things` | — | `keyboard` | Keyboard | Things (`things.tsx`) | `/sounds/things/keyboard.mp3` | `pending_verification` |
| 44 | `typewriter` | Typewriter | `things` | — | `typewriter` | Typewriter | Things (`things.tsx`) | `/sounds/things/typewriter.mp3` | `pending_verification` |
| 45 | `paper` | Paper | `things` | — | `paper` | Paper | Things (`things.tsx`) | `/sounds/things/paper.mp3` | `pending_verification` |
| 46 | `clock` | Clock | `things` | — | `clock` | Clock | Things (`things.tsx`) | `/sounds/things/clock.mp3` | `pending_verification` |
| 47 | `ceiling-fan` | Ceiling Fan | `things` | — | `ceiling-fan` | Ceiling Fan | Things (`things.tsx`) | `/sounds/things/ceiling-fan.mp3` | `pending_verification` |
| 48 | `boiling-water` | Boiling Water | `things` | — | `boiling-water` | Boiling Water | Things (`things.tsx`) | `/sounds/things/boiling-water.mp3` | `pending_verification` |
| 49 | `vinyl-crackle` | Vinyl Effect | `things` | — | `vinyl-effect` | Vinyl Effect | Things (`things.tsx`) | `/sounds/things/vinyl-effect.mp3` | `pending_verification` *(id diff)* |
| 50 | `busy-street` | Busy Street | `urban` *(UI: City)* | — | `busy-street` | Busy Street | Urban (`urban.tsx`) | `/sounds/urban/busy-street.mp3` | `pending_verification` |
| 51 | `traffic` | Traffic | `urban` *(UI: City)* | — | `traffic` | Traffic | Urban (`urban.tsx`) | `/sounds/urban/traffic.mp3` | `pending_verification` |
| 52 | `highway` | Highway | `urban` *(UI: City)* | — | `highway` | Highway | Urban (`urban.tsx`) | `/sounds/urban/highway.mp3` | `pending_verification` |
| 53 | `road` | Road | `urban` *(UI: City)* | — | `road` | Road | Urban (`urban.tsx`) | `/sounds/urban/road.mp3` | `pending_verification` |
| 54 | `crowd` | Crowd | `urban` *(UI: City)* | — | `crowd` | Crowd | Urban (`urban.tsx`) | `/sounds/urban/crowd.mp3` | `pending_verification` |
| 55 | `brown-noise` | Brown Noise | `noise` | `deep and warm` | `brown-noise` | Brown Noise | Noise (`noise.tsx`) | `/sounds/noise/brown-noise.wav` | `pending_verification` |
| 56 | `pink-noise` | Pink Noise | `noise` | `soft, like rainfall` | `pink-noise` | Pink Noise | Noise (`noise.tsx`) | `/sounds/noise/pink-noise.wav` | `pending_verification` |
| 57 | `white-noise` | White Noise | `noise` | `bright, blocks voices` | `white-noise` | White Noise | Noise (`noise.tsx`) | `/sounds/noise/white-noise.wav` | `pending_verification` |
| 58 | `binaural-alpha` | Binaural Alpha | `noise` | `10 Hz, calm. headphones` | `alpha` | Plain Alpha | Binaural Beats (`binaural.tsx`) | `/sounds/binaural/alpha.wav` *(or synthesised)* | `pending_verification` |
| 59 | `binaural-beta` | Binaural Beta | `noise` | `15 Hz, alert. headphones` | `beta` | Plain Beta | Binaural Beats (`binaural.tsx`) | `/sounds/binaural/beta.wav` *(or synthesised)* | `pending_verification` |
| 60 | `binaural-gamma` | Binaural Gamma | `noise` | `40 Hz, sharp. headphones` | `gamma` | Plain Gamma | Binaural Beats (`binaural.tsx`) | `/sounds/binaural/gamma.wav` *(or synthesised)* | `pending_verification` |
