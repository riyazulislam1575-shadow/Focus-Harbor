package com.focusharbor.ui.security

import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.focusharbor.R
import com.focusharbor.security.PinManager
import com.focusharbor.ui.theme.FocusHarborTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Recovery Flow and Set New PIN Screen (`02_AppFlow.md` §16b, §16c, `04_TRD.md` rule 5):
 * - Recovery via BiometricPrompt (device credential / strong biometric) or typed RECOVERY fallback if insecure device.
 * - Set New PIN: 2 steps, no FLAG_SECURE, back disabled, string resources used exclusively.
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

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = FocusHarborTheme.colors

    val recoveryTitleText = stringResource(R.string.recovery_title)
    val recoverySubtitleText = stringResource(R.string.recovery_subtitle)
    val tryAgainText = stringResource(R.string.recovery_btn_try_again)
    val fallbackPromptText = stringResource(R.string.recovery_fallback_prompt)
    val cancelText = stringResource(R.string.pin_modal_cancel)

    fun launchDeviceAuth() {
        val activity = context as? FragmentActivity ?: return
        val biometricManager = BiometricManager.from(context)
        val canAuth = biometricManager.canAuthenticate(
            BiometricManager.Authenticators.DEVICE_CREDENTIAL or BiometricManager.Authenticators.BIOMETRIC_STRONG
        )
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            showTypedFallback = true
            return
        }

        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    inRecovery = false
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    scope.launch {
                        recoveryError = errString.toString()
                        delay(2000L)
                        recoveryError = null
                    }
                }
                override fun onAuthenticationFailed() {
                    // does not cancel prompt
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(recoveryTitleText)
            .setSubtitle(recoverySubtitleText)
            .setAllowedAuthenticators(BiometricManager.Authenticators.DEVICE_CREDENTIAL or BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()
        prompt.authenticate(promptInfo)
    }

    LaunchedEffect(needsRecovery) {
        if (needsRecovery) {
            launchDeviceAuth()
        }
    }

    if (inRecovery) {
        BackHandler(enabled = true) {}
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .navigationBarsPadding(),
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
                        color = MaterialTheme.colorScheme.error,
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
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = typedRecoveryInput,
                        onValueChange = { typedRecoveryInput = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (typedRecoveryInput.trim().uppercase() == "RECOVERY") {
                                inRecovery = false
                            } else {
                                recoveryError = "Invalid recovery text"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primarySage),
                    ) {
                        Text(text = "Recover", color = colors.forestText)
                    }
                } else {
                    Button(
                        onClick = { launchDeviceAuth() },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primarySage),
                    ) {
                        Text(text = tryAgainText, color = colors.forestText)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                TextButton(onClick = onCancelRecovery) {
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

    val titleText = stringResource(R.string.set_pin_title)
    val subtitleText = stringResource(R.string.set_pin_subtitle)
    val hintStep1 = stringResource(R.string.set_pin_hint_step1)
    val hintStep2 = stringResource(R.string.set_pin_hint_step2)
    val footnoteStep1 = stringResource(R.string.set_pin_footnote_step1)
    val footnoteStep2 = stringResource(R.string.set_pin_footnote_step2)
    val showDigitsText = stringResource(R.string.set_pin_show_digits)
    val hideDigitsText = stringResource(R.string.set_pin_hide_digits)
    val mismatchErrorText = stringResource(R.string.set_pin_error_mismatch)
    val saveErrorText = stringResource(R.string.set_pin_error_save)
    val successText = stringResource(R.string.set_pin_success)
    val clearText = stringResource(R.string.set_pin_clear)
    val backText = stringResource(R.string.set_pin_back)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Spacer(modifier = Modifier.height(32.dp))
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.forestText,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (!isConfirming) hintStep1 else hintStep2,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                )
            }

            // PIN dot display
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val currentPin = if (!isConfirming) pin1 else pin2
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(PinManager.PIN_LENGTH) { index ->
                        val filled = index < currentPin.length
                        val digitChar = if (filled && showDigits) currentPin[index].toString() else ""
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (filled) colors.primarySage.copy(alpha = 0.2f) else colors.surface)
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
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(colors.forestText),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { showDigits = !showDigits }) {
                        Text(
                            text = if (showDigits) hideDigitsText else showDigitsText,
                            color = colors.forestText,
                        )
                    }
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
                        color = MaterialTheme.colorScheme.error,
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

            // Numeric keypad
            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(if (isConfirming) backText else clearText, "0", "⌫"),
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                keys.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        row.forEach { key ->
                            KeypadButton(
                                key = key,
                                enabled = !isSaving,
                                onClick = {
                                    errorMessage = null
                                    when (key) {
                                        clearText -> {
                                            if (!isConfirming) pin1 = ""
                                        }
                                        backText -> {
                                            isConfirming = false
                                            pin2 = ""
                                        }
                                        "⌫" -> {
                                            if (!isConfirming) {
                                                if (pin1.isNotEmpty()) pin1 = pin1.dropLast(1)
                                            } else {
                                                if (pin2.isNotEmpty()) pin2 = pin2.dropLast(1)
                                            }
                                        }
                                        else -> {
                                            if (!isConfirming) {
                                                if (pin1.length < PinManager.PIN_LENGTH) {
                                                    val next = pin1 + key
                                                    pin1 = next
                                                    if (next.length == PinManager.PIN_LENGTH) {
                                                        isConfirming = true
                                                    }
                                                }
                                            } else {
                                                if (pin2.length < PinManager.PIN_LENGTH) {
                                                    val next = pin2 + key
                                                    pin2 = next
                                                    if (next.length == PinManager.PIN_LENGTH) {
                                                        if (pin1 == pin2) {
                                                            isSaving = true
                                                            coroutineScope.launch {
                                                                val result = onSavePin(pin1)
                                                                isSaving = false
                                                                if (result.isSuccess) {
                                                                    successMessage = successText
                                                                    delay(2000L)
                                                                    onPinSaved()
                                                                } else {
                                                                    errorMessage = saveErrorText
                                                                    pin1 = ""
                                                                    pin2 = ""
                                                                    isConfirming = false
                                                                }
                                                            }
                                                        } else {
                                                            errorMessage = mismatchErrorText
                                                            pin1 = ""
                                                            pin2 = ""
                                                            isConfirming = false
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
            .size(72.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .border(width = 1.dp, color = colors.glassBorder, shape = CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = key,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
            color = if (enabled) colors.forestText else colors.secondaryText.copy(alpha = 0.4f),
        )
    }
}
