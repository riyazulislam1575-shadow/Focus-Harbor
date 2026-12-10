package com.focusharbor.ui.security

import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.focusharbor.R
import com.focusharbor.security.PinManager
import com.focusharbor.security.RecoveryAuthStrategy
import com.focusharbor.security.RecoveryPolicy
import com.focusharbor.ui.theme.FocusHarborTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Recovery Flow and Set New PIN Screen (`02_AppFlow.md` §16b, §16c, `04_TRD.md` rule 5):
 * - Recovery via BiometricPrompt (device credential / strong biometric) or typed RECOVERY fallback if insecure device.
 * - Set New PIN: 2 steps, no auto-advance or auto-submit, no FLAG_SECURE, back disabled, string resources used exclusively.
 */
@Composable
fun RecoveryOrSetPinFlow(
    needsRecovery: Boolean,
    onPinSaved: () -> Unit,
    onSavePin: suspend (String) -> Result<Unit>,
    onCancelRecovery: () -> Unit,
) {
    var inRecovery by remember { mutableStateOf(needsRecovery) }
    var recoveryError by remember { mutableStateOf<String?>(null) }
    var typedRecoveryInput by remember { mutableStateOf("") }
    var showTypedFallback by remember { mutableStateOf(false) }
    var errorClearJob by remember { mutableStateOf<Job?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = FocusHarborTheme.colors

    val recoveryTitleText = stringResource(R.string.recovery_title)
    val recoverySubtitleText = stringResource(R.string.recovery_subtitle)
    val tryAgainText = stringResource(R.string.recovery_btn_try_again)
    val fallbackPromptText = stringResource(R.string.recovery_fallback_prompt)
    val fallbackNoteText = stringResource(R.string.recovery_fallback_note)
    val invalidRecoveryText = stringResource(R.string.recovery_invalid_text)
    val cancelText = stringResource(R.string.pin_modal_cancel)
    val recoverBtnText = stringResource(R.string.pin_recovery_recover_btn)

    fun launchDeviceAuth() {
        val keyguardManager = context.getSystemService(KeyguardManager::class.java)
        val isDeviceSecure = keyguardManager?.isDeviceSecure == true
        val biometricManager = BiometricManager.from(context)
        val hasSupportedBiometric = biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK,
        ) == BiometricManager.BIOMETRIC_SUCCESS
        val canAuthStrongOrCredential = biometricManager.canAuthenticate(
            BiometricManager.Authenticators.DEVICE_CREDENTIAL or
                BiometricManager.Authenticators.BIOMETRIC_STRONG,
        ) == BiometricManager.BIOMETRIC_SUCCESS

        val strategy = RecoveryPolicy.resolveAuthStrategy(
            isDeviceSecure = isDeviceSecure,
            hasSupportedBiometric = hasSupportedBiometric,
        )
        if (strategy == RecoveryAuthStrategy.TYPED_RECOVERY) {
            showTypedFallback = true
            return
        }

        val effectiveStrategy = when {
            strategy == RecoveryAuthStrategy.DEVICE_CREDENTIAL_AND_BIOMETRIC && canAuthStrongOrCredential ->
                RecoveryAuthStrategy.DEVICE_CREDENTIAL_AND_BIOMETRIC
            hasSupportedBiometric -> RecoveryAuthStrategy.BIOMETRIC_ONLY
            isDeviceSecure -> RecoveryAuthStrategy.DEVICE_CREDENTIAL_AND_BIOMETRIC
            else -> RecoveryAuthStrategy.TYPED_RECOVERY
        }
        if (effectiveStrategy == RecoveryAuthStrategy.TYPED_RECOVERY) {
            showTypedFallback = true
            return
        }
        showTypedFallback = false

        val activity = context.findFragmentActivity() ?: return
        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    inRecovery = false
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val isCancel = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    if (isCancel) {
                        return
                    }
                    errorClearJob?.cancel()
                    errorClearJob = scope.launch {
                        recoveryError = errString.toString()
                        delay(RecoveryPolicy.ERROR_DISPLAY_DURATION_MS)
                        recoveryError = null
                    }
                }

                override fun onAuthenticationFailed() {
                    // Android keeps the prompt open on individual failures.
                }
            },
        )
        val promptBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(recoveryTitleText)
            .setSubtitle(recoverySubtitleText)
        if (effectiveStrategy == RecoveryAuthStrategy.BIOMETRIC_ONLY) {
            promptBuilder
                .setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK,
                )
                .setNegativeButtonText(cancelText)
        } else {
            promptBuilder.setAllowedAuthenticators(
                BiometricManager.Authenticators.DEVICE_CREDENTIAL or
                    BiometricManager.Authenticators.BIOMETRIC_STRONG,
            )
        }
        prompt.authenticate(promptBuilder.build())
    }

    LaunchedEffect(needsRecovery) {
        if (needsRecovery) {
            launchDeviceAuth()
        }
    }

    if (inRecovery) {
        BackHandler(enabled = true) {}
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("recovery_screen"),
            color = colors.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = recoveryTitleText,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.forestText,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = recoverySubtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(24.dp))

                if (recoveryError != null) {
                    Text(
                        text = recoveryError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.error,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                if (showTypedFallback) {
                    Text(
                        text = fallbackPromptText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.forestText,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = fallbackNoteText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = typedRecoveryInput,
                        onValueChange = {
                            typedRecoveryInput = it
                            recoveryError = null
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (typedRecoveryInput.trim().uppercase() == RECOVERY_KEYWORD) {
                                inRecovery = false
                            } else {
                                recoveryError = invalidRecoveryText
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primarySage),
                    ) {
                        Text(text = recoverBtnText, color = colors.forestText)
                    }
                } else {
                    Button(
                        onClick = { launchDeviceAuth() },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primarySage),
                        modifier = Modifier.testTag("recovery_try_again_btn"),
                    ) {
                        Text(text = tryAgainText, color = colors.forestText)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                TextButton(
                    onClick = onCancelRecovery,
                    modifier = Modifier.testTag("recovery_cancel_btn"),
                ) {
                    Text(text = cancelText, color = colors.secondaryText)
                }
            }
        }
    } else {
        SetNewPinScreen(
            onPinSaved = onPinSaved,
            onSavePin = onSavePin,
            onCancel = onCancelRecovery,
        )
    }
}

