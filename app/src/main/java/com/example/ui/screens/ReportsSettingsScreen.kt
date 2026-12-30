package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.data.model.AttendanceRecord
import com.example.data.model.AuditLog
import com.example.data.model.GymSettings
import com.example.data.model.Member
import com.example.data.model.MemberStatus
import com.example.data.model.Payment
import com.example.ui.components.GymCard
import com.example.ui.components.MemberAvatar
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnTealDark
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.ExportUtils
import com.example.util.Formatters
import java.util.Calendar

@Composable
fun ReportsSettingsScreen(
    initialTab: Int = 0,
    settings: GymSettings,
    members: List<Member>,
    payments: List<Payment>,
    attendance: List<AttendanceRecord>,
    auditLogs: List<AuditLog>,
    onSaveSettings: (GymSettings) -> Unit,
    onBuildBackupJson: () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    onChangePin: suspend (String) -> Result<Unit>,
    onChangeTrainerPin: suspend (String) -> Result<Unit>,
    onLockApp: () -> Unit,
    onMessage: (String) -> Unit
) {
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }

    Column(modifier = Modifier.fillMaxSize().background(CharcoalBase)) {
        TabRow(selectedTabIndex = tab, containerColor = CharcoalBase) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Reports & Backup") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Settings") })
        }

        if (tab == 0) {
            ReportsTab(
                settings = settings,
                members = members,
                payments = payments,
                attendance = attendance,
                onBuildBackupJson = onBuildBackupJson,
                onRestoreBackupJson = onRestoreBackupJson,
                onMessage = onMessage
            )
        } else {
            SettingsTab(
                settings = settings,
                auditLogs = auditLogs,
                onSaveSettings = onSaveSettings,
                onVerifyPin = onVerifyPin,
                onChangePin = onChangePin,
                onChangeTrainerPin = onChangeTrainerPin,
                onLockApp = onLockApp,
                onMessage = onMessage
            )
        }
    }
}

