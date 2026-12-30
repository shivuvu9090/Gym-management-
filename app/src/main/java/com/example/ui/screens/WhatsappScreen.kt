package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GymSettings
import com.example.data.model.Member
import com.example.data.model.WhatsappLog
import com.example.data.model.WhatsappStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GymCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnTealDark
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.Formatters
import com.example.util.WhatsappClient
import com.example.util.WhatsappTemplate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsappScreen(
    settings: GymSettings,
    members: List<Member>,
    logs: List<WhatsappLog>,
    onSendMessage: (Member, WhatsappTemplate, String) -> Unit,
    onRetryLog: (WhatsappLog) -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedMember by remember(members) { mutableStateOf(members.firstOrNull()) }
    var selectedTemplate by remember { mutableStateOf(WhatsappTemplate.WELCOME) }
    var customText by remember { mutableStateOf("") }
    var memberMenu by remember { mutableStateOf(false) }
    var tmplMenu by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val backendConfigured = settings.whatsappBackendUrl.trim().startsWith("https://")
    val liveReady = backendConfigured && !settings.whatsappTestMode

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Connection Status Card
        item {
            GymCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            if (liveReady) Icons.Outlined.CloudQueue else Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = if (liveReady) StatusSuccess else StatusWarning
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Meta WhatsApp Cloud API", style = MaterialTheme.typography.titleMedium)
                            Text(
                                when {
                                    liveReady -> "Backend Connected (Live)"
                                    settings.whatsappTestMode -> "Sandbox Test Mode Active"
                                    else -> "Backend URL Not Configured"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (liveReady) StatusSuccess else StatusWarning
                            )
                        }
                    }
                    OutlinedButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Setup")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "For security, Meta access tokens and Phone Number IDs are never stored in this app. They live strictly in backend Cloud Function environment variables (see backend/functions/.env.example).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Message Composer
        item {
            GymCard(modifier = Modifier.fillMaxWidth()) {
                Text("Send Official Template Message", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))

                if (members.isEmpty()) {
                    Text("Register a member with recorded WhatsApp consent first.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                } else {
                    ExposedDropdownMenuBox(expanded = memberMenu, onExpandedChange = { memberMenu = it }) {
                        OutlinedTextField(
                            value = selectedMember?.let {
                                "${it.fullName} (${if (it.whatsappOptOut) "Opted Out" else if (it.whatsappConsent) "Consented" else "No Consent"})"
                            } ?: "Select Member",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Recipient Member") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberMenu) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = memberMenu, onDismissRequest = { memberMenu = false }) {
                            members.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text("${m.fullName} · ${m.phone}") },
                                    onClick = { selectedMember = m; memberMenu = false }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    ExposedDropdownMenuBox(expanded = tmplMenu, onExpandedChange = { tmplMenu = it }) {
                        OutlinedTextField(
                            value = "${selectedTemplate.group} · ${selectedTemplate.label}",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Approved Template") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tmplMenu) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = tmplMenu, onDismissRequest = { tmplMenu = false }) {
                            WhatsappTemplate.entries.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text("${t.group}: ${t.label}") },
                                    onClick = { selectedTemplate = t; tmplMenu = false }
                                )
                            }
                        }
                    }

                    if (selectedTemplate == WhatsappTemplate.CUSTOM || selectedTemplate == WhatsappTemplate.ANNOUNCEMENT) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = customText,
                            onValueChange = { customText = it },
                            label = { Text("Custom Message / Announcement") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    selectedMember?.let { m ->
                        val upiLink = if (m.pendingAmount > 0.0) {
                            WhatsappClient.buildUpiPayLink(
                                upiId = settings.upiId,
                                payeeName = settings.upiPayeeName.ifBlank { settings.gymName },
                                amount = m.pendingAmount,
                                note = "${settings.gymName} - ${m.fullName}"
                            )
                        } else ""
                        val preview = WhatsappClient.buildPreview(
                            selectedTemplate,
                            settings.gymName,
                            m.fullName,
                            m.planName,
                            Formatters.formatDate(m.expiryDate),
                            Formatters.formatInr(m.pendingAmount),
                            Formatters.formatInr(m.amountPaid),
                            customText,
                            upiPayLink = upiLink,
                            upiId = settings.upiId
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Preview (${selectedTemplate.metaTemplateName}):", style = MaterialTheme.typography.labelSmall, color = TealBright)
                        Spacer(Modifier.height(4.dp))
                        Text(preview, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { WhatsappClient.openDirectWhatsApp(context, m.phone, preview) },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess, contentColor = OnTealDark),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("whatsapp_direct_pay_btn")
                        ) {
                            Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (upiLink.isNotBlank()) "Open WhatsApp + Pay Link (Instant)"
                                else "Open WhatsApp Message (Instant)",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onSendMessage(m, selectedTemplate, customText) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (settings.whatsappTestMode) "Log in Safe Test Mode" else "Dispatch via Cloud API"
                            )
                        }
                    }
                }
            }
        }

        // Delivery Logs
        item {
            Text("Notification Logs (${logs.size})", style = MaterialTheme.typography.titleLarge)
        }

        if (logs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Sms,
                    title = "No WhatsApp Logs Yet",
                    description = "All consent-checked reminders, receipts, and sandbox tests are recorded here."
                )
            }
        } else {
            items(logs.sortedByDescending { it.createdAtMillis }, key = { it.id }) { log ->
                val st = WhatsappStatus.safeValueOf(log.status)
                val (fg, bg) = when (st) {
                    WhatsappStatus.SENT -> StatusSuccess to StatusSuccessContainer
                    WhatsappStatus.SIMULATED -> StatusInfo to StatusInfoContainer
                    WhatsappStatus.FAILED -> StatusError to StatusErrorContainer
                    WhatsappStatus.BLOCKED_NO_CONSENT, WhatsappStatus.OPTED_OUT, WhatsappStatus.PENDING_CONFIG -> StatusWarning to StatusWarningContainer
                }
                GymCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.memberName, style = MaterialTheme.typography.titleMedium)
                            Text("${log.category} · ${log.phone}", style = MaterialTheme.typography.labelSmall, color = TealBright)
                        }
                        StatusPill(st.label, fg, bg)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(log.messagePreview, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    if (log.errorDetail.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(log.errorDetail, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    }
                    if (st == WhatsappStatus.FAILED || st == WhatsappStatus.PENDING_CONFIG) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { onRetryLog(log) }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry (${log.retryCount})")
                        }
                    }
                }
            }
        }
    }
}
