package com.focusharbor.data.repository

import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.data.db.entity.ScheduleEntity
import com.focusharbor.data.db.entity.SoundAssetEntity
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Authoritative defaults matching `prototype/parts/core.js` (`DEFAULTS`, L81–106) and `docs/05_Schema.md` §2.
 * Also locks the Wave preset / Noise brief contract (`02_AppFlow.md` §10c–d) without implementing audio playback.
 */
object PrototypeDefaults {

    val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    // ---- Appearance, language, boot (core.js L82-83) ----
    const val THEME: String = "light"
    const val LANGUAGE: String = "en"
    const val SPLASH_ANIMATION_ENABLED: Boolean = true
    const val FIRST_BOOT_DONE: Boolean = false

    // ---- Setup and protection (core.js L85-87) ----
    const val SETUP_STEP: Int = 1
    const val SETUP_COMPLETED: Boolean = false
    const val BATTERY_OPTIMIZATION_ACKNOWLEDGED: Boolean = false
    const val PROTECTION_ENABLED: Boolean = false
    val DNS_TAMPER_FLAG: String? = null
    const val REQUIRED_PRIVATE_DNS_HOST: String = "family.adguard-dns.com"

    // ---- Self-Lock PIN (core.js L88, 02_AppFlow.md §16a) ----
    val PIN_HASH: String? = null
    const val FINGERPRINT_UNLOCK_ENABLED: Boolean = true
    const val PIN_RETRY_COUNT: Int = 0
    val PIN_LOCKOUT_UNTIL: Long? = null
    const val PIN_LENGTH: Int = 5
    const val PIN_LOCKOUT_DURATION_MS: Long = 15_000L
    const val PIN_KEYSTORE_ALIAS: String = "focus_harbor_self_lock_pin_hmac"

    // ---- Commitment / device (core.js L102, 05_Schema.md §2.1) ----
    const val UNINSTALL_PROTECTION_ENABLED: Boolean = false
    const val COMMITMENT_MODE_ENABLED: Boolean = false
    const val LOW_RAM_MODE_ENABLED: Boolean = false

    // ---- Never-blocked system apps (core.js L55) ----
    val SYSTEM_APP_IDS: List<String> = listOf("phone", "contacts", "messages", "camera")

    // ---- Focus tools (core.js L84, 05_Schema.md §2.1) ----
    const val STRICT_FOCUS_DEFAULT: Boolean = false
    val DEFAULT_SAFETY_APPS: List<String> = listOf(
        "instagram", "facebook", "fblite", "youtube", "tiktok",
        "x", "reddit", "linkedin", "snapchat",
    )
    val DEFAULT_HONESTY_APPS: List<String> = listOf(
        "instagram", "facebook", "youtube", "tiktok", "x", "reddit",
    )
    const val HONESTY_DEFAULT_FREQUENCY: String = "always"
    const val HONESTY_DEFAULT_SECONDS: Int = 5
    const val HONESTY_DEFAULT_AFTER: String = "question"
    const val PANIC_CALM_SECONDS: Int = 60
    const val PANIC_BLOCK_MINUTES: Int = 10

    val HUB_PRESET_ORDER: List<String> = listOf(
        "profiles", "strict", "calm", "lockphone",
        "study", "clock", "keepmeout", "honesty",
        "safety", "mindful", "appblocker", "quickfix",
    )
    val HUB_PRESET_MAIN: List<String> = listOf("profiles", "strict", "calm", "lockphone")

    // ---- Blocking features (core.js L90-95) ----
    const val NSFW_DETECTION_ENABLED: Boolean = true
    const val NSFW_DETECTION_MODE: String = "blur"
    const val NSFW_SCAN_FREQUENCY: String = "balanced"
    const val NSFW_BROWSER_SCAN_ENABLED: Boolean = true
    val DEFAULT_NSFW_SCAN_TARGETS: List<String> = listOf("facebook", "instagram", "youtube")

    const val WEBSITE_BLOCKER_REDIRECT_URL: String = "https://www.hadithbd.com/"
    val DEFAULT_BLOCKED_WEBSITES: List<String> = listOf("reddit.com", "twitter.com")
    val DEFAULT_WHITELIST_APPS: List<String> = listOf("gmail", "notion")

