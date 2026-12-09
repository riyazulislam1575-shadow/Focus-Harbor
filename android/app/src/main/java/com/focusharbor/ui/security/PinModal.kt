package com.focusharbor.ui.security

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.focusharbor.security.PinManager
import com.focusharbor.security.PinLockoutPolicy
import com.focusharbor.ui.theme.FocusHarborTheme

@Composable
fun PinModal(
    title: String,
    subtitle: String,
    retryCount: Int,
    lockoutUntilMs: Long?,
    biometricAvailable: Boolean,
    onDismiss: () -> Unit,
    onPinSuccess: () -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    onBiometricRequested: () -> Unit,
    onRecoveryRequested: () -> Unit,
) {
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    // Tick for lockout countdown
    LaunchedEffect(lockoutUntilMs) {
        while (lockoutUntilMs != null && PinLockoutPolicy.isLockedOut(lockoutUntilMs, System.currentTimeMillis())) {
            nowMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(500L)
        }
    }

    val remainingMs = PinLockoutPolicy.remainingLockoutMs(lockoutUntilMs, nowMs)
    val isLocked = remainingMs > 0L
    val lockoutSec = PinLockoutPolicy.remainingLockoutSeconds(lockoutUntilMs, nowMs)
    val recoveryOffered = PinLockoutPolicy.isRecoveryOffered(retryCount)

    val colors = FocusHarborTheme.colors

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.cardBackground,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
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

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                )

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
                                    if (filled) colors.primarySage else colors.glassBorder
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (filled) colors.primarySage else colors.secondaryText.copy(alpha = 0.5f),
                                    shape = CircleShape,
                                ),
                        )
                    }
                }

                if (isLocked) {
                    Text(
                        text = "Too many attempts. Locked out for ${lockoutSec}s.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                } else if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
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
                                                        kotlinx.coroutines.MainScope().launch {
                                                            val success = onVerifyPin(next)
                                                            isSubmitting = false
                                                            if (success) {
                                                                onPinSuccess()
                                                            } else {
                                                                enteredPin = ""
                                                                errorMessage = "Incorrect PIN. Attempts remaining: ${9 - (retryCount + 1).coerceAtMost(9)}"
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

                // Biometric & Recovery buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (biometricAvailable && !isLocked) {
                        TextButton(onClick = onBiometricRequested) {
                            Text(text = "Use fingerprint", color = colors.forestText)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (recoveryOffered && !isLocked) {
                        TextButton(onClick = onRecoveryRequested) {
                            Text(text = "Forgot PIN?", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                TextButton(onClick = onDismiss) {
                    Text(text = "Cancel", color = colors.secondaryText)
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
            .background(colors.glass)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = key,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
            color = if (enabled) colors.forestText else colors.secondaryText.copy(alpha = 0.4f),
        )
    }
}
