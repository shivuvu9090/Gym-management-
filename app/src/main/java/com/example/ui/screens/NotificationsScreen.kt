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
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.AppNotification
import com.example.data.model.NotificationType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GymCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.OnTealDark
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onRunSweep: () -> Unit
) {
    val unreadCount = notifications.count { !it.read }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onRunSweep,
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = OnTealDark),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scan Alerts")
                }
                if (unreadCount > 0) {
                    OutlinedButton(onClick = onMarkAllRead, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Read All ($unreadCount)")
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        if (notifications.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.NotificationsNone,
                    title = "All Clear",
                    description = "Expiring plans, expired memberships, pending dues, failed WhatsApp alerts, and new signups appear here."
                )
            }
        } else {
            items(notifications.sortedByDescending { it.createdAtMillis }, key = { it.id }) { n ->
                val type = NotificationType.safeValueOf(n.type)
                val (fg, bg) = when (type) {
                    NotificationType.EXPIRED, NotificationType.WHATSAPP_FAILED -> StatusError to StatusErrorContainer
                    NotificationType.EXPIRING, NotificationType.PENDING_PAYMENT -> StatusWarning to StatusWarningContainer
                    NotificationType.NEW_MEMBER -> StatusInfo to StatusInfoContainer
                }
                GymCard(highlighted = !n.read, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(type.label, fg, bg)
                        if (!n.read) {
                            TextButton(onClick = { onMarkRead(n.id) }) {
                                Text("Mark Read", color = TealPrimary)
                            }
                        } else {
                            Text("Read", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(n.title, style = MaterialTheme.typography.titleMedium)
                    Text(n.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }
    }
}
