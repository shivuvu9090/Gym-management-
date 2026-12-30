package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.auth.OwnerPinManager
import com.example.data.model.AppRole
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyMid
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    pinManager: OwnerPinManager,
    gymName: String,
    hasOwnerPinConfigured: Boolean,
    hasTrainerPinConfigured: Boolean,
    onUnlockSuccess: (AppRole) -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedRole by remember { mutableStateOf<AppRole?>(null) }
    var enteredPin by remember { mutableStateOf("") }
    var firstSetupPin by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    if (selectedRole != null) {
        BackHandler {
            selectedRole = null
            enteredPin = ""
            firstSetupPin = null
            errorMsg = null
        }
    }

    val isOwnerFlow = selectedRole == AppRole.OWNER
    val isTrainerFlow = selectedRole == AppRole.TRAINER
    val isSetupMode = (isOwnerFlow && !hasOwnerPinConfigured) || (isTrainerFlow && !hasTrainerPinConfigured)

    val heading = when {
        isOwnerFlow && isSetupMode && firstSetupPin == null -> "Create Owner PIN"
        isOwnerFlow && isSetupMode -> "Confirm Owner PIN"
        isOwnerFlow -> "Owner PIN"
        isTrainerFlow && isSetupMode && firstSetupPin == null -> "Create Trainer PIN"
        isTrainerFlow && isSetupMode -> "Confirm Trainer PIN"
        else -> "Trainer PIN"
    }
    val subheading = when {
        isSetupMode && firstSetupPin == null -> "Set a 4-digit passcode for ${selectedRole?.label ?: ""}"
        isSetupMode -> "Re-enter the same 4-digit code to save"
        isOwnerFlow -> "Full admin access · $gymName"
        else -> "QR Attendance, Members & Workouts only"
    }

    fun onDigit(digit: String) {
        val role = selectedRole ?: return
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
                        val res = if (role == AppRole.OWNER) {
                            pinManager.setPin(next)
                        } else {
                            pinManager.setTrainerPin(next)
                        }
                        checking = false
                        if (res.isSuccess) {
                            onUnlockSuccess(role)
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
                    val ok = if (role == AppRole.OWNER) {
                        pinManager.verifyPin(next)
                    } else {
                        pinManager.verifyTrainerPin(next)
                    }
                    checking = false
                    if (ok) {
                        onUnlockSuccess(role)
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
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFE3EEFD), CharcoalBase, Color(0xFFF8FBFF))
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Bold Midnight Navy → Electric Royal Blue Hero Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 6.dp,
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(NavyDeep, NavyMid, TealPrimary)
                            )
                        )
                        .border(1.dp, SkyAccent.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(2.dp, SkyAccent.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        ) {
                            Image(
                                painter = painterResource(R.drawable.gym_pro_icon_1798572648208),
                                contentDescription = "GYM PRO logo",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "GYM PRO",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            gymName,
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = SkyAccent,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        // Signature Pill Tagline from reference infographic
                        Surface(
                            color = Color(0xFF071630),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.55f))
                        ) {
                            Text(
                                "Track.  Manage.  Grow.",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            if (selectedRole == null) {
                Surface(
                    color = NavyDeep,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        "Select Access Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))

                RoleSelectionCard(
                    icon = Icons.Outlined.AdminPanelSettings,
                    title = "Owner Login",
                    subtitle = "Full access: Dashboard, Fees, Payments, WhatsApp & Settings",
                    accentColor = TealPrimary,
                    badge = if (hasOwnerPinConfigured) "PIN" else "SETUP",
                    testTag = "role_owner_card",
                    onClick = {
                        enteredPin = ""
                        firstSetupPin = null
                        errorMsg = null
                        selectedRole = AppRole.OWNER
                    }
                )
                Spacer(Modifier.height(12.dp))

                RoleSelectionCard(
                    icon = Icons.Outlined.FitnessCenter,
                    title = "Trainer Login",
                    subtitle = "Separate access: QR Attendance, Member Schedules & Workouts",
                    accentColor = StatusWarning,
                    badge = if (hasTrainerPinConfigured) "PIN" else "SETUP",
                    testTag = "role_trainer_card",
                    onClick = {
                        enteredPin = ""
                        firstSetupPin = null
                        errorMsg = null
                        selectedRole = AppRole.TRAINER
                    }
                )
                Spacer(Modifier.height(12.dp))

                RoleSelectionCard(
                    icon = Icons.Outlined.QrCodeScanner,
                    title = "QR Code Attendance",
                    subtitle = "Fast instant front-desk check-in & check-out scanner",
                    accentColor = CyanSecondary,
                    badge = "FAST",
                    testTag = "role_qr_kiosk_card",
                    onClick = { onUnlockSuccess(AppRole.QR_KIOSK) }
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CharcoalCard,
                    border = BorderStroke(1.dp, CharcoalBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            TextButton(
                                onClick = {
                                    selectedRole = null
                                    enteredPin = ""
                                    firstSetupPin = null
                                    errorMsg = null
                                },
                                modifier = Modifier.testTag("pin_back_to_roles_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = TealBright, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Change Role", color = TealBright, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = if (isOwnerFlow) TealPrimary else StatusWarning,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(heading, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            subheading,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(18.dp))

                        val dotAccent = if (isOwnerFlow) TealPrimary else StatusWarning
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            repeat(4) { index ->
                                val filled = index < enteredPin.length
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(if (filled) dotAccent else Color(0xFFE7F0FC))
                                        .border(2.dp, if (filled) dotAccent else CharcoalBorder, CircleShape)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = errorMsg ?: "",
                            color = StatusError,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.height(20.dp)
                        )

                        Spacer(Modifier.height(6.dp))

                        val rows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("", "0", "DEL")
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    row.forEach { key ->
                                        when (key) {
                                            "" -> Spacer(Modifier.size(66.dp))
                                            "DEL" -> Surface(
                                                modifier = Modifier
                                                    .size(66.dp)
                                                    .clip(CircleShape)
                                                    .clickable { onBackspace() }
                                                    .testTag("pin_key_backspace"),
                                                shape = CircleShape,
                                                color = Color(0xFFE7F0FC),
                                                border = BorderStroke(1.dp, CharcoalBorder)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.AutoMirrored.Outlined.Backspace,
                                                        contentDescription = "Backspace",
                                                        tint = NavyDeep
                                                    )
                                                }
                                            }
                                            else -> Surface(
                                                modifier = Modifier
                                                    .size(66.dp)
                                                    .clip(CircleShape)
                                                    .clickable { onDigit(key) }
                                                    .testTag("pin_key_$key"),
                                                shape = CircleShape,
                                                color = Color(0xFFF6FAFF),
                                                border = BorderStroke(1.dp, CharcoalBorder)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = key,
                                                        fontSize = 24.sp,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        color = NavyDeep
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            // Infographic-style Midnight Navy Developer Pill Badge
            Surface(
                color = NavyDeep,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "</>",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "App Developer: Shivaraj Biradar",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Fast Offline Storage · Separate Owner & Trainer Security",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RoleSelectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    badge: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.25.dp, accentColor.copy(alpha = 0.45f)),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.13f))
                    .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = accentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}

