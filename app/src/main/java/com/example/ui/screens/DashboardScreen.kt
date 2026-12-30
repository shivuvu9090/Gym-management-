package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyMid
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextPrimary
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
    onOpenPlans: () -> Unit,
    onOpenWorkouts: () -> Unit,
    onOpenReports: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Bold Midnight Navy → Electric Royal Blue Hero Banner
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 5.dp,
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
                        .border(1.dp, SkyAccent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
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
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = SkyAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Welcome, ${settings.ownerName}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = Color(0xFF071630),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(0.75.dp, SkyAccent.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = "Track. Manage. Grow.",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = Formatters.formatDate(System.currentTimeMillis()),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                            }
                            Surface(
                                onClick = onOpenNotifications,
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                                modifier = Modifier.testTag("dashboard_notifications_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.NotificationsActive,
                                        contentDescription = "Notifications",
                                        tint = if (metrics.unreadNotifications > 0) GoldAccent else Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    if (metrics.unreadNotifications > 0) {
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            "${metrics.unreadNotifications}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = GoldAccent,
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
        }

        // Infographic-Inspired "Key Features" Quick-Tile Strip
        item {
            PillSectionCard(title = "Key Features") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FeatureTile(
                        label = "Members",
                        icon = Icons.Outlined.Groups,
                        accent = TealPrimary,
                        modifier = Modifier.weight(1f),
                        testTag = "feature_tile_members",
                        onClick = onOpenMembers
                    )
                    FeatureTile(
                        label = "QR Scan",
                        icon = Icons.Outlined.QrCodeScanner,
                        accent = CyanSecondary,
                        modifier = Modifier.weight(1f),
                        testTag = "feature_tile_qr",
                        onClick = onScanQr
                    )
                    FeatureTile(
                        label = "Workouts",
                        icon = Icons.Outlined.FitnessCenter,
                        accent = PurpleAccent,
                        modifier = Modifier.weight(1f),
                        testTag = "feature_tile_workouts",
                        onClick = onOpenWorkouts
                    )
                    FeatureTile(
                        label = "Payments",
                        icon = Icons.Outlined.Payments,
                        accent = StatusSuccess,
                        modifier = Modifier.weight(1f),
                        testTag = "feature_tile_payments",
                        onClick = onOpenPayments
                    )
                    FeatureTile(
                        label = "Reports",
                        icon = Icons.Outlined.Assessment,
                        accent = StatusWarning,
                        modifier = Modifier.weight(1f),
                        testTag = "feature_tile_reports",
                        onClick = onOpenReports
                    )
                }
            }
        }

        // Infographic-Inspired "Key Workflows" 5-Step Connected Pipeline
        item {
            PillSectionCard(title = "Key Workflows") {
                LazyRow(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        WorkflowStepNode(
                            step = "1",
                            label = "Register",
                            icon = Icons.Outlined.PersonAdd,
                            accent = TealPrimary,
                            testTag = "workflow_register",
                            onClick = onAddMember
                        )
                    }
                    item { WorkflowArrow() }
                    item {
                        WorkflowStepNode(
                            step = "2",
                            label = "QR Scan",
                            icon = Icons.Outlined.QrCodeScanner,
                            accent = CyanSecondary,
                            testTag = "workflow_qr",
                            onClick = onScanQr
                        )
                    }
                    item { WorkflowArrow() }
                    item {
                        WorkflowStepNode(
                            step = "3",
                            label = "Workouts",
                            icon = Icons.Outlined.FitnessCenter,
                            accent = PurpleAccent,
                            testTag = "workflow_workouts",
                            onClick = onOpenWorkouts
                        )
                    }
                    item { WorkflowArrow() }
                    item {
                        WorkflowStepNode(
                            step = "4",
                            label = "Pay Fee",
                            icon = Icons.Outlined.Payments,
                            accent = StatusSuccess,
                            testTag = "workflow_payments",
                            onClick = onRecordPayment
                        )
                    }
                    item { WorkflowArrow() }
                    item {
                        WorkflowStepNode(
                            step = "5",
                            label = "Reports",
                            icon = Icons.Outlined.TrendingUp,
                            accent = StatusWarning,
                            testTag = "workflow_reports",
                            onClick = onOpenReports
                        )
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
                Text("Monthly Revenue (6 Months)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Real payments recorded in INR", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                Spacer(Modifier.height(14.dp))
                RevenueBarChart(points = metrics.revenueSeries)
            }
        }

        item {
            GymCard(modifier = Modifier.fillMaxWidth()) {
                Text("Membership Growth", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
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

        // Subtle footer credit
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = NavyDeep,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "</>",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "App Developer: Shivaraj Biradar",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PillSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.25.dp, CharcoalBorder),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 22.dp, bottom = 14.dp)
            ) {
                content()
            }
        }
        Surface(
            color = NavyDeep,
            shape = RoundedCornerShape(999.dp),
            shadowElevation = 2.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-12).dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun FeatureTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WorkflowStepNode(
    step: String,
    label: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF6FAFF),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .width(86.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "$step. $label",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WorkflowArrow() {
    Icon(
        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
        contentDescription = null,
        tint = TealPrimary,
        modifier = Modifier.size(16.dp)
    )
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
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = NavyDeep),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier.testTag(tag)
        ) {
            Icon(icon, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    } else {
        FilledTonalButton(
            onClick = onClick,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = Color.White.copy(alpha = 0.16f),
                contentColor = Color.White
            ),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier.testTag(tag)
        ) {
            Icon(icon, contentDescription = null, tint = SkyAccent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

