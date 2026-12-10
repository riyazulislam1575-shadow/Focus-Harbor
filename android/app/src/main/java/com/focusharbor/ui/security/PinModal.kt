package com.focusharbor.ui.security

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.focusharbor.R
import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.security.PinLockedOutException
import com.focusharbor.security.PinLockoutPolicy
import com.focusharbor.security.PinManager
import com.focusharbor.security.PinModalUnlockPolicy
import com.focusharbor.security.PinNotSetException
import com.focusharbor.ui.theme.FocusHarborTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PinModal(
    title: String = stringResource(R.string.protection_gate_prompt),
    subtitle: String = "",
    retryCount: Int,
    lockoutUntilMs: Long?,
    fingerprintEnabled: Boolean,
    unlockFirstMethod: String = PrototypeDefaults.PIN_UNLOCK_FIRST_METHOD,
    allowBiometric: Boolean = true,
    testBiometricAvailabilityOverride: Boolean? = null,
    onDismiss: () -> Unit,
    onPinSuccess: () -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    onBiometricSuccess: suspend () -> Unit = {},
    onRecoveryRequested: () -> Unit,
) {
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var autoLaunchAttempted by rememberSaveable { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = FocusHarborTheme.colors

    LaunchedEffect(lockoutUntilMs) {
        nowMs = System.currentTimeMillis()
        if (lockoutUntilMs != null && PinLockoutPolicy.isLockedOut(lockoutUntilMs, nowMs)) {
            errorMessage = null
        }
        while (lockoutUntilMs != null && PinLockoutPolicy.isLockedOut(lockoutUntilMs, nowMs)) {
            delay(500L)
            nowMs = System.currentTimeMillis()
        }
        nowMs = System.currentTimeMillis()
    }

    val remainingMs = PinLockoutPolicy.remainingLockoutMs(lockoutUntilMs, nowMs)
    val isLocked = remainingMs > 0L
    val lockoutSec = PinLockoutPolicy.remainingLockoutSeconds(lockoutUntilMs, nowMs)
    val recoveryOffered = PinLockoutPolicy.isRecoveryOffered(retryCount)

    val incorrectPinText = stringResource(R.string.pin_modal_incorrect)
    val forgotPinText = stringResource(R.string.pin_modal_forgot_pin)
    val cancelText = stringResource(R.string.pin_modal_cancel)
    val biometricBtnText = stringResource(R.string.fingerprint_btn)

    val biometricHardwareAvailable = remember(context, testBiometricAvailabilityOverride) {
        testBiometricAvailabilityOverride ?: run {
            val biometricManager = BiometricManager.from(context)
            biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK,
            ) == BiometricManager.BIOMETRIC_SUCCESS
        }
    }
    val biometricAllowedByFlow = fingerprintEnabled && allowBiometric
    val canUseBiometric = PinModalUnlockPolicy.canLaunchBiometric(
        biometricEnabled = biometricAllowedByFlow,
        canUseBiometricHardware = biometricHardwareAvailable,
        isLockedOut = isLocked,
    )
    val showBiometricButton = biometricAllowedByFlow && biometricHardwareAvailable

    fun launchBiometricPrompt() {
        if (isLocked || isSubmitting || !canUseBiometric) return
        val activity = context.findFragmentActivity() ?: return
        val executor = ContextCompat.getMainExecutor(context)
        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    scope.launch {
                        isSubmitting = true
                        try {
                            onBiometricSuccess()
                            isSubmitting = false
                            onPinSuccess()
                        } catch (_: PinLockedOutException) {
                            isSubmitting = false
                        }
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    // Cancel, error, or lockout stays smoothly on the PIN keypad inside this dialog.
                }

                override fun onAuthenticationFailed() {
                    // System keeps prompt open until max tries or user cancel; no retry counter change.
                }
            },
        )
        val promptBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title.ifBlank { biometricBtnText })
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK,
            )
            .setNegativeButtonText(cancelText)
        if (subtitle.isNotBlank()) {
            promptBuilder.setSubtitle(subtitle)
        }
        biometricPrompt.authenticate(promptBuilder.build())
    }

    LaunchedEffect(unlockFirstMethod, fingerprintEnabled, allowBiometric, biometricHardwareAvailable, isLocked) {
        if (!autoLaunchAttempted &&
            PinModalUnlockPolicy.shouldAutoLaunchBiometric(
                firstMethod = unlockFirstMethod,
                biometricEnabled = fingerprintEnabled && allowBiometric,
                canUseBiometricHardware = biometricHardwareAvailable,
                isLockedOut = isLocked,
            )
        ) {
            autoLaunchAttempted = true
            launchBiometricPrompt()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .testTag("pin_modal_container"),
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(
                            constraints.copy(minWidth = 0, minHeight = 0),
                        )
                        val maxTop = (constraints.maxHeight - placeable.height).coerceAtLeast(0)
                        val centeredTop = maxTop / 2
                        val shiftedTop = (centeredTop + 24.dp.roundToPx()).coerceIn(0, maxTop)
                        val centeredX = ((constraints.maxWidth - placeable.width) / 2).coerceAtLeast(0)
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.placeRelative(x = centeredX, y = shiftedTop)
                        }
                    }
                    .testTag("pin_modal_card"),
                shape = RoundedCornerShape(24.dp),
                color = colors.surface,
                tonalElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.forestText,
                        textAlign = TextAlign.Center,
                    )

                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryText,
                            textAlign = TextAlign.Center,
                        )
                    }

                    // 5-digit dot indicators
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(PinManager.PIN_LENGTH) { index ->
                            val filled = index < enteredPin.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (filled) colors.primarySage else colors.glassBorder,
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (filled) {
                                            colors.primarySage
                                        } else {
                                            colors.secondaryText.copy(alpha = 0.5f)
                                        },
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }

                    if (isLocked) {
                        Text(
                            text = stringResource(R.string.pin_modal_locked_countdown, lockoutSec),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                            textAlign = TextAlign.Center,
                        )
                    } else if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                            textAlign = TextAlign.Center,
                        )
                    }

                    // Number keypad (3x4 grid)
                    val keys = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("C", "0", "⌫"),
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        keys.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                row.forEach { key ->
                                    KeypadButton(
                                        key = key,
                                        enabled = !isLocked && !isSubmitting,
                                        onClick = {
                                            errorMessage = null
                                            when (key) {
                                                "C" -> enteredPin = ""
                                                "⌫" -> {
                                                    if (enteredPin.isNotEmpty()) {
                                                        enteredPin = enteredPin.dropLast(1)
                                                    }
                                                }
                                                else -> {
                                                    if (enteredPin.length < PinManager.PIN_LENGTH) {
                                                        val next = enteredPin + key
                                                        enteredPin = next
                                                        if (next.length == PinManager.PIN_LENGTH) {
                                                            isSubmitting = true
                                                            scope.launch {
                                                                try {
                                                                    val success = onVerifyPin(next)
                                                                    isSubmitting = false
                                                                    if (success) {
                                                                        onPinSuccess()
                                                                    } else {
                                                                        enteredPin = ""
                                                                        errorMessage = incorrectPinText
                                                                    }
                                                                } catch (_: PinLockedOutException) {
                                                                    isSubmitting = false
                                                                    enteredPin = ""
                                                                } catch (_: PinNotSetException) {
                                                                    isSubmitting = false
                                                                    enteredPin = ""
                                                                    onDismiss()
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (showBiometricButton || recoveryOffered) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showBiometricButton) {
                                TextButton(
                                    onClick = { launchBiometricPrompt() },
                                    enabled = canUseBiometric && !isSubmitting,
                                    modifier = Modifier.testTag("pin_modal_biometric_btn"),
                                ) {
                                    Text(
                                        text = biometricBtnText,
                                        color = if (canUseBiometric && !isSubmitting) {
                                            colors.forestText
                                        } else {
                                            colors.secondaryText.copy(alpha = 0.5f)
                                        },
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(1.dp))
                            }

                            if (recoveryOffered) {
                                TextButton(
                                    onClick = onRecoveryRequested,
                                    enabled = !isLocked && !isSubmitting,
                                    modifier = Modifier.testTag("pin_modal_forgot_btn"),
                                ) {
                                    Text(
                                        text = forgotPinText,
                                        color = if (!isLocked && !isSubmitting) {
                                            colors.error
                                        } else {
                                            colors.secondaryText.copy(alpha = 0.5f)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("pin_modal_cancel_btn"),
                    ) {
                        Text(text = cancelText, color = colors.secondaryText)
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadButton(
    key: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("pin_modal_key_$key"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = key,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
            ),
            color = if (enabled) colors.forestText else colors.secondaryText.copy(alpha = 0.4f),
        )
    }
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}
