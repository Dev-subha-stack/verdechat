package com.example.ui.screens

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.data.PreferencesManager
import com.example.ui.theme.LocalVerdeColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

fun isBiometricAvailable(context: Context): Boolean {
    return try {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        result == BiometricManager.BIOMETRIC_SUCCESS
    } catch (_: Exception) {
        false
    }
}

private fun Context.findFragmentActivity(): FragmentActivity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is FragmentActivity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private fun launchBiometricPrompt(
    activity: FragmentActivity,
    title: String = "Unlock VerdeChat",
    subtitle: String = "Use your fingerprint or face to unlock",
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            super.onAuthenticationSucceeded(result)
            onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            super.onAuthenticationError(errorCode, errString)
            if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                errorCode != BiometricPrompt.ERROR_USER_CANCELED
            ) {
                onError(errString.toString())
            }
        }
    }
    val prompt = BiometricPrompt(activity, executor, callback)
    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setNegativeButtonText("Use PIN")
        .build()
    prompt.authenticate(promptInfo)
}

@Composable
fun AppLockScreen(
    storedPinHash: String?,
    biometricEnabled: Boolean,
    onUnlocked: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val verde = LocalVerdeColors.current

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }
    val canBiometric = remember(context, biometricEnabled) {
        biometricEnabled && isBiometricAvailable(context) && context.findFragmentActivity() != null
    }

    fun triggerBiometric() {
        val activity = context.findFragmentActivity() ?: return
        launchBiometricPrompt(
            activity = activity,
            onSuccess = onUnlocked,
            onError = { msg -> errorMessage = msg },
        )
    }

    LaunchedEffect(canBiometric) {
        if (canBiometric) {
            delay(250)
            triggerBiometric()
        }
    }

    fun handleDigit(digit: String) {
        if (enteredPin.length >= 4) return
        errorMessage = null
        val next = enteredPin + digit
        enteredPin = next
        if (next.length == 4) {
            if (PreferencesManager.verifyPin(next, storedPinHash)) {
                onUnlocked()
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                errorMessage = "Incorrect PIN. Try again."
                scope.launch {
                    repeat(3) {
                        shakeOffset.animateTo(18f, tween(45))
                        shakeOffset.animateTo(-18f, tween(45))
                    }
                    shakeOffset.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                    delay(120)
                    enteredPin = ""
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        verde.accent.copy(alpha = if (verde.isDark) 0.14f else 0.08f),
                        MaterialTheme.colorScheme.background,
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars))
            .testTag("app_lock_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 48.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = verde.accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(76.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "VerdeChat locked",
                            tint = verde.accent,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "VerdeChat Locked",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = verde.textPrimary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (canBiometric) "Enter your 4-digit PIN or use biometrics" else "Enter your 4-digit PIN to unlock",
                    style = MaterialTheme.typography.bodyMedium,
                    color = verde.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(28.dp))

                // 4 animated PIN dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                ) {
                    repeat(4) { index ->
                        val filled = index < enteredPin.length
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                errorMessage != null -> MaterialTheme.colorScheme.error
                                filled -> verde.accent
                                else -> verde.textSecondary.copy(alpha = 0.25f)
                            },
                            label = "pinDotColor",
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(
                                    width = if (filled) 0.dp else 1.5.dp,
                                    color = if (filled) Color.Transparent else verde.textSecondary.copy(alpha = 0.45f),
                                    shape = CircleShape,
                                )
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.height(20.dp),
                )
            }

            // Keypad
            PinKeypad(
                showBiometricKey = canBiometric,
                onDigit = ::handleDigit,
                onBackspace = {
                    if (enteredPin.isNotEmpty()) {
                        enteredPin = enteredPin.dropLast(1)
                        errorMessage = null
                    }
                },
                onBiometricClick = ::triggerBiometric,
            )
        }
    }
}

