package com.jhendefr.pixelupia.ui.vault

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pattern
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jhendefr.pixelupia.domain.model.VaultAuthMethod
import com.jhendefr.pixelupia.domain.model.VaultConfig
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import kotlin.math.hypot

enum class VaultAuthDialogMode {
    SETUP,
    UNLOCK
}

fun isDeviceBiometricAvailable(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val manager = context.getSystemService(BiometricManager::class.java) ?: return false
        @Suppress("DEPRECATION")
        val status = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        } else {
            manager.canAuthenticate()
        }
        status == BiometricManager.BIOMETRIC_SUCCESS
    } else {
        true
    }
}

fun launchPlatformBiometricPrompt(
    context: Context,
    title: String,
    subtitle: String,
    negativeButtonText: String,
    onAuthenticated: () -> Unit,
    onError: (String) -> Unit
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        onError("La autenticación biométrica requiere Android 9 o superior")
        return
    }
    runCatching {
        val signal = CancellationSignal()
        val prompt = BiometricPrompt.Builder(context)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButton(negativeButtonText, context.mainExecutor) { _, _ -> }
            .build()

        prompt.authenticate(
            signal,
            context.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onAuthenticated()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                    ) {
                        onError(errString?.toString().orEmpty())
                    }
                }
            }
        )
    }.onFailure { err ->
        onError(err.message ?: "No se pudo abrir el sensor biométrico")
    }
}