    const val SCROLL_DELAY_ENABLED: Boolean = false
    const val SCROLL_DELAY_THRESHOLD: Int = 3
    const val SCROLL_DELAY_MIN_DURATION_SECONDS: Int = 15
    val DEFAULT_SCROLL_DELAY_TARGETS: List<String> = listOf(
        "instagram", "facebook", "x", "tiktok", "reddit", "linkedin", "snapchat",
    )

    // ---- Notifications (core.js L96) ----
    const val SILENCE_DURING_FOCUS_SESSION_ENABLED: Boolean = true
    val DEFAULT_NOTIFICATION_SILENCE_APPS: List<String> = listOf("reddit", "x")
    const val NOTIF_SOUND_DEFAULT: Boolean = true
    const val NOTIF_VIBRATE_DEFAULT: Boolean = true

    // ---- Clock (core.js L100) ----
    const val CLOCK_STYLE_CLOCK: String = "digital"
    const val CLOCK_STYLE_TIMER: String = "ring"
    const val CLOCK_STYLE_STOPWATCH: String = "digital"

    // ---- Pause & Emergency Allowance (core.js L89) ----
    const val DAILY_PAUSE_ALLOWANCE_MINUTES: Int = 30
    const val DAILY_PAUSE_INITIAL_REMAINING_SECONDS: Int = 1800
    const val EMERGENCY_ALLOWANCE_RESET_TIME: String = "00:00"

    // ---- Dashboard / Home (core.js L103, QA_DEFAULT L109) ----
    val QA_DEFAULT: List<String> = listOf("schedule", "reels", "clock", "appblocker", "calm", "tutorial")
    val DASHBOARD_CARD_ORDER: String = QA_DEFAULT.joinToString(",")
    const val DASHBOARD_TOP_CARD: String = "hero"

    // ---- Study Mode (core.js L97) ----
    const val STUDY_DAILY_GOAL_MINUTES: Int = 240
    const val POMODORO_FOCUS_MINUTES: Int = 25
    const val POMODORO_SHORT_BREAK_MINUTES: Int = 5
    const val POMODORO_LONG_BREAK_MINUTES: Int = 15
    const val POMODORO_LONG_BREAK_EVERY: Int = 4
    val DEFAULT_STUDY_ALLOWED_APPS: List<String> = listOf("calculator", "notion")

    val DEFAULT_STUDY_SUBJECTS: List<DefaultSubjectSpec> = listOf(
        DefaultSubjectSpec(id = "ph", name = "Physics", color = "#405D46"),
        DefaultSubjectSpec(id = "ma", name = "Math", color = "#78947B"),
        DefaultSubjectSpec(id = "ch", name = "Chemistry", color = "#B58B70"),
    )
    val DEFAULT_STUDY_TODOS: List<DefaultTodoSpec> = listOf(
        DefaultTodoSpec(id = "t1", title = "Ch. 4 problems 1–10", isCompleted = true),
        DefaultTodoSpec(id = "t2", title = "Revise thermodynamics notes", isCompleted = false),
    )

    // ---- Wave preferences & locked Wave spec contracts (core.js L99, audio.js L59-66, 02_AppFlow.md §10c-d) ----
    const val WAVE_MASTER_VOLUME: Int = 80
    val WAVE_LOVED_IDS: List<String> = emptyList()
    const val WAVE_SHUFFLE: Boolean = false
    const val WAVE_CROSSFADE: Boolean = true
    const val MY_AUDIO_VOLUME: Int = 80
    const val QURAN_DEFAULT_SURAH: Int = 67
    const val QURAN_RECITER: String = "alafasy"
    const val QURAN_SOURCE: String = "stream"

    /** Locked preset composition (`02_AppFlow.md` §10c, `audio.js` L66, `CLAUDE.md` rule 11). */
    val DEEP_FOCUS_PRESET_LAYERS: List<Pair<String, Int>> = listOf(
        "brown-noise" to 55,
        "binaural-alpha" to 30,
    )

    /** Locked six Noise briefs, verbatim in English across both languages (`02_AppFlow.md` §10d, `audio.js` L59-65). */
    val NOISE_BRIEFS: Map<String, String> = linkedMapOf(
        "brown-noise" to "deep and warm",
        "pink-noise" to "soft, like rainfall",
        "white-noise" to "bright, blocks voices",
        "binaural-alpha" to "10 Hz, calm. headphones",
        "binaural-beta" to "15 Hz, alert. headphones",
        "binaural-gamma" to "40 Hz, sharp. headphones",
    )