@Composable
private fun PinKeypad(
    showBiometricKey: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onBiometricClick: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
    ) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                row.forEach { digit ->
                    PinDigitButton(
                        label = digit,
                        onClick = { onDigit(digit) },
                        modifier = Modifier.testTag("pin_key_$digit"),
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBiometricKey) {
                Surface(
                    shape = CircleShape,
                    color = verde.accent.copy(alpha = 0.14f),
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable { onBiometricClick() }
                        .testTag("pin_biometric_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = "Unlock with biometrics",
                            tint = verde.accent,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
            } else {
                Spacer(Modifier.size(72.dp))
            }
            PinDigitButton(
                label = "0",
                onClick = { onDigit("0") },
                modifier = Modifier.testTag("pin_key_0"),
            )
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .clickable { onBackspace() }
                    .testTag("pin_backspace_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Delete digit",
                        tint = verde.textPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PinDigitButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 1.dp,
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                color = verde.textPrimary,
            )
        }
    }
}

@Composable
fun PinSetupDialog(
    title: String = "Set 4-digit PIN",
    onDismiss: () -> Unit,
    onPinConfirmed: (String) -> Unit,
) {
    val verde = LocalVerdeColors.current
    var step by remember { mutableStateOf(1) }
    var firstPin by remember { mutableStateOf("") }
    var currentPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun handleInput(digit: String) {
        if (currentPin.length >= 4) return
        errorText = null
        val next = currentPin + digit
        currentPin = next
        if (next.length == 4) {
            if (step == 1) {
                firstPin = next
                currentPin = ""
                step = 2
            } else {
                if (next == firstPin) {
                    onPinConfirmed(next)
                } else {
                    errorText = "PINs do not match. Try again."
                    currentPin = ""
                    firstPin = ""
                    step = 1
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (step == 1) title else "Confirm your PIN",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (step == 1) "Choose a 4-digit PIN to lock VerdeChat" else "Re-enter your 4-digit PIN to confirm",
                    style = MaterialTheme.typography.bodySmall,
                    color = verde.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(4) { i ->
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i < currentPin.length) verde.accent
                                    else verde.textSecondary.copy(alpha = 0.25f)
                                )
                        )
                    }
                }
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
                CompactPinPad(
                    onDigit = ::handleInput,
                    onBackspace = { if (currentPin.isNotEmpty()) currentPin = currentPin.dropLast(1) },
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun PinVerifyDialog(
    title: String = "Enter current PIN",
    storedPinHash: String?,
    allowBiometric: Boolean = false,
    onDismiss: () -> Unit,
    onVerified: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val verde = LocalVerdeColors.current
    var currentPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val biometricReady = remember(context, allowBiometric) {
        allowBiometric && isBiometricAvailable(context)
    }

    fun triggerBiometric() {
        val activity = context.findFragmentActivity() ?: return
        launchBiometricPrompt(
            activity = activity,
            onSuccess = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onVerified()
            },
            onError = {},
        )
    }

    LaunchedEffect(biometricReady) {
        if (biometricReady) {
            triggerBiometric()
        }
    }

    fun handleInput(digit: String) {
        if (currentPin.length >= 4) return
        errorText = null
        val next = currentPin + digit
        currentPin = next
        if (next.length == 4) {
            if (PreferencesManager.verifyPin(next, storedPinHash)) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onVerified()
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                errorText = "Incorrect PIN. Try again."
                currentPin = ""
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(4) { i ->
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i < currentPin.length) verde.accent
                                    else verde.textSecondary.copy(alpha = 0.25f)
                                )
                        )
                    }
                }
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
                CompactPinPad(
                    onDigit = ::handleInput,
                    onBackspace = { if (currentPin.isNotEmpty()) currentPin = currentPin.dropLast(1) },
                )
                if (biometricReady) {
                    TextButton(
                        onClick = ::triggerBiometric,
                        modifier = Modifier.testTag("pin_verify_biometric_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = null,
                            tint = verde.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Use biometrics", color = verde.accent)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun CompactPinPad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { d ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = verde.chipUnselectedBg,
                        modifier = Modifier
                            .size(width = 64.dp, height = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onDigit(d) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(d, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Spacer(Modifier.size(width = 64.dp, height = 48.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = verde.chipUnselectedBg,
                modifier = Modifier
                    .size(width = 64.dp, height = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onDigit("0") },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("0", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .size(width = 64.dp, height = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onBackspace() },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace",
                        tint = verde.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
