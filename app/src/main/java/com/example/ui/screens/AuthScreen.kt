package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.auth.OwnerPinManager
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalVoid
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    pinManager: OwnerPinManager,
    hasPinConfigured: Boolean,
    onUnlockSuccess: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var enteredPin by remember { mutableStateOf("") }
    var firstSetupPin by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    val isSetupMode = !hasPinConfigured
    val heading = when {
        isSetupMode && firstSetupPin == null -> "Create Owner PIN"
        isSetupMode -> "Confirm Owner PIN"
        else -> "Enter Owner PIN"
    }
    val subheading = when {
        isSetupMode && firstSetupPin == null -> "Set a 4-digit passcode (no Google account needed)"
        isSetupMode -> "Re-enter the same 4-digit code to save"
        else -> "Unlock golds.ymg management panel"
    }

    fun onDigit(digit: String) {
        if (checking || enteredPin.length >= 4) return
        errorMsg = null
        val next = enteredPin + digit
        enteredPin = next
        if (next.length == 4) {
            if (isSetupMode) {
                if (firstSetupPin == null) {
                    firstSetupPin = next
                    enteredPin = ""
                } else if (firstSetupPin == next) {
                    checking = true
                    scope.launch {
                        val res = pinManager.setPin(next)
                        checking = false
                        if (res.isSuccess) {
                            onUnlockSuccess()
                        } else {
                            errorMsg = res.exceptionOrNull()?.message ?: "Could not save PIN"
                            enteredPin = ""
                            firstSetupPin = null
                        }
                    }
                } else {
                    errorMsg = "PINs did not match. Try again."
                    enteredPin = ""
                    firstSetupPin = null
                }
            } else {
                checking = true
                scope.launch {
                    val ok = pinManager.verifyPin(next)
                    checking = false
                    if (ok) {
                        onUnlockSuccess()
                    } else {
                        errorMsg = "Incorrect PIN. Please try again."
                        enteredPin = ""
                    }
                }
            }
        }
    }

    fun onBackspace() {
        if (checking || enteredPin.isEmpty()) return
        errorMsg = null
        enteredPin = enteredPin.dropLast(1)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0D2C2B), CharcoalBase, CharcoalVoid),
                    radius = 1200f
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.5.dp, TealPrimary.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.gym_pro_icon_1798572648208),
                    contentDescription = "GYM PRO logo",
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(14.dp))
            Text("GYM PRO", style = MaterialTheme.typography.headlineLarge)
            Text(
                "golds.ymg  ·  Local Owner Mode",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = TealBright
            )

            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(heading, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                subheading,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            // 4-Digit PIN Indicator Dots
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                repeat(4) { index ->
                    val filled = index < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (filled) TealPrimary else Color.Transparent)
                            .border(2.dp, if (filled) TealBright else CharcoalBorder, CircleShape)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = errorMsg ?: "",
                color = StatusError,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.height(20.dp)
            )

            Spacer(Modifier.height(10.dp))

            // Numeric Keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "DEL")
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { key ->
                            when (key) {
                                "" -> Spacer(Modifier.size(72.dp))
                                "DEL" -> Surface(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .clickable { onBackspace() }
                                        .testTag("pin_key_backspace"),
                                    shape = CircleShape,
                                    color = CharcoalCard,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.Backspace,
                                            contentDescription = "Backspace",
                                            tint = TealBright
                                        )
                                    }
                                }
                                else -> Surface(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .clickable { onDigit(key) }
                                        .testTag("pin_key_$key"),
                                    shape = CircleShape,
                                    color = CharcoalCard,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            fontSize = 24.sp,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                "Offline SQLite storage · PIN hashed on device (no Google sign-in required). Change PIN anytime in Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
                textAlign = TextAlign.Center
            )
        }
    }
}