    // ---- Calm Space (core.js L101) ----
    const val CALM_THOUGHT_LABELING_ENABLED: Boolean = true
    const val CALM_WORRY_TIME_ENABLED: Boolean = true
    const val WORRY_TIME: String = "18:00"
    const val WORRY_DURATION_MINUTES: Int = 15
    const val WORRY_REMINDER_ENABLED: Boolean = true

    // ---- Built-in Focus Profiles (core.js PROFILE_APPS L61 & FIXED_PROFILES L64, 05_Schema.md §2.3) ----
    val SOCIAL_APP_IDS: List<String> = listOf(
        "instagram", "facebook", "fblite", "x", "reddit", "linkedin", "snapchat",
    )
    val VIDEO_APP_IDS: List<String> = listOf("youtube", "tiktok")
    val PROFILE_APPS: Map<String, List<String>> = mapOf(
        "student" to SOCIAL_APP_IDS + VIDEO_APP_IDS + "ludo",
        "productivity" to SOCIAL_APP_IDS + VIDEO_APP_IDS,
        "night" to SOCIAL_APP_IDS + VIDEO_APP_IDS + listOf("ludo", "whatsapp", "browser"),
        "custom" to emptyList(),
    )

    val FIXED_FOCUS_PROFILES: List<DefaultFocusProfileSpec> = listOf(
        DefaultFocusProfileSpec(
            id = "pf-student",
            name = "Student Focus",
            template = "student",
            startTime = "21:00",
            endTime = "23:00",
            activeDays = listOf(6, 0, 1, 2, 3),
        ),
        DefaultFocusProfileSpec(
            id = "pf-productivity",
            name = "Productivity",
            template = "productivity",
            startTime = "09:00",
            endTime = "17:00",
            activeDays = listOf(1, 2, 3, 4, 5),
        ),
        DefaultFocusProfileSpec(
            id = "pf-night",
            name = "Night Detox",
            template = "night",
            startTime = "23:30",
            endTime = "06:00",
            activeDays = listOf(0, 1, 2, 3, 4, 5, 6),
        ),
    )

    /**
     * Generates the three built-in `ScheduleEntity` seed rows matching `core.js` `ensureFixedProfiles()`:
     * `enabled/isActive = false`, `fixed = true`, `name` unchanged, `date = today`.
     */
    fun defaultFixedScheduleEntities(
        todayDateKey: String = LocalDate.now().toString(),
    ): List<ScheduleEntity> = FIXED_FOCUS_PROFILES.map { spec ->
        val templateApps = PROFILE_APPS[spec.template].orEmpty()
        ScheduleEntity(
            id = spec.id,
            name = spec.name,
            fixed = true,
            type = "regular",
            startTime = spec.startTime,
            endTime = spec.endTime,
            activeDays = json.encodeToString(spec.activeDays),
            date = todayDateKey,
            template = spec.template,
            apps = json.encodeToString(templateApps),
            silenceNotifications = false,
            honesty = false,
            isActive = false,
        )
    }

