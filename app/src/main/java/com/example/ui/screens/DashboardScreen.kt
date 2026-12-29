package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.GymSettings
import com.example.data.model.Member
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GrowthLineChart
import com.example.ui.components.GymCard
import com.example.ui.components.KpiCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MemberStatusPill
import com.example.ui.components.RevenueBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnTealDark
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.Formatters
import com.example.viewmodel.DashboardMetrics

@Composable
fun DashboardScreen(
    settings: GymSettings,
    metrics: DashboardMetrics,
    onAddMember: () -> Unit,
    onScanQr: () -> Unit,
    onRecordPayment: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMembers: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenMember: (Member) -> Unit,
    onOpenPlans: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0E3433), CharcoalCard)
                        )
                    )
                    .border(1.dp, TealPrimary.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.gymName.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = TealBright
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Welcome, ${settings.ownerName}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Live database snapshot · ${Formatters.formatDate(System.currentTimeMillis())}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Surface(
                            onClick = onOpenNotifications,
                            shape = RoundedCornerShape(12.dp),
                            color = TealPrimary.copy(alpha = 0.16f),
                            modifier = Modifier.testTag("dashboard_notifications_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, contentDescription = "Notifications", tint = TealBright, modifier = Modifier.size(18.dp))
                                if (metrics.unreadNotifications > 0) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "${metrics.unreadNotifications}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = TealBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            QuickActionChip("Add Member", Icons.Outlined.Add, true, onAddMember, "quick_add_member")
                        }
                        item {
                            QuickActionChip("Scan QR", Icons.Outlined.QrCodeScanner, false, onScanQr, "quick_scan_qr")
                        }
                        item {
                            QuickActionChip("Add Payment", Icons.Outlined.Payments, false, onRecordPayment, "quick_record_payment")
                        }
                        item {
                            QuickActionChip("Plans", Icons.Outlined.Schedule, false, onOpenPlans, "quick_plans")
                        }
                    }
                }
            }
        }

        // KPI Grid — 8 live metrics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Total Members",
                        value = "${metrics.totalMembers}",
                        subtitle = "All registered",
                        icon = Icons.Outlined.Groups,
                        accent = TealPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenMembers
                    )
                    KpiCard(
                        title = "Active",
                        value = "${metrics.activeMembers}",
                        subtitle = "Valid plans",
                        icon = Icons.Outlined.CheckCircle,
                        accent = StatusSuccess,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenMembers
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Expiring Soon",
                        value = "${metrics.expiringSoonMembers}",
                        subtitle = "Next 7 days",
                        icon = Icons.Outlined.HourglassTop,
                        accent = StatusWarning,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenMembers
                    )
                    KpiCard(
                        title = "Expired",
                        value = "${metrics.expiredMembers}",
                        subtitle = "Needs renewal",
                        icon = Icons.Outlined.EventBusy,
                        accent = StatusError,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenMembers
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Fees Collected",
                        value = Formatters.formatInr(metrics.totalFeesCollected),
                        subtitle = "All-time total",
                        icon = Icons.Outlined.AccountBalanceWallet,
                        accent = TealBright,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenPayments
                    )
                    KpiCard(
                        title = "Pending Dues",
                        value = Formatters.formatInr(metrics.pendingPayments),
                        subtitle = "Unpaid balances",
                        icon = Icons.Outlined.ErrorOutline,
                        accent = StatusWarning,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenPayments
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Monthly Revenue",
                        value = Formatters.formatInr(metrics.monthlyRevenue),
                        subtitle = Formatters.formatMonthLabel(System.currentTimeMillis()),
                        icon = Icons.Outlined.TrendingUp,
                        accent = StatusSuccess,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenPayments
                    )
                    KpiCard(
                        title = "Today Attendance",
                        value = "${metrics.todayAttendance}",
                        subtitle = "Checked in",
                        icon = Icons.Outlined.QrCodeScanner,
                        accent = StatusInfo,
                        modifier = Modifier.weight(1f),
                        onClick = onScanQr
                    )
                }
            }
        }

        // Charts
        item {
            GymCard(modifier = Modifier.fillMaxWidth()) {
                Text("Monthly Revenue (6 Months)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text("Real payments recorded in INR", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                Spacer(Modifier.height(14.dp))
                RevenueBarChart(points = metrics.revenueSeries)
            }
        }

        item {
            GymCard(modifier = Modifier.fillMaxWidth()) {
                Text("Membership Growth", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text("Cumulative member registrations", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                Spacer(Modifier.height(14.dp))
                GrowthLineChart(points = metrics.growthSeries)
            }
        }

        // Renewal Reminders
        item {
            SectionHeader("Renewal Reminders", "View All", onOpenMembers)
            if (metrics.renewalReminders.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.CheckCircle,
                    title = "No Renewals Due",
                    description = "Members expiring within 7 days or already expired will appear here automatically."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    metrics.renewalReminders.forEach { member ->
                        val status = Formatters.computeMemberStatus(member.expiryDate)
                        GymCard(onClick = { onOpenMember(member) }, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MemberAvatar(member.fullName, member.photoUri, 42.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(member.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${member.planName} · Exp ${Formatters.formatDate(member.expiryDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                MemberStatusPill(status)
                            }
                        }
                    }
                }
            }
        }

        // Recent Registrations
        item {
            SectionHeader("Recent Registrations", "Members", onOpenMembers)
            if (metrics.recentMembers.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.Groups,
                    title = "Database Is Empty",
                    description = "Create a membership plan first, then register your first member for ${settings.gymName}.",
                    actionLabel = "Add First Member",
                    onAction = onAddMember
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    metrics.recentMembers.forEach { m ->
                        GymCard(onClick = { onOpenMember(m) }, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                MemberAvatar(m.fullName, m.photoUri, 42.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${m.phone} · ${m.planName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Text(
                                    Formatters.formatDate(m.joiningDate),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Payments
        item {
            SectionHeader("Recent Payments", "Payments", onOpenPayments)
            if (metrics.recentPayments.isEmpty()) {
                GymCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No payments recorded yet. Payments appear here when fees are collected.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    metrics.recentPayments.forEach { p ->
                        GymCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.memberName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${p.method.replace("_", " ")} · ${Formatters.formatDate(p.paymentDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Text(
                                    Formatters.formatInr(p.amount),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = StatusSuccess,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    primary: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    if (primary) {
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = OnTealDark),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier.testTag(tag)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        FilledTonalButton(
            onClick = onClick,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = CharcoalCard,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier.testTag(tag)
        ) {
            Icon(icon, contentDescription = null, tint = TealBright, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