/**
 * Dialogo Material 3 para configurar por primera vez (PIN, Patron 3x3 o Huella)
 * o desbloquear la Carpeta Privada.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultAuthDialog(
    mode: VaultAuthDialogMode,
    config: VaultConfig,
    titleOverride: String? = null,
    subtitleOverride: String? = null,
    onVerifySecret: (String) -> Boolean,
    onConfigureAuth: (primaryMethod: VaultAuthMethod, secret: String, biometricEnabled: Boolean) -> Unit,
    onAuthenticated: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val biometricSupported = remember(context) { isDeviceBiometricAvailable(context) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            if (mode == VaultAuthDialogMode.SETUP) {
                VaultSetupContent(
                    biometricSupported = biometricSupported,
                    titleOverride = titleOverride,
                    subtitleOverride = subtitleOverride,
                    onConfigure = { method, secret, bio ->
                        onConfigureAuth(method, secret, bio)
                        onAuthenticated()
                    },
                    onDismiss = onDismiss
                )
            } else {
                VaultUnlockContent(
                    config = config,
                    biometricSupported = biometricSupported,
                    onVerifySecret = onVerifySecret,
                    onSuccess = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAuthenticated()
                    },
                    onDismiss = onDismiss
                )
            }
        }
    }
}

@Composable
private fun VaultSetupContent(
    biometricSupported: Boolean,
    titleOverride: String?,
    subtitleOverride: String?,
    onConfigure: (VaultAuthMethod, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // Paso 0: elegir metodo; Paso 1: ingresar secreto; Paso 2: confirmar secreto
    var step by remember { mutableStateOf(0) }
    var chosenMethod by remember { mutableStateOf(VaultAuthMethod.PIN) }
    var enableBiometric by remember { mutableStateOf(false) }
    var firstSecret by remember { mutableStateOf("") }
    var currentPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val effectiveMethod = if (chosenMethod == VaultAuthMethod.BIOMETRIC) VaultAuthMethod.PIN else chosenMethod

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleOverride ?: "Configurar Carpeta privada",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitleOverride ?: "Las imágenes movidas aquí se ocultarán del resto del teléfono.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Cerrar")
            }
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                fadeIn(PixelUpIAMotion.effectsFloatSpring) togetherWith
                    fadeOut(PixelUpIAMotion.effectsFloatSpring)
            },
            label = "VaultSetupStep"
        ) { activeStep ->
            when (activeStep) {
                0 -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Elige tu método de acceso",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        VaultMethodOptionCard(
                            icon = Icons.Rounded.Pin,
                            title = "PIN numérico",
                            subtitle = "Código personal de 4 a 6 dígitos",
                            selected = chosenMethod == VaultAuthMethod.PIN,
                            onClick = {
                                chosenMethod = VaultAuthMethod.PIN
                                errorMessage = null
                            }
                        )

                        VaultMethodOptionCard(
                            icon = Icons.Rounded.Pattern,
                            title = "Patrón",
                            subtitle = "Trazo sobre cuadrícula de 3×3 puntos",
                            selected = chosenMethod == VaultAuthMethod.PATTERN,
                            onClick = {
                                chosenMethod = VaultAuthMethod.PATTERN
                                errorMessage = null
                            }
                        )

                        if (biometricSupported) {
                            VaultMethodOptionCard(
                                icon = Icons.Rounded.Fingerprint,
                                title = "Huella digital + PIN de respaldo",
                                subtitle = "Acceso rápido con biometría y PIN de emergencia",
                                selected = chosenMethod == VaultAuthMethod.BIOMETRIC,
                                onClick = {
                                    chosenMethod = VaultAuthMethod.BIOMETRIC
                                    enableBiometric = true
                                    errorMessage = null
                                }
                            )

                            if (chosenMethod != VaultAuthMethod.BIOMETRIC) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { enableBiometric = !enableBiometric }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fingerprint,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Permitir también huella digital",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = "Desbloquea más rápido sin escribir cada vez",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = enableBiometric,
                                            onCheckedChange = { enableBiometric = it }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                if (chosenMethod == VaultAuthMethod.BIOMETRIC) {
                                    enableBiometric = true
                                    launchPlatformBiometricPrompt(
                                        context = context,
                                        title = "Activar huella digital",
                                        subtitle = "Confirma tu huella y luego crea un PIN de respaldo",
                                        negativeButtonText = "Cancelar",
                                        onAuthenticated = {
                                            step = 1
                                            currentPin = ""
                                            errorMessage = null
                                        },
                                        onError = { msg -> errorMessage = msg.ifBlank { "No se pudo verificar la huella" } }
                                    )
                                } else {
                                    step = 1
                                    currentPin = ""
                                    errorMessage = null
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Continuar", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                1, 2 -> {
                    val isConfirm = activeStep == 2
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val headerText = when {
                            effectiveMethod == VaultAuthMethod.PIN && !isConfirm ->
                                if (chosenMethod == VaultAuthMethod.BIOMETRIC) "Crea un PIN de respaldo (4–6 dígitos)"
                                else "Crea tu PIN (4–6 dígitos)"
                            effectiveMethod == VaultAuthMethod.PIN && isConfirm -> "Confirma tu PIN"
                            !isConfirm -> "Dibuja tu patrón (mínimo 4 puntos)"
                            else -> "Dibuja el patrón de nuevo para confirmar"
                        }
                        Text(
                            text = headerText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )

                        if (errorMessage != null) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (effectiveMethod == VaultAuthMethod.PIN) {
                            PinLockPad(
                                pin = currentPin,
                                maxDigits = 6,
                                showConfirmAction = true,
                                onDigit = { d ->
                                    if (currentPin.length < 6) {
                                        currentPin += d
                                        errorMessage = null
                                    }
                                },
                                onBackspace = {
                                    if (currentPin.isNotEmpty()) {
                                        currentPin = currentPin.dropLast(1)
                                    }
                                },
                                onConfirm = {
                                    if (currentPin.length < 4) {
                                        errorMessage = "Ingresa al menos 4 dígitos"
                                    } else if (!isConfirm) {
                                        firstSecret = currentPin
                                        currentPin = ""
                                        errorMessage = null
                                        step = 2
                                    } else if (currentPin != firstSecret) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        errorMessage = "Los PIN no coinciden. Inténtalo de nuevo."
                                        currentPin = ""
                                    } else {
                                        onConfigure(effectiveMethod, currentPin, enableBiometric)
                                    }
                                }
                            )
                        } else {
                            PatternLockPad(
                                isError = errorMessage != null,
                                onPatternCompleted = { nodes ->
                                    if (nodes.size < 4) {
                                        errorMessage = "Conecta al menos 4 puntos"
                                        return@PatternLockPad
                                    }
                                    val encoded = nodes.joinToString("-")
                                    if (!isConfirm) {
                                        firstSecret = encoded
                                        errorMessage = null
                                        step = 2
                                    } else if (encoded != firstSecret) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        errorMessage = "El patrón no coincide. Inténtalo de nuevo."
                                    } else {
                                        onConfigure(VaultAuthMethod.PATTERN, encoded, enableBiometric)
                                    }
                                }
                            )
                        }

                        TextButton(
                            onClick = {
                                step = if (isConfirm) 1 else 0
                                currentPin = ""
                                errorMessage = null
                            }
                        ) {
                            Text(if (isConfirm) "Volver a crear" else "Cambiar método")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultUnlockContent(
    config: VaultConfig,
    biometricSupported: Boolean,
    onVerifySecret: (String) -> Boolean,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val canUseBiometric = config.biometricEnabled && biometricSupported

    LaunchedEffect(canUseBiometric) {
        if (canUseBiometric) {
            launchPlatformBiometricPrompt(
                context = context,
                title = "Carpeta privada",
                subtitle = "Usa tu huella digital para acceder a tus imágenes ocultas",
                negativeButtonText = if (config.primaryMethod == VaultAuthMethod.PATTERN) "Usar patrón" else "Usar PIN",
                onAuthenticated = onSuccess,
                onError = { msg -> if (msg.isNotBlank()) errorMessage = msg }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Carpeta privada",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (config.primaryMethod == VaultAuthMethod.PATTERN) {
                        "Dibuja tu patrón para desbloquear"
                    } else {
                        "Ingresa tu PIN para desbloquear"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Cerrar")
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }

        if (config.primaryMethod == VaultAuthMethod.PATTERN) {
            PatternLockPad(
                isError = errorMessage != null,
                onPatternCompleted = { nodes ->
                    if (nodes.size < 4) {
                        errorMessage = "Conecta al menos 4 puntos"
                        return@PatternLockPad
                    }
                    val encoded = nodes.joinToString("-")
                    if (onVerifySecret(encoded)) {
                        onSuccess()
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        errorMessage = "Patrón incorrecto. Inténtalo de nuevo."
                    }
                }
            )
        } else {
            PinLockPad(
                pin = enteredPin,
                maxDigits = 6,
                showConfirmAction = true,
                onDigit = { d ->
                    if (enteredPin.length < 6) {
                        val next = enteredPin + d
                        enteredPin = next
                        errorMessage = null
                        if (next.length >= 4 && onVerifySecret(next)) {
                            onSuccess()
                        } else if (next.length == 6) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            errorMessage = "PIN incorrecto"
                            enteredPin = ""
                        }
                    }
                },
                onBackspace = {
                    if (enteredPin.isNotEmpty()) {
                        enteredPin = enteredPin.dropLast(1)
                    }
                },
                onConfirm = {
                    if (enteredPin.length < 4) {
                        errorMessage = "Ingresa al menos 4 dígitos"
                    } else if (onVerifySecret(enteredPin)) {
                        onSuccess()
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        errorMessage = "PIN incorrecto"
                        enteredPin = ""
                    }
                }
            )
        }

        if (canUseBiometric) {
            FilledTonalButton(
                onClick = {
                    launchPlatformBiometricPrompt(
                        context = context,
                        title = "Carpeta privada",
                        subtitle = "Verifica tu huella digital",
                        negativeButtonText = "Cancelar",
                        onAuthenticated = onSuccess,
                        onError = { msg -> if (msg.isNotBlank()) errorMessage = msg }
                    )
                },
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Usar huella digital", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun VaultMethodOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Seleccionado",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PinLockPad(
    pin: String,
    maxDigits: Int,
    showConfirmAction: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onConfirm: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    // Indicadores de digitos ingresados
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        val visibleSlots = maxOf(4, pin.length).coerceAtMost(maxDigits)
        for (i in 0 until visibleSlots) {
            val filled = i < pin.length
            Box(
                modifier = Modifier
                    .size(if (filled) 15.dp else 13.dp)
                    .clip(CircleShape)
                    .background(
                        if (filled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    )
            )
        }
    }

    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { digit ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDigit(digit)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = digit,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackspace,
                enabled = pin.isNotEmpty(),
                modifier = Modifier
                    .size(62.dp)
                    .minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Borrar dígito"
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDigit("0")
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (showConfirmAction) {
                Surface(
                    shape = CircleShape,
                    color = if (pin.length >= 4) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (pin.length >= 4) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .clickable(enabled = pin.length >= 4, role = Role.Button, onClick = onConfirm)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Confirmar PIN"
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.size(62.dp))
            }
        }
    }
}

/**
 * Cuadricula interactiva 3x3 de patron con soporte de puenteo automatico de nodos intermedios.
 */