    // ---- Wave 60-sound metadata catalogue (`05_Schema.md` §2.10b, `reference/sound-sources.md`) ----
    // Pre-filled only with metadata; no audio files bundled while Phase 0.10 is open.
    val WAVE_SOUND_ASSETS: List<SoundAssetEntity> = listOf(
        // Rain (8)
        soundAsset("light-rain", "Light Rain", "rain"),
        soundAsset("heavy-rain", "Heavy Rain", "rain"),
        soundAsset("thunder", "Thunder", "rain"),
        soundAsset("rain-on-car-roof", "Rain on Car Roof", "rain"),
        soundAsset("rain-on-umbrella", "Rain on Umbrella", "rain"),
        soundAsset("rain-on-tent", "Rain on Tent", "rain"),
        soundAsset("rain-on-leaves", "Rain on Leaves", "rain"),
        soundAsset("rain-on-a-window", "Rain on Window", "rain", isNearMatch = true),
        // Nature (10)
        soundAsset("river", "River", "nature"),
        soundAsset("waves", "Waves", "nature"),
        soundAsset("waterfall", "Waterfall", "nature"),
        soundAsset("droplets", "Droplets", "nature"),
        soundAsset("campfire", "Campfire", "nature"),
        soundAsset("wind", "Wind", "nature"),
        soundAsset("howling-wind", "Howling Wind", "nature"),
        soundAsset("wind-in-trees", "Wind in Trees", "nature"),
        soundAsset("jungle", "Jungle", "nature"),
        soundAsset("walk-on-leaves", "Walk on Leaves", "nature"),
        // Animals (9)
        soundAsset("birds", "Birds", "animals"),
        soundAsset("crickets", "Crickets", "animals"),
        soundAsset("owl", "Owl", "animals"),
        soundAsset("seagulls", "Seagulls", "animals"),
        soundAsset("whale", "Whale", "animals"),
        soundAsset("cat-purring", "Cat Purring", "animals"),
        soundAsset("beehive", "Beehive", "animals"),
        soundAsset("horse-gallop", "Horse Gallop", "animals"),
        soundAsset("frogs", "Frog", "animals", isNearMatch = true),
        // Places (9)
        soundAsset("airport", "Airport", "places"),
        soundAsset("underwater", "Underwater", "places"),
        soundAsset("laboratory", "Laboratory", "places"),
        soundAsset("office", "Office", "places"),
        soundAsset("restaurant", "Restaurant", "places"),
        soundAsset("library", "Library", "places"),
        soundAsset("subway-station", "Subway Station", "places"),
        soundAsset("cafe", "Café", "places"),
        soundAsset("village-at-night", "Night Village", "places", isNearMatch = true),
        // Transport (6)
        soundAsset("train", "Train", "transport"),
        soundAsset("inside-a-train", "Inside a Train", "transport"),
        soundAsset("airplane", "Airplane", "transport"),
        soundAsset("sailboat", "Sailboat", "transport"),
        soundAsset("rowing-boat", "Rowing Boat", "transport"),
        soundAsset("submarine", "Submarine", "transport"),
        // Things (7)
        soundAsset("keyboard", "Keyboard", "things"),
        soundAsset("typewriter", "Typewriter", "things"),
        soundAsset("paper", "Paper", "things"),
        soundAsset("clock", "Clock", "things"),
        soundAsset("ceiling-fan", "Ceiling Fan", "things"),
        soundAsset("boiling-water", "Boiling Water", "things"),
        soundAsset("vinyl-crackle", "Vinyl Effect", "things", isNearMatch = true),
        // City / Urban (5)
        soundAsset("busy-street", "Busy Street", "urban"),
        soundAsset("traffic", "Traffic", "urban"),
        soundAsset("highway", "Highway", "urban"),
        soundAsset("road", "Road", "urban"),
        soundAsset("crowd", "Crowd", "urban"),
        // Noise (6)
        soundAsset("brown-noise", "Brown Noise", "noise", brief = "deep and warm"),
        soundAsset("pink-noise", "Pink Noise", "noise", brief = "soft, like rainfall"),
        soundAsset("white-noise", "White Noise", "noise", brief = "bright, blocks voices"),
        soundAsset("binaural-alpha", "Binaural Alpha", "noise", brief = "10 Hz, calm. headphones"),
        soundAsset("binaural-beta", "Binaural Beta", "noise", brief = "15 Hz, alert. headphones"),
        soundAsset("binaural-gamma", "Binaural Gamma", "noise", brief = "40 Hz, sharp. headphones"),
    )

    private fun soundAsset(
        id: String,
        displayName: String,
        category: String,
        brief: String? = null,
        isNearMatch: Boolean = false,
    ): SoundAssetEntity = SoundAssetEntity(
        id = id,
        displayName = displayName,
        category = category,
        brief = brief,
        originalSource = "Moodist",
        originalCreator = null,
        sourceUrl = "",
        licenseName = "",
        attributionRequired = false,
        commercialUsePermitted = false,
        redistributionPermitted = false,
        verificationStatus = "pending_verification",
        isNearMatch = isNearMatch,
    )

    fun defaultSafetyModeState(): SafetyModeState = SafetyModeState(
        on = false,
        until = null,
        apps = DEFAULT_SAFETY_APPS,
    )

    fun defaultHonestyReminderState(): HonestyReminderState = HonestyReminderState(
        on = false,
        frequency = HONESTY_DEFAULT_FREQUENCY,
        apps = DEFAULT_HONESTY_APPS,
        day = null,
        count = 0,
        lastShown = emptyMap(),
        seconds = HONESTY_DEFAULT_SECONDS,
        after = HONESTY_DEFAULT_AFTER,
        text = "",
        opens = emptyMap(),
        pauses = 0,
        pausedMs = 0L,
    )

