package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.GymProfileEntity
import com.example.ui.components.*
import com.example.ui.theme.GcTheme
import com.example.util.GymChiefUpiQr

@Composable
fun GcPaymentQrScreen(
    profile: GymProfileEntity,
    onBack: () -> Unit,
    onSave: (GymProfileEntity) -> Unit
) {
    val c = GcTheme.colors
    val context = LocalContext.current

    var upiId by remember(profile) { mutableStateOf(profile.upiId) }
    var qrImageUri by remember(profile) { mutableStateOf(profile.qrImageUri) }
    var putAmountInQr by remember(profile) { mutableStateOf(profile.putAmountInQr) }
    var sendWithReminders by remember(profile) { mutableStateOf(profile.sendQrWithReminders) }

    val qrBitmap = remember(upiId, profile.gymName, putAmountInQr) {
        if (upiId.contains("@")) {
            val payload = GymChiefUpiQr.buildUpiPayload(upiId, profile.gymName, if (putAmountInQr) 1000.0 else null)
            GymChiefUpiQr.generateBitmap(payload, 480)
        } else null
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            qrImageUri = uri.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
            .navigationBarsPadding()
    ) {
        GcTopBar(title = "Payment QR code", onBack = onBack)

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Members scan this code to pay you. It goes with reminders when you switch that on, and is printed on receipts that still have a balance.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary
            )

            // Your code card (matches screenshot)
            GcCard(contentPadding = PaddingValues(20.dp)) {
                Text("Your code", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        qrImageUri.isNotBlank() -> {
                            AsyncImage(
                                model = qrImageUri,
                                contentDescription = "Uploaded UPI QR code",
                                modifier = Modifier.size(210.dp).clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }
                        qrBitmap != null -> {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Generated UPI QR code",
                                modifier = Modifier.size(210.dp).clip(RoundedCornerShape(14.dp))
                            )
                        }
                        else -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.QrCode2,
                                    contentDescription = "No QR code yet",
                                    tint = c.textMuted.copy(alpha = 0.7f),
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "No QR code yet. Type your UPI ID, or choose a picture of your code.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            GcOutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it; if (it.isNotBlank()) qrImageUri = "" },
                label = "UPI ID",
                helper = "For example: yourname@okbank"
            )

            DarkOutlinedButton(
                text = "Use a picture of my QR code",
                icon = Icons.Outlined.Image,
                onClick = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Switches matching screenshot
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Put the amount in the code", style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                    Text(
                        "The member's payment app opens with what they owe already filled in. Only for a code made from your UPI ID.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
                GcSwitch(checked = putAmountInQr, onCheckedChange = { putAmountInQr = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Send it with reminders", style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                    Text(
                        "You can still switch it off each time you send.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
                GcSwitch(checked = sendWithReminders, onCheckedChange = { sendWithReminders = it })
            }

            Spacer(Modifier.height(6.dp))
            LimePrimaryButton(
                text = "Save",
                modifier = Modifier.fillMaxWidth(),
                testTag = "payment_qr_save_button",
                onClick = {
                    onSave(
                        profile.copy(
                            upiId = upiId.trim(),
                            qrImageUri = qrImageUri,
                            putAmountInQr = putAmountInQr,
                            sendQrWithReminders = sendWithReminders
                        )
                    )
                }
            )
        }
    }
}
