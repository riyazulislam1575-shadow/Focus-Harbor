package com.focusharbor.service.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.focusharbor.R
import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.ui.theme.FocusHarborTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Owns WindowManager enforcement overlays rendered from [FocusAccessibilityService]:
 * - Non-blocking floating pre-limit warning banner (auto-dismissed after 4s or on tap).
 * - Full-screen Block Card overlay (App Blocker / Focus Profile / Reels & Shorts / YouTube Comments).
 * - Non-dismissible 10-second Hard Lock countdown overlay backed by [AttemptCounter.hardLockRemainingSeconds].
 *
 * Uses [WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY] when overlay permission is granted and
 * falls back to [WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY] on the accessibility token.
 */
class FocusEnforcementOverlayController(
    private val service: AccessibilityService,
    private val mainScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) {
    private val windowManager: WindowManager? = runCatching {
        service.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    }.getOrNull()

    private var themeModeState by mutableStateOf(PrototypeDefaults.THEME_LIGHT)
    private var languageState by mutableStateOf(PrototypeDefaults.LANGUAGE_EN)
    private var warningState by mutableStateOf<RuntimeEnforcementAction.ShowWarningBanner?>(null)
    private var blockingState by mutableStateOf<RuntimeEnforcementAction?>(null)

    private var warningContainer: FrameLayout? = null
    private var warningLifecycleOwner: OverlayLifecycleOwner? = null
    private var warningDismissJob: Job? = null

    private var blockingContainer: FrameLayout? = null
    private var blockingLifecycleOwner: OverlayLifecycleOwner? = null
    private var hardLockTickJob: Job? = null

    private var currentGotItHandler: ((RuntimeEnforcementAction) -> Unit)? = null
    private var currentBypassHandler: ((AllowanceHandoffPayload) -> Unit)? = null

    fun updateThemeAndLanguage(themeMode: String, language: String) {
        mainScope.launch {
            themeModeState = themeMode
            languageState = language
        }
    }

    fun isFullScreenOverlayVisible(): Boolean = blockingState != null

    fun isHardLockOverlayVisible(): Boolean = blockingState is RuntimeEnforcementAction.ShowHardLock

    fun isBlockingOverlayVisibleFor(packageName: String): Boolean = when (val current = blockingState) {
        is RuntimeEnforcementAction.ShowAppBlockCard -> current.packageName == packageName
        is RuntimeEnforcementAction.ShowReelsBlockCard -> current.packageName == packageName
        is RuntimeEnforcementAction.ShowHardLock -> true
        else -> false
    }

    fun showWarning(action: RuntimeEnforcementAction.ShowWarningBanner) {
        mainScope.launch {
            if (blockingState != null) return@launch
            warningDismissJob?.cancel()
            warningState = action
            ensureWarningWindowAttached()
            warningDismissJob = mainScope.launch {
                delay(WARNING_AUTO_DISMISS_MS)
                dismissWarningInternal()
            }
        }
    }

    fun showBlockCard(
        action: RuntimeEnforcementAction,
        onGotIt: (RuntimeEnforcementAction) -> Unit,
        onBypassPin: (AllowanceHandoffPayload) -> Unit,
    ) {
        mainScope.launch {
            if (isHardLockOverlayVisible()) return@launch
            dismissWarningInternal()
            hardLockTickJob?.cancel()
            hardLockTickJob = null
            currentGotItHandler = onGotIt
            currentBypassHandler = onBypassPin
            blockingState = action
            ensureBlockingWindowAttached()
        }
    }

    fun showHardLock(
        initialAction: RuntimeEnforcementAction.ShowHardLock,
        remainingSecondsProvider: () -> Int,
        canContinueHardLock: () -> Boolean,
        onHardLockExpired: () -> Unit,
    ) {
        mainScope.launch {
            dismissWarningInternal()
            currentGotItHandler = null
            currentBypassHandler = null
            blockingState = initialAction
            ensureBlockingWindowAttached()

            if (hardLockTickJob?.isActive == true) {
                return@launch
            }
            hardLockTickJob = mainScope.launch {
                while (isActive) {
                    if (!canContinueHardLock()) {
                        dismissBlockingInternal()
                        break
                    }
                    val remaining = remainingSecondsProvider()
                    if (remaining <= 0) {
                        dismissBlockingInternal()
                        onHardLockExpired()
                        runCatching {
                            Toast.makeText(
                                service,
                                service.getString(R.string.enforce_hardlock_finished_toast),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                        break
                    }
                    val current = blockingState as? RuntimeEnforcementAction.ShowHardLock ?: initialAction
                    if (current.remainingSeconds != remaining) {
                        blockingState = current.copy(remainingSeconds = remaining)
                    }
                    delay(HARD_LOCK_POLL_INTERVAL_MS)
                }
                hardLockTickJob = null
            }
        }
    }

    fun dismissWarning() {
        mainScope.launch {
            dismissWarningInternal()
        }
    }

    fun dismissBlockingOverlay() {
        mainScope.launch {
            dismissBlockingInternal()
        }
    }

    fun clearAll() {
        mainScope.launch {
            dismissWarningInternal()
            dismissBlockingInternal()
        }
    }

    private fun dismissWarningInternal() {
        warningDismissJob?.cancel()
        warningDismissJob = null
        warningState = null
        warningContainer?.let { container ->
            runCatching { windowManager?.removeViewImmediate(container) }
        }
        warningLifecycleOwner?.destroy()
        warningLifecycleOwner = null
        warningContainer = null
    }

    private fun dismissBlockingInternal() {
        hardLockTickJob?.cancel()
        hardLockTickJob = null
        currentGotItHandler = null
        currentBypassHandler = null
        blockingState = null
        blockingContainer?.let { container ->
            runCatching { windowManager?.removeViewImmediate(container) }
        }
        blockingLifecycleOwner?.destroy()
        blockingLifecycleOwner = null
        blockingContainer = null
    }

    private fun ensureWarningWindowAttached() {
        val wm = windowManager ?: return
        if (warningContainer != null) return

        val owner = OverlayLifecycleOwner().apply { createAndResume() }
        val composeView = ComposeView(service).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val activeWarning = warningState
                if (activeWarning != null) {
                    FocusHarborTheme(
                        themeMode = themeModeState,
                        language = languageState,
                    ) {
                        EnforcementWarningBannerOverlay(
                            action = activeWarning,
                            onDismiss = { dismissWarningInternal() },
                        )
                    }
                }
            }
        }
        val container = FrameLayout(service).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            addView(composeView)
        }

        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (addOverlayViewWithFallback(wm, container, WindowManager.LayoutParams.WRAP_CONTENT, flags, Gravity.TOP or Gravity.CENTER_HORIZONTAL)) {
            warningContainer = container
            warningLifecycleOwner = owner
        } else {
            owner.destroy()
        }
    }

    private fun ensureBlockingWindowAttached() {
        val wm = windowManager ?: return
        if (blockingContainer != null) return

        val owner = OverlayLifecycleOwner().apply { createAndResume() }
        val composeView = ComposeView(service).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val currentAction = blockingState
                if (currentAction != null) {
                    FocusHarborTheme(
                        themeMode = themeModeState,
                        language = languageState,
                    ) {
                        when (currentAction) {
                            is RuntimeEnforcementAction.ShowHardLock ->
                                EnforcementHardLockOverlay(action = currentAction)
                            is RuntimeEnforcementAction.ShowAppBlockCard,
                            is RuntimeEnforcementAction.ShowReelsBlockCard ->
                                EnforcementBlockCardOverlay(
                                    action = currentAction,
                                    onGotIt = {
                                        val handler = currentGotItHandler
                                        dismissBlockingInternal()
                                        handler?.invoke(currentAction)
                                    },
                                    onUnlockOrBypassPin = { payload ->
                                        val handler = currentBypassHandler
                                        dismissBlockingInternal()
                                        handler?.invoke(payload)
                                    },
                                )
                            else -> Unit
                        }
                    }
                }
            }
        }
        val container = object : FrameLayout(service) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
                    val active = blockingState
                    if (active is RuntimeEnforcementAction.ShowHardLock) {
                        return true
                    }
                    if (active != null) {
                        if (event.action == KeyEvent.ACTION_UP) {
                            val handler = currentGotItHandler
                            dismissBlockingInternal()
                            handler?.invoke(active)
                        }
                        return true
                    }
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            isFocusableInTouchMode = true
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            addView(composeView)
            requestFocus()
        }

        val flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (addOverlayViewWithFallback(wm, container, WindowManager.LayoutParams.MATCH_PARENT, flags, Gravity.CENTER)) {
            blockingContainer = container
            blockingLifecycleOwner = owner
        } else {
            owner.destroy()
        }
    }

    private fun addOverlayViewWithFallback(
        wm: WindowManager,
        view: FrameLayout,
        height: Int,
        flags: Int,
        gravity: Int,
    ): Boolean {
        val preferredType = if (Settings.canDrawOverlays(service)) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            height,
            preferredType,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            this.gravity = gravity
        }
        if (runCatching { wm.addView(view, params) }.isSuccess) {
            return true
        }
        if (preferredType != WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY) {
            params.type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            return runCatching { wm.addView(view, params) }.isSuccess
        }
        return false
    }

    private class OverlayLifecycleOwner :
        androidx.lifecycle.LifecycleOwner,
        ViewModelStoreOwner,
        SavedStateRegistryOwner {

        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        override val viewModelStore = ViewModelStore()

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry

        fun createAndResume() {
            savedStateController.performAttach()
            savedStateController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun destroy() {
            runCatching {
                if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
                }
                if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
                }
                if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
                    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
                }
            }
            viewModelStore.clear()
        }
    }

    companion object {
        private const val WARNING_AUTO_DISMISS_MS = 4_000L
        private const val HARD_LOCK_POLL_INTERVAL_MS = 250L
    }
}