    fun defaultPanicModeState(): PanicModeState = PanicModeState(
        calmSeconds = PANIC_CALM_SECONDS,
        blockMinutes = PANIC_BLOCK_MINUTES,
        lastAt = null,
    )

    fun defaultLockPhoneState(): LockPhoneState = LockPhoneState(
        on = false,
        until = null,
        apps = emptyList(),
        startedAt = null,
    )

    fun defaultReelsShortsToggles(): ReelsShortsToggles = ReelsShortsToggles()

    fun defaultClockStyleState(): ClockStyleState = ClockStyleState(
        clock = CLOCK_STYLE_CLOCK,
        timer = CLOCK_STYLE_TIMER,
        stopwatch = CLOCK_STYLE_STOPWATCH,
    )

    fun defaultDashboardGreetingState(): DashboardGreetingState = DashboardGreetingState(
        line = "",
        name = "",
    )

    fun defaultHubLayoutState(): HubLayoutState = HubLayoutState(
        order = HUB_PRESET_ORDER,
        main = HUB_PRESET_MAIN,
    )

    fun defaultAppPreferencesEntity(): AppPreferencesEntity = AppPreferencesEntity(
        id = 1,
        theme = THEME,
        language = LANGUAGE,
        splashAnimationEnabled = SPLASH_ANIMATION_ENABLED,
        firstBootDone = FIRST_BOOT_DONE,
        setupStep = SETUP_STEP,
        setupCompleted = SETUP_COMPLETED,
        batteryOptimizationAcknowledged = BATTERY_OPTIMIZATION_ACKNOWLEDGED,
        protectionEnabled = PROTECTION_ENABLED,
        dnsTamperFlag = DNS_TAMPER_FLAG,
        pinHash = PIN_HASH,
        fingerprintUnlockEnabled = FINGERPRINT_UNLOCK_ENABLED,
        pinRetryCount = PIN_RETRY_COUNT,
        pinLockoutUntil = PIN_LOCKOUT_UNTIL,
        uninstallProtectionEnabled = UNINSTALL_PROTECTION_ENABLED,
        commitmentModeEnabled = COMMITMENT_MODE_ENABLED,
        lowRamModeEnabled = LOW_RAM_MODE_ENABLED,
        strictFocusDefault = STRICT_FOCUS_DEFAULT,
        keepMeOutJson = json.encodeToString(emptyList<KeepMeOutEntry>()),
        safetyModeJson = json.encodeToString(defaultSafetyModeState()),
        honestyReminderJson = json.encodeToString(defaultHonestyReminderState()),
        panicModeJson = json.encodeToString(defaultPanicModeState()),
        strictBypassDay = null,
        lockphoneJson = json.encodeToString(defaultLockPhoneState()),
        lockKeyDay = null,
        hubJson = null,
        nsfwDetectionMode = NSFW_DETECTION_MODE,
        nsfwScanFrequency = NSFW_SCAN_FREQUENCY,
        nsfwDetectionEnabled = NSFW_DETECTION_ENABLED,
        nsfwBrowserScanEnabled = NSFW_BROWSER_SCAN_ENABLED,
        nsfwScanTargetApps = json.encodeToString(DEFAULT_NSFW_SCAN_TARGETS),
        websiteBlockerRedirectUrl = WEBSITE_BLOCKER_REDIRECT_URL,
        reelsShortsToggles = json.encodeToString(defaultReelsShortsToggles()),
        scrollDelayEnabled = SCROLL_DELAY_ENABLED,
        scrollDelayThreshold = SCROLL_DELAY_THRESHOLD,
        scrollDelayMinDurationSeconds = SCROLL_DELAY_MIN_DURATION_SECONDS,
        silenceDuringFocusSessionEnabled = SILENCE_DURING_FOCUS_SESSION_ENABLED,
        focusHarborNotifSoundFocusSession = NOTIF_SOUND_DEFAULT,
        focusHarborNotifVibrateFocusSession = NOTIF_VIBRATE_DEFAULT,
        focusHarborNotifSoundStudyComplete = NOTIF_SOUND_DEFAULT,
        focusHarborNotifVibrateStudyComplete = NOTIF_VIBRATE_DEFAULT,
        focusHarborNotifSoundTimerComplete = NOTIF_SOUND_DEFAULT,
        focusHarborNotifVibrateTimerComplete = NOTIF_VIBRATE_DEFAULT,
        clockStyleJson = json.encodeToString(defaultClockStyleState()),
        dailyPauseAllowanceMinutes = DAILY_PAUSE_ALLOWANCE_MINUTES,
        emergencyAllowanceResetTime = EMERGENCY_ALLOWANCE_RESET_TIME,
        dashboardCardOrder = DASHBOARD_CARD_ORDER,
        dashboardTopCard = DASHBOARD_TOP_CARD,
        dashboardGreetingJson = json.encodeToString(defaultDashboardGreetingState()),
        pomodoroFocusMinutes = POMODORO_FOCUS_MINUTES,
        pomodoroShortBreakMinutes = POMODORO_SHORT_BREAK_MINUTES,
        pomodoroLongBreakMinutes = POMODORO_LONG_BREAK_MINUTES,
        pomodoroLongBreakEvery = POMODORO_LONG_BREAK_EVERY,
        studyAllowedAppsJson = json.encodeToString(DEFAULT_STUDY_ALLOWED_APPS),
        waveMasterVolume = WAVE_MASTER_VOLUME,
        waveLovedJson = json.encodeToString(WAVE_LOVED_IDS),
        waveShuffle = WAVE_SHUFFLE,
        waveCrossfade = WAVE_CROSSFADE,
        myAudioVolume = MY_AUDIO_VOLUME,
        quranReciter = QURAN_RECITER,
        quranSource = QURAN_SOURCE,
        calmSpaceThoughtLabelingEnabled = CALM_THOUGHT_LABELING_ENABLED,
        calmSpaceWorryTimeEnabled = CALM_WORRY_TIME_ENABLED,
        worryTime = WORRY_TIME,
        worryDurationMinutes = WORRY_DURATION_MINUTES,
        worryReminderEnabled = WORRY_REMINDER_ENABLED,
    )
}

