package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.GymProfileEntity
import com.example.ui.components.*
import com.example.ui.theme.GcTheme
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GcGymProfileScreen(
    profile: GymProfileEntity,
    onBack: () -> Unit,
    onSave: (GymProfileEntity) -> Unit
) {
    val c = GcTheme.colors
    val context = LocalContext.current

    var logoUri by remember(profile) { mutableStateOf(profile.logoUri) }
    var gymName by remember(profile) { mutableStateOf(profile.gymName) }
    var ownerName by remember(profile) { mutableStateOf(profile.ownerName) }
    var phone by remember(profile) { mutableStateOf(profile.phone) }
    var whatsapp by remember(profile) { mutableStateOf(profile.whatsappNumber) }
    var address by remember(profile) { mutableStateOf(profile.address) }
    var email by remember(profile) { mutableStateOf(profile.email) }
    var website by remember(profile) { mutableStateOf(profile.website) }
    var gst by remember(profile) { mutableStateOf(profile.gstNumber) }
    var receiptPrefix by remember(profile) { mutableStateOf(profile.receiptPrefix) }
    var receiptFooter by remember(profile) { mutableStateOf(profile.receiptFooter) }
    var expiringDays by remember(profile) { mutableStateOf(profile.expiringSoonDays.toString()) }
    var renewalFromExpiry by remember(profile) { mutableStateOf(profile.renewalFromExpiry) }
    var currency by remember(profile) { mutableStateOf(profile.currencySymbol) }
    var countryCode by remember(profile) { mutableStateOf(profile.countryCode) }
    var renewalMenuOpen by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            logoUri = uri.toString()
        }
    }

    val year = Calendar.getInstance().get(Calendar.YEAR)
    val prefixPreview = "${receiptPrefix.trim().ifBlank { "S" }}-$year-00001"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
            .navigationBarsPadding()
    ) {
        GcTopBar(title = "Gym profile", onBack = onBack)

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Logo Avatar + Add logo button
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(c.border),
                    contentAlignment = Alignment.Center
                ) {
                    if (logoUri.isNotBlank()) {
                        AsyncImage(
                            model = logoUri,
                            contentDescription = "Gym logo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = gymName.firstOrNull()?.uppercase() ?: "S",
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.textPrimary
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                DarkOutlinedButton(
                    text = if (logoUri.isBlank()) "Add logo" else "Change logo",
                    onClick = {
                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
            }

            GcOutlinedTextField(value = gymName, onValueChange = { gymName = it }, label = "Gym name")
            GcOutlinedTextField(
                value = ownerName,
                onValueChange = { ownerName = it },
                label = "Owner name",
                helper = "Shown at the end of messages and on receipts and plans"
            )
            GcOutlinedTextField(value = phone, onValueChange = { phone = it }, label = "Gym phone number", keyboardType = KeyboardType.Phone)
            GcOutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = "WhatsApp number", keyboardType = KeyboardType.Phone)
            GcOutlinedTextField(value = address, onValueChange = { address = it }, label = "Address")
            GcOutlinedTextField(value = email, onValueChange = { email = it }, label = "Email", keyboardType = KeyboardType.Email)
            GcOutlinedTextField(value = website, onValueChange = { website = it }, label = "Website")
            GcOutlinedTextField(value = gst, onValueChange = { gst = it }, label = "GST / tax number", helper = "Optional")

            Spacer(Modifier.height(4.dp))
            Text("Receipts", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            GcOutlinedTextField(
                value = receiptPrefix,
                onValueChange = { receiptPrefix = it },
                label = "Receipt number prefix",
                helper = "Receipts will be numbered $prefixPreview"
            )
            GcOutlinedTextField(
                value = receiptFooter,
                onValueChange = { receiptFooter = it },
                label = "Line at the bottom of receipts",
                helper = "For example: Fees once paid are not refundable."
            )

            Spacer(Modifier.height(4.dp))
            Text("Membership rules", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            GcOutlinedTextField(
                value = expiringDays,
                onValueChange = { expiringDays = it },
                label = "Show as \"expiring soon\" this many days before",
                helper = "Usually 7",
                keyboardType = KeyboardType.Number
            )

            ExposedDropdownMenuBox(
                expanded = renewalMenuOpen,
                onExpandedChange = { renewalMenuOpen = !renewalMenuOpen }
            ) {
                OutlinedTextField(
                    value = if (renewalFromExpiry) {
                        "From the expiry date (recommended; after a long break, from the payment date)"
                    } else {
                        "From the payment date"
                    },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("A renewal starts from") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = renewalMenuOpen) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.accent,
                        unfocusedBorderColor = c.inputBorder,
                        focusedLabelColor = c.accent,
                        unfocusedLabelColor = c.textSecondary,
                        focusedTextColor = c.textPrimary,
                        unfocusedTextColor = c.textPrimary
                    )
                )
                ExposedDropdownMenu(
                    expanded = renewalMenuOpen,
                    onDismissRequest = { renewalMenuOpen = false },
                    containerColor = c.sheet
                ) {
                    DropdownMenuItem(
                        text = { Text("From the expiry date (recommended)", color = c.textPrimary) },
                        onClick = { renewalFromExpiry = true; renewalMenuOpen = false }
                    )
                    DropdownMenuItem(
                        text = { Text("From the payment date", color = c.textPrimary) },
                        onClick = { renewalFromExpiry = false; renewalMenuOpen = false }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GcOutlinedTextField(
                    value = currency,
                    onValueChange = { currency = it },
                    label = "Currency symbol",
                    modifier = Modifier.weight(1f)
                )
                GcOutlinedTextField(
                    value = countryCode,
                    onValueChange = { countryCode = it },
                    label = "Country code",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(6.dp))
            LimePrimaryButton(
                text = "Save",
                modifier = Modifier.fillMaxWidth(),
                testTag = "gym_profile_save_button",
                onClick = {
                    onSave(
                        profile.copy(
                            logoUri = logoUri,
                            gymName = gymName.trim().ifBlank { "Sindagi" },
                            ownerName = ownerName.trim(),
                            phone = phone.trim(),
                            whatsappNumber = whatsapp.trim(),
                            address = address.trim(),
                            email = email.trim(),
                            website = website.trim(),
                            gstNumber = gst.trim(),
                            receiptPrefix = receiptPrefix.trim().ifBlank { "S" },
                            receiptFooter = receiptFooter.trim(),
                            expiringSoonDays = expiringDays.toIntOrNull()?.coerceIn(1, 60) ?: 7,
                            renewalFromExpiry = renewalFromExpiry,
                            currencySymbol = currency.trim().ifBlank { "₹" },
                            countryCode = countryCode.trim().ifBlank { "+91" }
                        )
                    )
                }
            )
        }
    }
}
