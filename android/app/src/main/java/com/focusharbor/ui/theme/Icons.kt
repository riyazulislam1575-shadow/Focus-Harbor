package com.focusharbor.ui.theme

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.concurrent.ConcurrentHashMap

/**
 * Centralised icon mapping object (`03_UI_Spec.md` §5).
 * Every feature, nav tab, settings row, Wave category, and proposed glyph is defined here
 * so any later glyph change requires editing one line only.
 */
object FocusHarborIcons {
    // ---- Bottom Navigation (5 locked tabs, 03_UI_Spec.md §4 / §5.1) ----
    const val NAV_HOME = "house"
    const val NAV_FOCUS = "target"
    const val NAV_STUDY = "book-open"
    const val NAV_WAVE = "audio-lines"
    const val NAV_SETTINGS = "settings"

    // ---- Features & Hub (locked + human exceptions) ----
    const val FOCUS_PROFILE = "layers"
    const val FOCUS_PROFILE_CARD_CLOCK = "clock"
    const val REELS_SHORTS = "vertical-video" // D-115 human pick (option A); replaces tv-minimal-play
    const val APP_BLOCKER = "apps-off" // Tabler outline (locked D-106)
    const val CALM_SPACE = "mdi-sprout" // MDI filled (locked D-107)
    const val CALM_BREATHING = "wind"
    const val CALM_GROUNDING = "hand"
    const val PANIC_MODE = "siren"
    const val KEEP_ME_OUT = "door-closed" // Lucide door-closed (locked D-106)
    const val LOCK_MY_PHONE = "mdi-cellphone-lock" // MDI filled (locked D-106)
    const val LOCK_SCREEN_LOCK = "lock"
    const val LOCK_MY_PHONE_KEY = "parachute"
    const val STRICT_FOCUS = "crosshair"
    const val HONESTY_REMINDER = "heart-handshake"
    const val SAFETY_MODE = "eye-off"
    const val MINDFUL_SCROLL = "mouse"
    const val STUDY_MODE = "book-open"
    const val CLOCK = "clock"
    const val QUICK_FIX = "wrench"
    const val TUTORIAL = "circle-question-mark"

    // ---- Proposed glyphs (keep swappable here per 03_UI_Spec.md §5 & Phase 0.9 confirmation) ----
    const val POMODORO = "timer"
    const val REPORTS = "chart"
    const val PROTECTION_ON = "shield-check"
    const val PROTECTION_OFF = "shield-alert" // Rendered grey (#A5AAA2) on red circle (#B54743)
    const val SEARCH = "search"
    const val PLUS = "plus"
    const val X = "x"
    const val TIMER = "timer"
    const val GLOBE = "globe"
    const val INFO = "info"
    const val BELL_OFF = "bell-off"
    const val CALENDAR = "calendar"
    const val PENCIL = "pencil"
    const val CHEVRON_RIGHT = "chevron-right"
    const val TRASH = "trash"
    const val PLAY = "play"

    // ---- Shared actions, states & setup glyphs (`03_UI_Spec.md` §5.1) ----
    const val ACTION_BACK = "arrow-left"
    const val ACTION_CHECK = "check"
    const val ACTION_RECHECK = "refresh-cw"
    const val ACTION_EXTERNAL = "external-link"
    const val STATE_WARNING = "alert-triangle"
    const val STATUS_DNS_LOCK = "lock"
    const val HEALTH = "heart-pulse"
    const val SETUP_DNS = "wifi"
    const val SETUP_OVERLAY = "monitor"
    const val SETUP_ACCESSIBILITY = "accessibility"
    const val TRENDING_DOWN = "trending-down"
    const val TRENDING_UP = "trending-up"

    // ---- Settings rows (`03_UI_Spec.md` §5.1) ----
    const val SETTINGS_PROTECTION_OVERVIEW = "shield-check"
    const val SETTINGS_PROTECTION_SETTINGS = "shield-check"
    const val SETTINGS_ADULT_CONTENT = "eye-off"
    const val SETTINGS_STUDY = "book-open"
    const val SETTINGS_APPEARANCE = "sun"
    const val SETTINGS_LANGUAGE = "languages"
    const val SETTINGS_NOTIFICATIONS = "bell"
    const val SETTINGS_DASHBOARD = "grid"
    const val SETTINGS_CUSTOMIZE_HUB = "sliders"
    const val SETTINGS_PERMISSIONS = "accessibility"
    const val SETTINGS_COMMITMENT_SECURITY = "shield-check"
    const val SETTINGS_DATA_STORAGE = "device-floppy"
    const val SETTINGS_PRIVACY_POLICY = "shield-check"

