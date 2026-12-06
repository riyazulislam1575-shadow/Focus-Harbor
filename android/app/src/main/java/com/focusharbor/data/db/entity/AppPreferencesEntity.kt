package com.focusharbor.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_preferences")
data class AppPreferencesEntity(
    @PrimaryKey
    val id: Int = 1,

    // Appearance, language, boot
    val theme: String = "light",
    val language: String = "en",
    val splashAnimationEnabled: Boolean = true,
    val firstBootDone: Boolean = false,

    // Setup and protection
    val setupStep: Int = 1,
    val setupCompleted: Boolean = false,
    val batteryOptimizationAcknowledged: Boolean = false,
    val protectionEnabled: Boolean = false,
    val dnsTamperFlag: String? = null,

    // Self-Lock PIN
    val pinHash: String? = null,
    val fingerprintUnlockEnabled: Boolean = true,
    val pinRetryCount: Int = 0,
    val pinLockoutUntil: Long? = null,

    // Commitment / device
    val uninstallProtectionEnabled: Boolean = false,
    val commitmentModeEnabled: Boolean = false,
    val lowRamModeEnabled: Boolean = false,

    // Focus tools (02_AppFlow.md §3, defaults from prototype/parts/core.js DEFAULTS)
    val strictFocusDefault: Boolean = false,
    val keepMeOutJson: String = "[]",
    val safetyModeJson: String = """{"on":false,"until":null,"apps":["instagram","facebook","fblite","youtube","tiktok","x","reddit","linkedin","snapchat"]}""",
    val honestyReminderJson: String = """{"on":false,"frequency":"always","apps":["instagram","facebook","youtube","tiktok","x","reddit"],"day":null,"count":0,"lastShown":{},"seconds":5,"after":"question","text":"","opens":{},"pauses":0,"pausedMs":0}""",
    val panicModeJson: String = """{"calmSeconds":60,"blockMinutes":10,"lastAt":null}""",
    val strictBypassDay: String? = null,
    val lockphoneJson: String? = """{"on":false,"until":null,"apps":[],"startedAt":null}""",
    val lockKeyDay: String? = null,
    val hubJson: String? = null,

    // Blocking features
    val nsfwDetectionMode: String = "blur",
    val nsfwScanFrequency: String = "balanced",
    val nsfwDetectionEnabled: Boolean = true,
    val nsfwBrowserScanEnabled: Boolean = true,
    val nsfwScanTargetApps: String = """["facebook","instagram","youtube"]""",
    val websiteBlockerRedirectUrl: String = "https://www.hadithbd.com/",
    val reelsShortsToggles: String = """{"ig_reels":true,"yt_shorts":true,"fb_short":true,"fb_full":false,"fbl_short":true,"fbl_full":false,"tiktok_full":true,"ig_stories":false,"fb_stories":false,"yt_comments":false}""",
    val scrollDelayEnabled: Boolean = false,
    val scrollDelayThreshold: Int = 3,
    val scrollDelayMinDurationSeconds: Int = 15,

    // Notifications (Epic L)
    val silenceDuringFocusSessionEnabled: Boolean = true,
    val focusHarborNotifSoundFocusSession: Boolean = true,
    val focusHarborNotifVibrateFocusSession: Boolean = true,
    val focusHarborNotifSoundStudyComplete: Boolean = true,
    val focusHarborNotifVibrateStudyComplete: Boolean = true,
    val focusHarborNotifSoundTimerComplete: Boolean = true,
    val focusHarborNotifVibrateTimerComplete: Boolean = true,

    // Clock
    val clockStyleJson: String = """{"clock":"digital","timer":"ring","stopwatch":"digital"}""",

    // Pause & Emergency Allowance
    val dailyPauseAllowanceMinutes: Int = 30,
    val emergencyAllowanceResetTime: String = "00:00",

    // Dashboard / Home
    val dashboardCardOrder: String = "schedule,reels,clock,appblocker,calm,tutorial",
    val dashboardTopCard: String = "hero",
    val dashboardGreetingJson: String = """{"line":"","name":""}""",

    // Study settings
    val pomodoroFocusMinutes: Int = 25,
    val pomodoroShortBreakMinutes: Int = 5,
    val pomodoroLongBreakMinutes: Int = 15,
    val pomodoroLongBreakEvery: Int = 4,
    val studyAllowedAppsJson: String = """["calculator","notion"]""",

    // Wave preferences
    val waveMasterVolume: Int = 80,
    val waveLovedJson: String = "[]",
    val waveShuffle: Boolean = false,
    val waveCrossfade: Boolean = true,
    val myAudioVolume: Int = 80,
    val quranReciter: String = "alafasy",
    val quranSource: String = "stream",

    // Calm Space settings
    val calmSpaceThoughtLabelingEnabled: Boolean = true,
    val calmSpaceWorryTimeEnabled: Boolean = true,
    val worryTime: String = "18:00",
    val worryDurationMinutes: Int = 15,
    val worryReminderEnabled: Boolean = true,
)