@Composable
fun SetNewPinScreen(
    title: String = stringResource(R.string.set_pin_title),
    subtitle: String = stringResource(R.string.set_pin_subtitle),
    onPinSaved: () -> Unit,
    onSavePin: suspend (String) -> Result<Unit>,
    onCancel: (() -> Unit)? = null,
) {
    BackHandler(enabled = true) {}

    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var isConfirming by remember { mutableStateOf(false) }
    var showDigits by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val colors = FocusHarborTheme.colors

    val hintStep1 = stringResource(R.string.set_pin_hint_step1)
    val hintStep2 = stringResource(R.string.set_pin_hint_step2)
    val nextBtnText = stringResource(R.string.set_pin_btn_next)
    val saveBtnText = stringResource(R.string.set_pin_btn_save)
    val footnoteStep1 = stringResource(R.string.set_pin_footnote_step1)
    val footnoteStep2 = stringResource(R.string.set_pin_footnote_step2)
    val showDigitsText = stringResource(R.string.set_pin_show_digits)
    val hideDigitsText = stringResource(R.string.set_pin_hide_digits)
    val mismatchErrorText = stringResource(R.string.set_pin_error_mismatch)
    val saveErrorText = stringResource(R.string.set_pin_error_save)
    val successText = stringResource(R.string.set_pin_success)
    val clearText = stringResource(R.string.set_pin_clear)
    val cancelText = stringResource(R.string.pin_modal_cancel)

    val controlsEnabled = !isSaving && successMessage == null

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("set_pin_screen"),
        color = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.forestText,
                    textAlign = TextAlign.Center,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.forestText.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (!isConfirming) hintStep1 else hintStep2,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                )
            }

            // One-box PIN display (Step 1: pin1 only, Step 2: pin2 only)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val currentPin = if (!isConfirming) pin1 else pin2
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(PinManager.PIN_LENGTH) { index ->
                        val filled = index < currentPin.length
                        val digitChar = if (filled && showDigits) currentPin[index].toString() else ""
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (filled) colors.primarySage.copy(alpha = 0.2f) else colors.surface,
                                )
                                .border(
                                    width = 2.dp,
                                    color = if (filled) colors.primarySage else colors.glassBorder,
                                    shape = RoundedCornerShape(12.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (showDigits && digitChar.isNotEmpty()) {
                                Text(
                                    text = digitChar,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colors.forestText,
                                )
                            } else if (filled) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(colors.forestText),
                                )
                            }
                        }
                    }
                }

                TextButton(
                    onClick = { showDigits = !showDigits },
                    enabled = controlsEnabled,
                ) {
                    Text(
                        text = if (showDigits) hideDigitsText else showDigitsText,
                        color = colors.forestText,
                    )
                }

                Text(
                    text = if (!isConfirming) footnoteStep1 else footnoteStep2,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.error,
                        textAlign = TextAlign.Center,
                    )
                } else if (successMessage != null) {
                    Text(
                        text = successMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primarySage,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // Explicit numeric keypad (no auto-advance, no auto-submit, copy/paste impossible)
            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(clearText, "0", "⌫"),
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                keys.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        row.forEach { key ->
                            KeypadButton(
                                key = key,
                                enabled = controlsEnabled,
                                onClick = {
                                    errorMessage = null
                                    when (key) {
                                        clearText -> {
                                            if (!isConfirming) pin1 = "" else pin2 = ""
                                        }
                                        "⌫" -> {
                                            if (!isConfirming) {
                                                if (pin1.isNotEmpty()) pin1 = pin1.dropLast(1)
                                            } else if (pin2.isNotEmpty()) {
                                                pin2 = pin2.dropLast(1)
                                            } else {
                                                // Backspace on an empty Confirm box returns to step 1 keeping pin1.
                                                isConfirming = false
                                            }
                                        }
                                        else -> {
                                            if (!isConfirming) {
                                                if (pin1.length < PinManager.PIN_LENGTH) {
                                                    pin1 += key
                                                }
                                            } else {
                                                if (pin2.length < PinManager.PIN_LENGTH) {
                                                    pin2 += key
                                                }
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (!isConfirming) {
                    Button(
                        onClick = {
                            errorMessage = null
                            isConfirming = true
                        },
                        enabled = controlsEnabled && pin1.length == PinManager.PIN_LENGTH,
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .testTag("set_pin_next_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primarySage),
                    ) {
                        Text(text = nextBtnText, color = colors.forestText)
                    }
                } else {
                    Button(
                        onClick = {
                            errorMessage = null
                            if (pin1 == pin2) {
                                isSaving = true
                                coroutineScope.launch {
                                    val result = onSavePin(pin1)
                                    isSaving = false
                                    if (result.isSuccess) {
                                        successMessage = successText
                                        delay(RecoveryPolicy.ERROR_DISPLAY_DURATION_MS)
                                        onPinSaved()
                                    } else {
                                        errorMessage = saveErrorText
                                    }
                                }
                            } else {
                                errorMessage = mismatchErrorText
                                pin1 = ""
                                pin2 = ""
                                isConfirming = false
                            }
                        },
                        enabled = controlsEnabled && pin2.length == PinManager.PIN_LENGTH,
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .testTag("set_pin_save_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primarySage),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.forestText,
                            )
                        } else {
                            Text(text = saveBtnText, color = colors.forestText)
                        }
                    }
                }

                if (onCancel != null) {
                    TextButton(
                        onClick = onCancel,
                        enabled = controlsEnabled,
                        modifier = Modifier.testTag("set_pin_cancel_btn"),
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
            .border(width = 1.dp, color = colors.glassBorder, shape = CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("set_pin_key_$key"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = key,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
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

private const val RECOVERY_KEYWORD = "RECOVERY"