    // ---- Wave categories (`03_UI_Spec.md` §5.3) ----
    const val WAVE_CAT_RAIN = "cloud-rain"
    const val WAVE_CAT_NATURE = "trees"
    const val WAVE_CAT_ANIMALS = "bird"
    const val WAVE_CAT_PLACES = "library"
    const val WAVE_CAT_TRANSPORT = "tb-train"
    const val WAVE_CAT_THINGS = "clock"
    const val WAVE_CAT_CITY = "house"
    const val WAVE_CAT_NOISE = "audio-lines"
    const val WAVE_CAT_LOVED = "heart"
    const val WAVE_SHUFFLE = "tb-arrows-shuffle"
    const val WAVE_PLAY_FILLED = "tb-player-play-filled"
    const val WAVE_PAUSE_FILLED = "tb-player-pause-filled"
    const val WAVE_QURAN_BADGE = "book"
    const val WAVE_QURAN_DOWNLOAD = "arrow-down-to-line"
    const val WAVE_MY_AUDIO_BADGE = "music"
    const val WAVE_VOLUME = "volume"

    // ---- Wave sound id -> Tabler outline key (`03_UI_Spec.md` §5.4) ----
    val WAVE_SOUND_ICONS: Map<String, String> = mapOf(
        "light-rain" to "tb-cloud-rain",
        "heavy-rain" to "tb-droplets",
        "thunder" to "tb-cloud-storm",
        "rain-on-car-roof" to "tb-car",
        "rain-on-umbrella" to "tb-umbrella",
        "rain-on-tent" to "tb-tent",
        "rain-on-leaves" to "tb-leaf",
        "rain-on-a-window" to "tb-window",
        "river" to "tb-ripple",
        "waves" to "tb-beach",
        "waterfall" to "tb-mountain",
        "droplets" to "tb-droplet",
        "campfire" to "tb-campfire",
        "wind" to "tb-wind",
        "howling-wind" to "tb-tornado",
        "wind-in-trees" to "tb-tree",
        "jungle" to "tb-plant-2",
        "walk-on-leaves" to "tb-leaf-2",
        "birds" to "tb-feather",
        "crickets" to "tb-moon-stars",
        "owl" to "tb-moon",
        "seagulls" to "tb-anchor",
        "whale" to "tb-fish",
        "cat-purring" to "tb-cat",
        "beehive" to "tb-flower",
        "horse-gallop" to "tb-horse-toy",
        "frogs" to "tb-leaf-2",
        "airport" to "tb-building-airport",
        "underwater" to "tb-scuba-mask",
        "laboratory" to "tb-flask",
        "office" to "tb-briefcase",
        "restaurant" to "tb-tools-kitchen-2",
        "library" to "tb-books",
        "subway-station" to "tb-building-tunnel",
        "cafe" to "tb-coffee",
        "village-at-night" to "tb-home-2",
        "train" to "tb-train",
        "inside-a-train" to "tb-armchair",
        "airplane" to "tb-plane-inflight",
        "sailboat" to "tb-sailboat",
        "rowing-boat" to "tb-sailboat-2",
        "submarine" to "tb-submarine",
        "keyboard" to "tb-keyboard",
        "typewriter" to "tb-file-text",
        "paper" to "tb-notes",
        "clock" to "tb-clock",
        "ceiling-fan" to "tb-propeller",
        "boiling-water" to "tb-teapot",
        "vinyl-crackle" to "tb-vinyl",
        "busy-street" to "tb-building-community",
        "traffic" to "tb-traffic-lights",
        "highway" to "tb-road",
        "road" to "tb-car-suv",
        "crowd" to "tb-users-group",
        "brown-noise" to "tb-wave-saw-tool",
        "pink-noise" to "tb-wave-sine",
        "white-noise" to "tb-grain",
        "binaural-alpha" to "tb-headphones",
        "binaural-beta" to "tb-headphones",
        "binaural-gamma" to "tb-headphones",
    )

    private val vectorCache = ConcurrentHashMap<String, ImageVector>()

    fun allKeys(): Set<String> = IconVectorRegistry.paths.keys

    fun vectorFor(key: String): ImageVector =
        vectorCache.computeIfAbsent(key) { buildImageVector(key) }

    private fun buildImageVector(key: String): ImageVector {
        val specs = IconVectorRegistry.paths[key]
            ?: IconVectorRegistry.paths["circle"]
            ?: emptyList()
        val builder = ImageVector.Builder(
            name = key,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        )
        val tintBrush = SolidColor(Color.Black)
        for (spec in specs) {
            // TODO(agent): Verify PathParser handling for every Tabler/Lucide SVG arc in Android Studio build.
            val nodes = PathParser().parsePathString(spec.pathData).toNodes()
            builder.addPath(
                pathData = nodes,
                fill = if (spec.isFilled) tintBrush else null,
                stroke = if (spec.hasStroke) tintBrush else null,
                strokeLineWidth = if (spec.hasStroke) 1.9f else 0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return builder.build()
    }
}

@Composable
fun FocusHarborIcon(
    key: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = LocalContentColor.current,
) {
    val vector = remember(key) { FocusHarborIcons.vectorFor(key) }
    Icon(
        imageVector = vector,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint,
    )
}