@Composable
private fun PatternLockPad(
    isError: Boolean,
    onPatternCompleted: (List<Int>) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val selectedNodes = remember { mutableStateListOf<Int>() }
    var currentFinger by remember { mutableStateOf<Offset?>(null) }

    val primaryColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val idleDotColor = MaterialTheme.colorScheme.outlineVariant
    val activeHaloColor = primaryColor.copy(alpha = 0.22f)

    Box(
        modifier = Modifier
            .size(246.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .pointerInput(Unit) {
                val hitRadiusPx = with(density) { 28.dp.toPx() }

                fun dotCenter(index: Int): Offset {
                    val row = index / 3
                    val col = index % 3
                    val pad = size.width * 0.18f
                    val step = (size.width - pad * 2f) / 2f
                    return Offset(pad + col * step, pad + row * step)
                }

                fun tryConnect(pos: Offset) {
                    for (idx in 0 until 9) {
                        val center = dotCenter(idx)
                        if (hypot(pos.x - center.x, pos.y - center.y) <= hitRadiusPx) {
                            if (idx !in selectedNodes) {
                                // Conectar nodo intermedio automaticamente (ej. 0 -> 2 pasa por 1)
                                selectedNodes.lastOrNull()?.let { prev ->
                                    val mid = middleNodeBetween(prev, idx)
                                    if (mid != null && mid !in selectedNodes) {
                                        selectedNodes.add(mid)
                                    }
                                }
                                selectedNodes.add(idx)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            break
                        }
                    }
                }

                detectDragGestures(
                    onDragStart = { start ->
                        selectedNodes.clear()
                        currentFinger = start
                        tryConnect(start)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        currentFinger = change.position
                        tryConnect(change.position)
                    },
                    onDragEnd = {
                        currentFinger = null
                        val snapshot = selectedNodes.toList()
                        selectedNodes.clear()
                        if (snapshot.isNotEmpty()) {
                            onPatternCompleted(snapshot)
                        }
                    },
                    onDragCancel = {
                        currentFinger = null
                        selectedNodes.clear()
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val pad = size.width * 0.18f
            val step = (size.width - pad * 2f) / 2f
            fun centerOf(index: Int): Offset = Offset(pad + (index % 3) * step, pad + (index / 3) * step)

            if (selectedNodes.size >= 2) {
                for (i in 0 until selectedNodes.lastIndex) {
                    drawLine(
                        color = primaryColor,
                        start = centerOf(selectedNodes[i]),
                        end = centerOf(selectedNodes[i + 1]),
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            val finger = currentFinger
            val last = selectedNodes.lastOrNull()
            if (finger != null && last != null) {
                drawLine(
                    color = primaryColor.copy(alpha = 0.55f),
                    start = centerOf(last),
                    end = finger,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            for (i in 0 until 9) {
                val c = centerOf(i)
                val isSelected = i in selectedNodes
                if (isSelected) {
                    drawCircle(
                        color = activeHaloColor,
                        radius = 22.dp.toPx(),
                        center = c
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = 18.dp.toPx(),
                        center = c,
                        style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
                    )
                }
                drawCircle(
                    color = if (isSelected) primaryColor else idleDotColor,
                    radius = if (isSelected) 7.dp.toPx() else 6.dp.toPx(),
                    center = c
                )
            }
        }
    }
}

private fun middleNodeBetween(a: Int, b: Int): Int? {
    val ar = a / 3
    val ac = a % 3
    val br = b / 3
    val bc = b % 3
    val dr = br - ar
    val dc = bc - ac
    return if (dr % 2 == 0 && dc % 2 == 0) {
        val mr = ar + dr / 2
        val mc = ac + dc / 2
        mr * 3 + mc
    } else {
        null
    }
}
