package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.cloud.CloudBackupManager
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.AccentOptions
import com.example.ui.theme.GcTheme
import com.example.util.GymChiefFormatters
import com.example.util.GymChiefIntents
import com.example.viewmodel.GymChiefViewModel
import kotlinx.coroutines.launch

@Composable
fun GcBackupRestoreScreen(
    vm: GymChiefViewModel,
    profile: GymProfileEntity,
    members: List<MemberEntity>,
    plans: List<MembershipPlanEntity>,
    onBack: () -> Unit
) {
    val c = GcTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cloud = remember { CloudBackupManager(context.applicationContext) }
    var signedInEmail by remember { mutableStateOf(cloud.currentUserEmail()) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 28.dp)
    ) {
        GcTopBar("Backup and restore", onBack = onBack)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            GcCard(contentPadding = PaddingValues(16.dp)) {
                Text("Local JSON backup", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Last backup: ${if (profile.lastBackupMillis > 0L) GymChiefFormatters.shortDate(profile.lastBackupMillis) else "Never"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                Spacer(Modifier.height(12.dp))
                LimePrimaryButton(
                    text = "Export backup file",
                    icon = Icons.Outlined.Share,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            val json = vm.repo.exportBackupJson()
                            GymChiefIntents.shareText(context, json, "Export GymChief Backup JSON")
                        }
                    }
                )
            }

            GcCard(contentPadding = PaddingValues(16.dp)) {
                Text("Google Cloud backup (Firebase)", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Safely back up your gym profile, plans, and members to your Google account so your data stays protected when changing phones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                Spacer(Modifier.height(12.dp))
                if (signedInEmail == null) {
                    LimePrimaryButton(
                        text = "Sign in with Google",
                        icon = Icons.Outlined.AccountCircle,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            busy = true
                            cloud.signInWithGoogle(
                                activityContext = context,
                                scope = scope,
                                onSuccess = { email ->
                                    signedInEmail = email
                                    busy = false
                                    statusText = "Signed in as $email"
                                },
                                onCancelled = { busy = false; statusText = "Sign-in cancelled" },
                                onError = { msg -> busy = false; statusText = msg }
                            )
                        }
                    )
                } else {
                    Text("Signed in: $signedInEmail", style = MaterialTheme.typography.labelLarge, color = c.accent)
                    Spacer(Modifier.height(10.dp))
                    LimePrimaryButton(
                        text = if (busy) "Syncing..." else "Back up to cloud now",
                        icon = Icons.Outlined.CloudUpload,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            busy = true
                            scope.launch {
                                val res = cloud.backupToCloud(profile, members, plans)
                                busy = false
                                res.onSuccess { count ->
                                    vm.saveProfile(profile.copy(lastBackupMillis = System.currentTimeMillis()))
                                    statusText = "Backed up $count members to Firebase Cloud!"
                                }.onFailure { err ->
                                    statusText = "Backup failed: ${err.message}"
                                }
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    DarkOutlinedButton(
                        text = "Restore from cloud",
                        icon = Icons.Outlined.CloudDownload,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            busy = true
                            scope.launch {
                                val res = cloud.restoreMembersFromCloud()
                                busy = false
                                res.onSuccess { list ->
                                    var added = 0
                                    list.forEach { m ->
                                        if (members.none { it.phone == m.phone && it.fullName.equals(m.fullName, true) }) {
                                            vm.addMember(m, m.amountPaid, "Cash")
                                            added++
                                        }
                                    }
                                    statusText = "Restored $added new members from cloud."
                                }.onFailure { err ->
                                    statusText = "Restore failed: ${err.message}"
                                }
                            }
                        }
                    )
                    TextButton(onClick = {
                        cloud.signOut(scope) { signedInEmail = null; statusText = "Signed out" }
                    }) {
                        Text("Sign out", color = c.textMuted)
                    }
                }
                if (statusText != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(statusText!!, style = MaterialTheme.typography.bodySmall, color = c.accent)
                }
            }
        }
    }
}