@Composable
private fun ReportsTab(
    settings: GymSettings,
    members: List<Member>,
    payments: List<Payment>,
    attendance: List<AttendanceRecord>,
    onBuildBackupJson: () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var rangeLabel by remember { mutableStateOf("All Time") }
    val ranges = listOf("Today", "This Month", "All Time")

    val filteredPayments = remember(payments, rangeLabel) {
        val todayKey = Formatters.formatDateKey()
        val monthKey = Formatters.formatMonthYearKey(System.currentTimeMillis())
        payments.filter {
            when (rangeLabel) {
                "Today" -> Formatters.formatDateKey(it.paymentDate) == todayKey
                "This Month" -> Formatters.formatMonthYearKey(it.paymentDate) == monthKey
                else -> true
            }
        }
    }
    val filteredAttendance = remember(attendance, rangeLabel) {
        val todayKey = Formatters.formatDateKey()
        val monthKey = Formatters.formatMonthYearKey(System.currentTimeMillis())
        attendance.filter {
            when (rangeLabel) {
                "Today" -> it.dateKey == todayKey
                "This Month" -> it.dateKey.startsWith(monthKey)
                else -> true
            }
        }
    }

    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) onRestoreBackupJson(content)
            } catch (e: Exception) {
                onMessage("Could not read backup file: ${e.message}")
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ranges) { r ->
                    FilterChip(selected = rangeLabel == r, onClick = { rangeLabel = r }, label = { Text(r) })
                }
            }
        }
        item {
            GymCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                val active = members.count { Formatters.computeMemberStatus(it.expiryDate) == MemberStatus.ACTIVE }
                val expiring = members.count { Formatters.computeMemberStatus(it.expiryDate) == MemberStatus.EXPIRING_SOON }
                val expired = members.count { Formatters.computeMemberStatus(it.expiryDate) == MemberStatus.EXPIRED }
                Text("Executive Summary ($rangeLabel)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Text("Total Members: ${members.size}  (Active: $active · Expiring: $expiring · Expired: $expired)", style = MaterialTheme.typography.bodyMedium)
                Text("Fees Collected: ${Formatters.formatInr(filteredPayments.sumOf { it.amount })}", style = MaterialTheme.typography.bodyMedium, color = StatusSuccess)
                Text("Pending Dues: ${Formatters.formatInr(members.sumOf { it.pendingAmount })}", style = MaterialTheme.typography.bodyMedium, color = StatusWarning)
                Text("Attendance Logs: ${filteredAttendance.size}", style = MaterialTheme.typography.bodyMedium, color = TealBright)
            }
        }
        item {
            GymCard(modifier = Modifier.fillMaxWidth()) {
                Text("Export Reports", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val file = ExportUtils.createSummaryReportPdf(context, settings, rangeLabel, members, filteredPayments, filteredAttendance)
                        ExportUtils.shareFile(context, file, "application/pdf", "Share PDF Report")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = OnTealDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export PDF Report")
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            ExportUtils.exportCsvAndShare(
                                context,
                                "gympro_members.csv",
                                listOf("Name", "Phone", "Plan", "Start", "Expiry", "TotalFee", "Paid", "Pending", "Status"),
                                members.map {
                                    listOf(
                                        it.fullName, it.phone, it.planName,
                                        Formatters.formatDate(it.startDate), Formatters.formatDate(it.expiryDate),
                                        it.totalFee.toString(), it.amountPaid.toString(), it.pendingAmount.toString(),
                                        Formatters.computeMemberStatus(it.expiryDate).label
                                    )
                                }
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Members CSV")
                    }
                    OutlinedButton(
                        onClick = {
                            ExportUtils.exportCsvAndShare(
                                context,
                                "gympro_payments.csv",
                                listOf("Receipt", "Member", "Amount", "Method", "Date", "BalanceAfter"),
                                filteredPayments.map {
                                    listOf(
                                        it.receiptNumber, it.memberName, it.amount.toString(),
                                        it.method, Formatters.formatDateTime(it.paymentDate), it.balanceAfter.toString()
                                    )
                                }
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Payments CSV")
                    }
                }
            }
        }
        item {
            GymCard(modifier = Modifier.fillMaxWidth()) {
                Text("Database Backup & Restore", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text("Export a portable JSON backup of plans, members, trainers, and workout routines.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val json = onBuildBackupJson()
                            ExportUtils.exportJsonAndShare(context, "gympro_backup_${Formatters.formatDateKey()}.json", json)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Backup JSON")
                    }
                    OutlinedButton(
                        onClick = { restorePicker.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    settings: GymSettings,
    auditLogs: List<AuditLog>,
    onSaveSettings: (GymSettings) -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    onChangePin: suspend (String) -> Result<Unit>,
    onChangeTrainerPin: suspend (String) -> Result<Unit>,
    onLockApp: () -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showTrainerPinDialog by remember { mutableStateOf(false) }
    var gymName by remember(settings) { mutableStateOf(settings.gymName) }
    var ownerName by remember(settings) { mutableStateOf(settings.ownerName) }
    var phone by remember(settings) { mutableStateOf(settings.phone) }
    var whatsappNo by remember(settings) { mutableStateOf(settings.whatsappNumber) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var logoUri by remember(settings) { mutableStateOf(settings.logoUri) }
    var upiId by remember(settings) { mutableStateOf(settings.upiId) }
    var upiPayeeName by remember(settings) { mutableStateOf(settings.upiPayeeName) }
    var r7 by remember(settings) { mutableStateOf(settings.reminder7Days) }
    var r3 by remember(settings) { mutableStateOf(settings.reminder3Days) }
    var r0 by remember(settings) { mutableStateOf(settings.reminderOnExpiry) }
    var testMode by remember(settings) { mutableStateOf(settings.whatsappTestMode) }
    var backendUrl by remember(settings) { mutableStateOf(settings.whatsappBackendUrl) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) logoUri = uri.toString()
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GymCard(modifier = Modifier.fillMaxWidth()) {
                Text("Gym Profile & Branding", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MemberAvatar(gymName.ifBlank { "G" }, logoUri, 54.dp)
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text(if (logoUri.isBlank()) "Upload Gym Logo" else "Change Logo")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = gymName, onValueChange = { gymName = it }, label = { Text("Gym Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text("Owner Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Gym Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = whatsappNo, onValueChange = { whatsappNo = it }, label = { Text("WhatsApp Business Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Gym Address") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it },
                    label = { Text("UPI ID (for WhatsApp Pay Link)") },
                    placeholder = { Text("example@ybl or name@upi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_upi_id_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = upiPayeeName,
                    onValueChange = { upiPayeeName = it },
                    label = { Text("UPI Payee Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text("Currency: Indian Rupees (₹ · INR)", style = MaterialTheme.typography.bodySmall, color = TealBright)
            }
        }

        item {
            GymCard(modifier = Modifier.fillMaxWidth()) {
                Text("Membership Reminder Rules", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                SwitchRow("7 days before expiry", r7) { r7 = it }
                SwitchRow("3 days before expiry", r3) { r3 = it }
                SwitchRow("On expiry date", r0) { r0 = it }
            }
        }

        item {
            GymCard(modifier = Modifier.fillMaxWidth()) {
                Text("WhatsApp Cloud API Backend", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                SwitchRow("Safe Sandbox Test Mode (no live send)", testMode) { testMode = it }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = backendUrl,
                    onValueChange = { backendUrl = it },
                    label = { Text("HTTPS Cloud Function URL") },
                    placeholder = { Text("https://region-project.cloudfunctions.net/sendWhatsapp") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text("Direct WhatsApp + UPI Pay works immediately with no backend. Meta API tokens belong ONLY in backend environment variables.", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveSettings(
                            settings.copy(
                                gymName = gymName, ownerName = ownerName, phone = phone,
                                whatsappNumber = whatsappNo, address = address, logoUri = logoUri,
                                upiId = upiId, upiPayeeName = upiPayeeName,
                                reminder7Days = r7, reminder3Days = r3, reminderOnExpiry = r0,
                                whatsappTestMode = testMode, whatsappBackendUrl = backendUrl
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = OnTealDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save Settings", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            GymCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = TealPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Audit Log (Recent ${auditLogs.size.coerceAtMost(10)})", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                if (auditLogs.isEmpty()) {
                    Text("Important admin actions are recorded immutably here.", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                } else {
                    auditLogs.sortedByDescending { it.createdAtMillis }.take(10).forEach { log ->
                        Text(
                            "• ${log.action}: ${log.summary}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }

        item {
            GymCard(modifier = Modifier.fillMaxWidth()) {
                Text("Owner Security & Privacy", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "All gym records are stored locally on this device in an offline SQLite database and protected by your hashed 4-digit Owner PIN. No Google account is required. Export JSON backups regularly from Reports & Backup. WhatsApp notifications are blocked unless member consent is recorded and opt-out is off.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showChangePinDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("change_pin_btn")
                ) {
                    Icon(Icons.Outlined.Pin, contentDescription = null, tint = TealBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Change 4-Digit Owner PIN", color = TealBright)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showTrainerPinDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("change_trainer_pin_btn")
                ) {
                    Icon(Icons.Outlined.Pin, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Set / Change Trainer PIN", color = StatusWarning)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onLockApp,
                    modifier = Modifier.fillMaxWidth().testTag("lock_app_btn")
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Lock / Switch Role", color = StatusError)
                }
            }
        }

        item {
            GymCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                Text("About GYM PRO", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(settings.gymName, style = MaterialTheme.typography.bodyMedium, color = TealBright, fontWeight = FontWeight.SemiBold)
                Text("App Developer: Shivaraj Biradar", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = TextSecondary)
            }
        }
    }

    if (showTrainerPinDialog) {
        SetTrainerPinDialog(
            onDismiss = { showTrainerPinDialog = false },
            onSubmit = { ownerPin, newTrainerPin, confirmPin, setError ->
                scope.launch {
                    if (!onVerifyPin(ownerPin)) {
                        setError("Owner PIN is incorrect.")
                        return@launch
                    }
                    if (newTrainerPin.length != 4 || !newTrainerPin.all { it.isDigit() }) {
                        setError("Trainer PIN must be exactly 4 digits.")
                        return@launch
                    }
                    if (newTrainerPin != confirmPin) {
                        setError("Trainer PIN and confirmation do not match.")
                        return@launch
                    }
                    onChangeTrainerPin(newTrainerPin).fold(
                        onSuccess = {
                            showTrainerPinDialog = false
                            onMessage("Trainer PIN updated.")
                        },
                        onFailure = { setError(it.message ?: "Could not update Trainer PIN.") }
                    )
                }
            }
        )
    }

    if (showChangePinDialog) {
        ChangePinDialog(
            onDismiss = { showChangePinDialog = false },
            onSubmit = { currentPin, newPin, confirmPin, setError ->
                scope.launch {
                    if (!onVerifyPin(currentPin)) {
                        setError("Current PIN is incorrect.")
                        return@launch
                    }
                    if (newPin.length != 4 || !newPin.all { it.isDigit() }) {
                        setError("New PIN must be exactly 4 digits.")
                        return@launch
                    }
                    if (newPin != confirmPin) {
                        setError("New PIN and confirmation do not match.")
                        return@launch
                    }
                    onChangePin(newPin).fold(
                        onSuccess = {
                            showChangePinDialog = false
                            onMessage("Owner PIN updated.")
                        },
                        onFailure = { setError(it.message ?: "Could not update PIN.") }
                    )
                }
            }
        )
    }
}

@Composable
private fun ChangePinDialog(
    onDismiss: () -> Unit,
    onSubmit: (currentPin: String, newPin: String, confirmPin: String, setError: (String) -> Unit) -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Owner PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { currentPin = it; errorText = null } },
                    label = { Text("Current 4-digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { newPin = it; errorText = null } },
                    label = { Text("New 4-digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { confirmPin = it; errorText = null } },
                    label = { Text("Confirm new PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorText.isNullOrBlank()) {
                    Text(errorText.orEmpty(), style = MaterialTheme.typography.bodySmall, color = StatusError)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(currentPin, newPin, confirmPin) { errorText = it } },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = OnTealDark)
            ) {
                Text("Update PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun SetTrainerPinDialog(
    onDismiss: () -> Unit,
    onSubmit: (ownerPin: String, newTrainerPin: String, confirmPin: String, setError: (String) -> Unit) -> Unit
) {
    var ownerPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set / Change Trainer PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = ownerPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { ownerPin = it; errorText = null } },
                    label = { Text("Owner PIN (verify)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { newPin = it; errorText = null } },
                    label = { Text("New Trainer 4-digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { confirmPin = it; errorText = null } },
                    label = { Text("Confirm Trainer PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorText.isNullOrBlank()) {
                    Text(errorText.orEmpty(), style = MaterialTheme.typography.bodySmall, color = StatusError)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(ownerPin, newPin, confirmPin) { errorText = it } },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = OnTealDark)
            ) {
                Text("Save Trainer PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