@Serializable
data class KeepMeOutEntry(
    val id: String,
    val appPackage: String,
    val startedAt: Long,
    val until: Long,
    val source: String = "keep_me_out",
)

@Serializable
data class SafetyModeState(
    val on: Boolean = false,
    val until: Long? = null,
    val apps: List<String> = PrototypeDefaults.DEFAULT_SAFETY_APPS,
)

@Serializable
data class HonestyReminderState(
    val on: Boolean = false,
    val frequency: String = "always",
    val apps: List<String> = PrototypeDefaults.DEFAULT_HONESTY_APPS,
    val day: String? = null,
    val count: Int = 0,
    val lastShown: Map<String, Long> = emptyMap(),
    val seconds: Int = 5,
    val after: String = "question",
    val text: String = "",
    val opens: Map<String, Int> = emptyMap(),
    val pauses: Int = 0,
    val pausedMs: Long = 0L,
)

@Serializable
data class PanicModeState(
    val calmSeconds: Int = 60,
    val blockMinutes: Int = 10,
    val lastAt: Long? = null,
)

@Serializable
data class LockPhoneState(
    val on: Boolean = false,
    val until: Long? = null,
    val apps: List<String> = emptyList(),
    val startedAt: Long? = null,
)

@Serializable
data class HubLayoutState(
    val order: List<String> = PrototypeDefaults.HUB_PRESET_ORDER,
    val main: List<String> = PrototypeDefaults.HUB_PRESET_MAIN,
)

@Serializable
data class ReelsShortsToggles(
    val ig_reels: Boolean = true,
    val yt_shorts: Boolean = true,
    val fb_short: Boolean = true,
    val fb_full: Boolean = false,
    val fbl_short: Boolean = true,
    val fbl_full: Boolean = false,
    val tiktok_full: Boolean = true,
    val ig_stories: Boolean = false,
    val fb_stories: Boolean = false,
    val yt_comments: Boolean = false,
)

@Serializable
data class ClockStyleState(
    val clock: String = "digital",
    val timer: String = "ring",
    val stopwatch: String = "digital",
)

@Serializable
data class DashboardGreetingState(
    val line: String = "",
    val name: String = "",
)

data class DefaultSubjectSpec(
    val id: String,
    val name: String,
    val color: String,
)

data class DefaultTodoSpec(
    val id: String,
    val title: String,
    val isCompleted: Boolean,
)

data class DefaultFocusProfileSpec(
    val id: String,
    val name: String,
    val template: String,
    val startTime: String,
    val endTime: String,
    val activeDays: List<Int>,
)