@Composable
fun GcImportMembersScreen(vm: GymChiefViewModel, onBack: () -> Unit) {
    val c = GcTheme.colors
    val scope = rememberCoroutineScope()
    var raw by remember { mutableStateOf("Ravi Kumar, 9876543210, 1000\nMeera Nair, 9988776655, 2700") }
    var status by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 28.dp)) {
        GcTopBar("Import members", onBack = onBack)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                "Paste one member per line in CSV format:\nName, Phone, Fee (fee is optional)",
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary
            )
            GcOutlinedTextField(
                value = raw,
                onValueChange = { raw = it },
                label = "Members CSV list",
                singleLine = false,
                modifier = Modifier.heightIn(min = 160.dp)
            )
            LimePrimaryButton(
                text = "Import members now",
                icon = Icons.Outlined.FileUpload,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    scope.launch {
                        val added = vm.repo.importMembersFromLines(raw)
                        status = "Imported $added members successfully!"
                    }
                }
            )
            if (status != null) Text(status!!, color = c.statusActive, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun GcDoorMachineScreen(
    vm: GymChiefViewModel,
    members: List<MemberEntity>,
    attendance: List<DoorAttendanceEntity>,
    onBack: () -> Unit
) {
    val c = GcTheme.colors
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        GcTopBar("Door machine", onBack = onBack)
        Text(
            "Fingerprint or face access control log. Expired or blocked members are flagged automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("Quick check-in test", style = MaterialTheme.typography.titleSmall, color = c.accent)
            }
            if (members.isEmpty()) {
                item {
                    Text("Add members first to manage fingerprint/face access.", color = c.textMuted, style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                items(members.take(6), key = { "m_${it.id}" }) { m ->
                    GcCard(contentPadding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(m.fullName, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                Text(if (m.doorBlocked) "Blocked" else "Allowed", style = MaterialTheme.typography.bodySmall, color = if (m.doorBlocked) c.statusExpired else c.statusActive)
                            }
                            TextButton(onClick = { vm.updateMember(m.copy(doorBlocked = !m.doorBlocked)) }) {
                                Text(if (m.doorBlocked) "Allow" else "Block", color = c.accent)
                            }
                            TextButton(onClick = { vm.logDoorCheckIn(m) }) {
                                Text("Log scan", color = c.textPrimary)
                            }
                        }
                    }
                }
            }
            if (attendance.isNotEmpty()) {
                item { Spacer(Modifier.height(6.dp)); Text("Recent scans", style = MaterialTheme.typography.titleSmall, color = c.accent) }
                items(attendance.take(15), key = { "a_${it.id}" }) { a ->
                    GcCard(contentPadding = PaddingValues(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(a.memberName, color = c.textPrimary, style = MaterialTheme.typography.bodyMedium)
                            Text(if (a.allowed) "Allowed" else "Denied", color = if (a.allowed) c.statusActive else c.statusExpired, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GcSubscriptionScreen(trialDaysLeft: Int, onBack: () -> Unit) {
    val c = GcTheme.colors
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().verticalScroll(rememberScrollState())) {
        GcTopBar("Subscription", onBack = onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            GcCard(contentPadding = PaddingValues(18.dp)) {
                Text("Free trial active", style = MaterialTheme.typography.labelLarge, color = c.accent)
                Spacer(Modifier.height(4.dp))
                Text("$trialDaysLeft days remaining", style = MaterialTheme.typography.headlineLarge, color = c.textPrimary)
                Spacer(Modifier.height(8.dp))
                Text("All GymChief features including reports, UPI payment QR, WhatsApp reminders, and cloud backup are unlocked.", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
            }
            LimePrimaryButton(
                text = "Chat on WhatsApp for plan",
                icon = Icons.Outlined.Chat,
                modifier = Modifier.fillMaxWidth(),
                onClick = { GymChiefIntents.openSupportWhatsApp(context, "Hi GymChief team, I want to know about subscription plans.") }
            )
        }
    }
}

@Composable
fun GcReceiptsSettingsScreen(profile: GymProfileEntity, onSave: (GymProfileEntity) -> Unit, onBack: () -> Unit) {
    val c = GcTheme.colors
    var paperSize by remember(profile) { mutableStateOf(profile.receiptPaperSize) }
    var includeGst by remember(profile) { mutableStateOf(profile.receiptIncludeGst) }
    var signature by remember(profile) { mutableStateOf(profile.receiptSignatureName) }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().padding(bottom = 24.dp)) {
        GcTopBar("Receipts and documents", onBack = onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Paper size", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("A4", "A5", "Thermal 80mm").forEach { size ->
                    GcFilterChip(size, selected = paperSize == size, brightSelected = true, onClick = { paperSize = size })
                }
            }
            GcOutlinedTextField(signature, { signature = it }, "Authorised signature name")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Show GST line on receipts", color = c.textPrimary)
                GcSwitch(includeGst, { includeGst = it })
            }
            LimePrimaryButton("Save", modifier = Modifier.fillMaxWidth(), onClick = {
                onSave(profile.copy(receiptPaperSize = paperSize, receiptIncludeGst = includeGst, receiptSignatureName = signature.trim()))
            })
        }
    }
}

@Composable
fun GcPaymentMethodsScreen(profile: GymProfileEntity, onSave: (GymProfileEntity) -> Unit, onBack: () -> Unit) {
    val c = GcTheme.colors
    val all = listOf("Cash", "UPI", "Bank transfer", "Card", "Cheque")
    val initial = profile.enabledPaymentMethods.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
    var selected by remember(profile) { mutableStateOf(initial.ifEmpty { setOf("Cash", "UPI") }) }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        GcTopBar("Payment methods", onBack = onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            all.forEach { method ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(method, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                    GcSwitch(selected.contains(method)) { checked ->
                        selected = if (checked) selected + method else (selected - method).ifEmpty { setOf("Cash") }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            LimePrimaryButton("Save", modifier = Modifier.fillMaxWidth(), onClick = {
                onSave(profile.copy(enabledPaymentMethods = selected.joinToString(",")))
            })
        }
    }
}

@Composable
fun GcReminderSettingsScreen(profile: GymProfileEntity, onSave: (GymProfileEntity) -> Unit, onBack: () -> Unit) {
    val c = GcTheme.colors
    var days by remember(profile) { mutableStateOf(profile.reminderDaysBefore.toString()) }
    var afterExpiry by remember(profile) { mutableStateOf(profile.reminderAfterExpiry) }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        GcTopBar("Reminder settings", onBack = onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            GcOutlinedTextField(days, { days = it }, "Remind this many days before expiry", keyboardType = KeyboardType.Number)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Remind after expiry", color = c.textPrimary)
                GcSwitch(afterExpiry) { afterExpiry = it }
            }
            LimePrimaryButton("Save", modifier = Modifier.fillMaxWidth(), onClick = {
                onSave(profile.copy(reminderDaysBefore = days.toIntOrNull()?.coerceIn(1, 30) ?: 3, reminderAfterExpiry = afterExpiry))
            })
        }
    }
}

@Composable
fun GcNotificationsScreen(profile: GymProfileEntity, onSave: (GymProfileEntity) -> Unit, onBack: () -> Unit) {
    val c = GcTheme.colors
    var exp by remember(profile) { mutableStateOf(profile.notifyExpiring) }
    var due by remember(profile) { mutableStateOf(profile.notifyDues) }
    var bday by remember(profile) { mutableStateOf(profile.notifyBirthdays) }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        GcTopBar("Notifications", onBack = onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Expiring memberships", color = c.textPrimary); GcSwitch(exp) { exp = it }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pending dues alerts", color = c.textPrimary); GcSwitch(due) { due = it }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Member birthdays", color = c.textPrimary); GcSwitch(bday) { bday = it }
            }
            LimePrimaryButton("Save", modifier = Modifier.fillMaxWidth(), onClick = {
                onSave(profile.copy(notifyExpiring = exp, notifyDues = due, notifyBirthdays = bday))
            })
        }
    }
}

@Composable
fun GcAppearanceScreen(profile: GymProfileEntity, onSave: (GymProfileEntity) -> Unit, onBack: () -> Unit) {
    val c = GcTheme.colors
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        GcTopBar("Appearance and colour", onBack = onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Theme", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("system" to "Same as phone", "dark" to "Dark", "light" to "Light").forEach { (key, label) ->
                    GcFilterChip(label, selected = profile.themeMode == key, brightSelected = true, onClick = { onSave(profile.copy(themeMode = key)) })
                }
            }
            Text("Accent colour", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AccentOptions.forEach { (name, color) ->
                    val selected = profile.accentName.equals(name, true)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(color)
                            .clickable { onSave(profile.copy(accentName = name)) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(Icons.Outlined.Check, contentDescription = name, tint = c.onAccent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GcLanguageScreen(profile: GymProfileEntity, onSave: (GymProfileEntity) -> Unit, onBack: () -> Unit) {
    val c = GcTheme.colors
    val langs = listOf("en" to "English", "hi" to "हिंदी", "kn" to "ಕನ್ನಡ", "ml" to "മലയാളം")
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        GcTopBar("Language", onBack = onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            langs.forEach { (code, label) ->
                val selected = profile.language == code
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onSave(profile.copy(language = code)) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) c.olivePill else c.card,
                    border = BorderStroke(1.dp, if (selected) c.accent else c.border)
                ) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(label, style = MaterialTheme.typography.titleMedium, color = if (selected) c.accent else c.textPrimary)
                        if (selected) Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = c.accent)
                    }
                }
            }
        }
    }
}

