package com.focusharbor.ui.security

import androidx.activity.compose.BackHandler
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
import com.focusharbor.security.PinManager
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Set New PIN Screen (`02_AppFlow.md` §16c, `04_TRD.md` rule 5):
 * - Deliberately no FLAG_SECURE (screenshots allowed)
 * - Back navigation disabled
 * - 5 digits x 2 (enter and confirm), mismatch clears both
 * - Success auto-returns after 2s
 */
@Composable
fun SetNewPinScreen(
    onPinSaved: () -> Unit,
    onSavePin: suspend (String) -> Result<Unit>,
    onCancel: (() -> Unit)? = null,
) {
    BackHandler(enabled = true) {
        // Disabled back navigation per spec §16c
    }

    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var isConfirming by remember { mutableStateOf(false) } // false = entering pin1, true = entering pin2
    var showDigits by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val colors = FocusHarborTheme.colors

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
                    text = if (!isConfirming) "Set New Self-Lock PIN" else "Confirm New PIN",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.forestText,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (!isConfirming) "Enter a 5-digit PIN to secure your settings." else "Re-enter the same 5-digit PIN to confirm.",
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
                                .background(if (filled) colors.primarySage.copy(alpha = 0.2f) else colors.cardBackground)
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
                            text = if (showDigits) "Hide digits" else "Show digits",
                            color = colors.forestText,
                        )
                    }
                }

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
                listOf(if (isConfirming) "Back" else "C", "0", "⌫"),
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
                                        "C" -> {
                                            if (!isConfirming) pin1 = ""
                                        }
                                        "Back" -> {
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
                                                                    successMessage = "PIN saved successfully."
                                                                    delay(2000L)
                                                                    onPinSaved()
                                                                } else {
                                                                    errorMessage = "Failed to save PIN. Please try again."
                                                                    pin1 = ""
                                                                    pin2 = ""
                                                                    isConfirming = false
                                                                }
                                                            }
                                                        } else {
                                                            errorMessage = "PINs do not match. Please re-enter."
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
            .background(colors.cardBackground)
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
