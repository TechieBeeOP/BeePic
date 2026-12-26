package com.example.ui.screens

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.ui.components.BeePicDialogSurface
import com.example.ui.components.BeePicIcons
import com.example.ui.components.beePicTextFieldColors
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LocalBeePicColors

@Composable
fun VaultLockScreen(
    biometricEnabled: Boolean,
    onBack: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    onBiometricSuccess: () -> Unit
) {
    val context = LocalContext.current
    val extra = LocalBeePicColors.current
    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val canUseBiometric = remember(context, biometricEnabled) {
        if (!biometricEnabled) false
        else {
            val bm = BiometricManager.from(context)
            bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                BiometricManager.BIOMETRIC_SUCCESS
        }
    }

    val launchBiometric = remember(context) {
        {
            val activity = context as? FragmentActivity
            if (activity != null) {
                val executor = ContextCompat.getMainExecutor(activity)
                val prompt = BiometricPrompt(
                    activity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            onBiometricSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            // User can fall back to PIN
                        }
                    }
                )
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Unlock Hidden Folders")
                    .setSubtitle("Verify your identity to access BeePic vault")
                    .setNegativeButtonText("Use PIN")
                    .build()
                prompt.authenticate(info)
            }
        }
    }

    LaunchedEffect(canUseBiometric) {
        if (canUseBiometric) launchBiometric()
    }

    fun appendDigit(d: String) {
        if (enteredPin.length >= 6) return
        errorMsg = null
        val next = enteredPin + d
        enteredPin = next
        if (next.length >= 4 && onVerifyPin(next)) {
            enteredPin = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = BeePicIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .size(60.dp)
                .background(extra.accent.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = BeePicIcons.Lock,
                contentDescription = null,
                tint = extra.accent,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Hidden Folders Locked",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = errorMsg ?: "Enter your PIN to unlock",
            style = MaterialTheme.typography.bodyMedium,
            color = if (errorMsg != null) DangerRed else extra.mutedText
        )

        Spacer(modifier = Modifier.height(24.dp))

        // PIN dots
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(maxOf(4, enteredPin.length)) { i ->
                val filled = i < enteredPin.length
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(
                            if (filled) extra.accent else androidx.compose.ui.graphics.Color.Transparent,
                            CircleShape
                        )
                        .border(1.5.dp, if (filled) extra.accent else extra.mutedText, CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Keypad
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    row.forEach { digit ->
                        KeypadButton(label = digit) { appendDigit(digit) }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                if (canUseBiometric) {
                    IconButton(
                        onClick = launchBiometric,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(extra.accent.copy(alpha = 0.12f))
                    ) {
                        Icon(
                            imageVector = BeePicIcons.Fingerprint,
                            contentDescription = "Use Biometric",
                            tint = extra.accent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(68.dp))
                }
                KeypadButton(label = "0") { appendDigit("0") }
                IconButton(
                    onClick = {
                        if (enteredPin.isNotEmpty()) {
                            enteredPin = enteredPin.dropLast(1)
                            errorMsg = null
                        }
                    },
                    modifier = Modifier.size(68.dp)
                ) {
                    Icon(
                        imageVector = BeePicIcons.Backspace,
                        contentDescription = "Backspace",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        if (enteredPin.length >= 4) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    if (!onVerifyPin(enteredPin)) {
                        errorMsg = "Incorrect PIN. Try again."
                        enteredPin = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = extra.accent,
                    contentColor = extra.onAccent
                ),
                modifier = Modifier.testTag("unlock_pin_submit")
            ) {
                Text("Unlock")
            }
        }

        Spacer(modifier = Modifier.weight(1.2f))
    }
}

@Composable
private fun KeypadButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .testTag("pin_key_$label"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun SetPinDialog(
    title: String = "Set Vault PIN",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val extra = LocalBeePicColors.current
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Choose a 4 to 6 digit local PIN to lock Hidden Folders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.mutedText
                )
                Spacer(modifier = Modifier.height(14.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter(Char::isDigit).take(6)
                        error = null
                    },
                    label = { Text("New PIN (4–6 digits)") },
                    singleLine = true,
                    colors = beePicTextFieldColors(),
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        confirmPin = it.filter(Char::isDigit).take(6)
                        error = null
                    },
                    label = { Text("Confirm PIN") },
                    singleLine = true,
                    colors = beePicTextFieldColors(),
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(it, color = DangerRed, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, extra.dialogOutline),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            when {
                                pin.length < 4 -> error = "PIN must be at least 4 digits"
                                pin != confirmPin -> error = "PINs do not match"
                                else -> {
                                    onConfirm(pin)
                                    onDismiss()
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extra.accent,
                            contentColor = extra.onAccent
                        ),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("Save PIN")
                    }
                }
            }
        }
    }
}