@Composable
fun GcSecurityScreen(
    profile: GymProfileEntity,
    onSave: (GymProfileEntity) -> Unit,
    onSetPin: (String) -> Unit,
    onClearPin: () -> Unit,
    onBack: () -> Unit
) {
    val c = GcTheme.colors
    val context = LocalContext.current
    var pinText by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        GcTopBar("Security", onBack = onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("App PIN lock", style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                    Text("Ask for 4-digit PIN when opening or locking GymChief", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                }
                GcSwitch(profile.appLockEnabled) { enabled ->
                    onSave(profile.copy(appLockEnabled = enabled))
                    if (!enabled) onClearPin()
                }
            }
            if (profile.appLockEnabled) {
                GcOutlinedTextField(pinText, { if (it.length <= 4) pinText = it.filter { ch -> ch.isDigit() } }, "Set 4-digit PIN", keyboardType = KeyboardType.NumberPassword)
                LimePrimaryButton("Save PIN", modifier = Modifier.fillMaxWidth(), onClick = {
                    if (pinText.length == 4) {
                        onSetPin(pinText)
                        pinText = ""
                        Toast.makeText(context, "PIN updated", Toast.LENGTH_SHORT).show()
                    }
                })
            }
        }
    }
}

@Composable
fun GcUserGuideScreen(onBack: () -> Unit) {
    val c = GcTheme.colors
    val sections = listOf(
        "1. Add your first member" to "Tap Add member from Home or Members tab. Choose a plan, enter phone number, and save payment right on the same screen.",
        "2. Record payments & share receipts" to "Tap Record payment from Home or Money tab. Every payment generates a numbered receipt you can share directly on WhatsApp.",
        "3. UPI Payment QR" to "Open More → Payment QR code, enter your UPI ID (like yourname@okbank), and your scannable QR is created instantly.",
        "4. Reminders & Dues" to "Open Money → Dues or More → Send reminders to send one-tap WhatsApp reminders with pending balance.",
        "5. Door machine" to "Control fingerprint or face access in More → Door machine. Block or allow expired members anytime.",
        "6. Cloud Backup" to "Sign in with Google inside More → Backup and restore to safely back up your gym data to Firebase Cloud."
    )
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().verticalScroll(rememberScrollState())) {
        GcTopBar("User guide", onBack = onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            sections.forEach { (title, body) ->
                GcCard(contentPadding = PaddingValues(16.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = c.accent)
                    Spacer(Modifier.height(4.dp))
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                }
            }
        }
    }
}

@Composable
fun GcAboutScreen(onBack: () -> Unit) {
    val c = GcTheme.colors
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().verticalScroll(rememberScrollState())) {
        GcTopBar("About and privacy", onBack = onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            GcCard(contentPadding = PaddingValues(18.dp)) {
                Text("GymChief", style = MaterialTheme.typography.headlineMedium, color = c.accent)
                Text("Version 1.0", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                Spacer(Modifier.height(10.dp))
                Text("Your member records, payments, and expenses stay stored safely on your device and optionally backed up to your private Google Firebase Cloud.", style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
            }
            GcMenuGroup(title = "Support") {
                GcMenuRow(
                    icon = Icons.Outlined.Chat,
                    title = "Chat on WhatsApp",
                    subtitle = "Free help from the GymChief team · ${GymChiefIntents.SUPPORT_PHONE_DISPLAY}",
                    onClick = { GymChiefIntents.openSupportWhatsApp(context) }
                )
                GcMenuRow(
                    icon = Icons.Outlined.Email,
                    title = "Contact us",
                    subtitle = GymChiefIntents.SUPPORT_EMAIL,
                    onClick = { GymChiefIntents.openSupportEmail(context) },
                    showDivider = false
                )
            }
        }
    }
}
