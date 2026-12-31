package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.GymProfileEntity
import com.example.data.local.MemberEntity
import com.example.data.local.PaymentEntity
import com.example.ui.theme.*
import com.example.util.GymChiefFormatters
import com.example.viewmodel.HomeStats
import java.text.SimpleDateFormat
import java.util.*

private data class RecentActItem(
    val title: String,
    val sub: String,
    val ts: Long,
    val isExpiry: Boolean
)

@Composable
fun GcHomeScreen(
    profile: GymProfileEntity,
    stats: HomeStats,
    members: List<MemberEntity>,
    payments: List<PaymentEntity>,
    amountsRevealed: Boolean,
    onToggleReveal: () -> Unit,
    onOpenMenu: () -> Unit,
    onRecordPayment: () -> Unit,
    onAddMember: () -> Unit,
    onOpenMembersAll: () -> Unit,
    onOpenMembersExpiring: () -> Unit,
    onOpenDues: () -> Unit,
    onOpenMoney: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenProfile: () -> Unit,
    onToggleWaAuto: (Boolean) -> Unit
) {
    val c = GcTheme.colors
    val hideMoney = profile.hideAmountsOnHome && !amountsRevealed
    val totalCollectedAll = remember(payments) { payments.sumOf { it.amount } }
    val trendPct = remember(stats.collectedThisMonth, stats.collectedLastMonth) {
        if (stats.collectedLastMonth > 0.0) {
            Math.round(((stats.collectedThisMonth - stats.collectedLastMonth) / stats.collectedLastMonth) * 100).toInt()
        } else 0
    }
    val newMembersThisMonth = remember(members) {
        val cal = Calendar.getInstance()
        val cy = cal.get(Calendar.YEAR)
        val cm = cal.get(Calendar.MONTH)
        members.count {
            val mc = Calendar.getInstance().apply { timeInMillis = it.startDate }
            mc.get(Calendar.YEAR) == cy && mc.get(Calendar.MONTH) == cm
        }
    }
    val recentActivities = remember(payments, members, profile.expiringSoonDays, hideMoney, profile.currencySymbol) {
        val items = mutableListOf<RecentActItem>()
        payments.take(3).forEach { p ->
            items.add(
                RecentActItem(
                    title = "Payment Received",
                    sub = "${p.memberName} • ${GymChiefFormatters.currency(p.amount, profile.currencySymbol, hideMoney)}",
                    ts = p.paymentDate,
                    isExpiry = false
                )
            )
        }
        val winDays = profile.expiringSoonDays.coerceAtLeast(1)
        members.filter { GymChiefFormatters.daysUntil(it.expiryDate) in 0..winDays }.take(2).forEach { m ->
            val df = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            items.add(
                RecentActItem(
                    title = "Membership Expiry",
                    sub = "${m.fullName} • ${df.format(Date(m.expiryDate))}",
                    ts = m.expiryDate - 1000L,
                    isExpiry = true
                )
            )
        }
        members.sortedByDescending { it.startDate }.take(2).forEach { m ->
            items.add(
                RecentActItem(
                    title = "New Member Added",
                    sub = m.fullName,
                    ts = m.startDate,
                    isExpiry = false
                )
            )
        }
        items.sortedByDescending { it.ts }.take(3)
    }

    val waEnabled = profile.notifyExpiring

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF060B05), Color(0xFF030503), Color(0xFF040604))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header: Hamburger + Dashboard + Welcome back, Owner! + OWNER ONLY badge + Profile circle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.testTag("home_menu_button")
                ) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Open menu", tint = GcLime, modifier = Modifier.size(28.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dashboard",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Welcome back, Owner!",
                        fontSize = 11.5.sp,
                        color = c.textSecondary,
                        maxLines = 1
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = GcLime.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, GcLime.copy(alpha = 0.62f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onToggleReveal)
                        .testTag("owner_only_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = "Owner only", tint = GcLime, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "OWNER ONLY",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GcLime,
                            letterSpacing = 0.4.sp
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .clickable(onClick = onOpenProfile)
                        .testTag("home_gym_avatar")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Person, contentDescription = "Gym profile", tint = Color.White, modifier = Modifier.size(21.dp))
                    }
                }
            }

            // Row 1: Total Members (neon green ring) & Total Collection (orange coin ring)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 520.dp
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        BigKpiCard(
                            title = "Total Members",
                            value = stats.totalMembers.toString(),
                            sub = "↑ +$newMembersThisMonth this month",
                            icon = Icons.Rounded.Groups,
                            ringColor = GcLime,
                            ringBg = Color(0xFF0E1A06),
                            bgBrush = Brush.linearGradient(listOf(Color(0xFF1A290D), Color(0xFF0B1008))),
                            borderColor = GcLime.copy(alpha = 0.36f),
                            onClick = onOpenMembersAll,
                            modifier = Modifier.weight(1f).testTag("kpi_total_members")
                        )
                        BigKpiCard(
                            title = "Total Collection",
                            value = GymChiefFormatters.currency(totalCollectedAll, profile.currencySymbol, hideMoney),
                            sub = if (stats.collectedLastMonth > 0.0) {
                                "${if (trendPct >= 0) "↑ +" else "↓ "}$trendPct% this month"
                            } else {
                                "↑ ${GymChiefFormatters.currency(stats.collectedThisMonth, profile.currencySymbol, hideMoney)} this month"
                            },
                            icon = Icons.Rounded.Paid,
                            ringColor = GcOrange,
                            ringBg = Color(0xFF261305),
                            bgBrush = Brush.linearGradient(listOf(Color(0xFF331B08), Color(0xFF100C07))),
                            borderColor = GcOrange.copy(alpha = 0.44f),
                            onClick = onOpenMoney,
                            modifier = Modifier.weight(1f).testTag("kpi_total_collection")
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        BigKpiCard(
                            title = "Total Members",
                            value = stats.totalMembers.toString(),
                            sub = "↑ +$newMembersThisMonth this month",
                            icon = Icons.Rounded.Groups,
                            ringColor = GcLime,
                            ringBg = Color(0xFF0E1A06),
                            bgBrush = Brush.linearGradient(listOf(Color(0xFF1A290D), Color(0xFF0B1008))),
                            borderColor = GcLime.copy(alpha = 0.36f),
                            onClick = onOpenMembersAll,
                            modifier = Modifier.fillMaxWidth().testTag("kpi_total_members")
                        )
                        BigKpiCard(
                            title = "Total Collection",
                            value = GymChiefFormatters.currency(totalCollectedAll, profile.currencySymbol, hideMoney),
                            sub = if (stats.collectedLastMonth > 0.0) {
                                "${if (trendPct >= 0) "↑ +" else "↓ "}$trendPct% this month"
                            } else {
                                "↑ ${GymChiefFormatters.currency(stats.collectedThisMonth, profile.currencySymbol, hideMoney)} this month"
                            },
                            icon = Icons.Rounded.Paid,
                            ringColor = GcOrange,
                            ringBg = Color(0xFF261305),
                            bgBrush = Brush.linearGradient(listOf(Color(0xFF331B08), Color(0xFF100C07))),
                            borderColor = GcOrange.copy(alpha = 0.44f),
                            onClick = onOpenMoney,
                            modifier = Modifier.fillMaxWidth().testTag("kpi_total_collection")
                        )
                    }
                }
            }

            // Row 2: Pending Fees (red) & Upcoming Expiry (purple)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 520.dp
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        AlertSummaryCard(
                            title = "Pending Fees",
                            value = GymChiefFormatters.currency(stats.duesTotal, profile.currencySymbol, hideMoney),
                            valueColor = Color(0xFFFF7178),
                            icon = Icons.Rounded.Schedule,
                            iconTint = Color(0xFF200507),
                            iconBg = GcRedSolid,
                            circleIcon = true,
                            bgBrush = Brush.linearGradient(listOf(Color(0xFF3F1013), Color(0xFF180A0B))),
                            borderColor = GcRed.copy(alpha = 0.38f),
                            btnLabel = "View Details →",
                            btnBrush = Brush.horizontalGradient(listOf(Color(0xFFE23B45), Color(0xFFB5202B))),
                            onClick = onOpenDues,
                            modifier = Modifier.weight(1f).testTag("alert_pending_fees")
                        )
                        AlertSummaryCard(
                            title = "Upcoming Expiry",
                            value = "${stats.endingSoonMembers} ${if (stats.endingSoonMembers == 1) "Member" else "Members"}",
                            valueColor = Color.White,
                            icon = Icons.Rounded.CalendarMonth,
                            iconTint = Color(0xFFB496FF),
                            iconBg = GcPurple.copy(alpha = 0.28f),
                            circleIcon = false,
                            bgBrush = Brush.linearGradient(listOf(Color(0xFF2D1654), Color(0xFF110C20))),
                            borderColor = GcPurple.copy(alpha = 0.44f),
                            btnLabel = "View List →",
                            btnBrush = Brush.horizontalGradient(listOf(Color(0xFF703FF0), Color(0xFF4B21B8))),
                            onClick = onOpenMembersExpiring,
                            modifier = Modifier.weight(1f).testTag("alert_upcoming_expiry")
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AlertSummaryCard(
                            title = "Pending Fees",
                            value = GymChiefFormatters.currency(stats.duesTotal, profile.currencySymbol, hideMoney),
                            valueColor = Color(0xFFFF7178),
                            icon = Icons.Rounded.Schedule,
                            iconTint = Color(0xFF200507),
                            iconBg = GcRedSolid,
                            circleIcon = true,
                            bgBrush = Brush.linearGradient(listOf(Color(0xFF3F1013), Color(0xFF180A0B))),
                            borderColor = GcRed.copy(alpha = 0.38f),
                            btnLabel = "View Details →",
                            btnBrush = Brush.horizontalGradient(listOf(Color(0xFFE23B45), Color(0xFFB5202B))),
                            onClick = onOpenDues,
                            modifier = Modifier.fillMaxWidth().testTag("alert_pending_fees")
                        )
                        AlertSummaryCard(
                            title = "Upcoming Expiry",
                            value = "${stats.endingSoonMembers} ${if (stats.endingSoonMembers == 1) "Member" else "Members"}",
                            valueColor = Color.White,
                            icon = Icons.Rounded.CalendarMonth,
                            iconTint = Color(0xFFB496FF),
                            iconBg = GcPurple.copy(alpha = 0.28f),
                            circleIcon = false,
                            bgBrush = Brush.linearGradient(listOf(Color(0xFF2D1654), Color(0xFF110C20))),
                            borderColor = GcPurple.copy(alpha = 0.44f),
                            btnLabel = "View List →",
                            btnBrush = Brush.horizontalGradient(listOf(Color(0xFF703FF0), Color(0xFF4B21B8))),
                            onClick = onOpenMembersExpiring,
                            modifier = Modifier.fillMaxWidth().testTag("alert_upcoming_expiry")
                        )
                    }
                }
            }

            // Row 3: 4 Vibrant Gradient Shortcut Cards
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val fourWide = maxWidth >= 520.dp
                if (fourWide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        ShortcutCard("Add\nMember", Icons.Rounded.PersonAddAlt1, Color(0xFF9CFF28), Brush.verticalGradient(listOf(Color(0xCC5AAE12), Color(0xEB152E05))), GcLime.copy(alpha = 0.54f), false, onAddMember, Modifier.weight(1f).testTag("home_add_member_button"))
                        ShortcutCard("Add\nFees", Icons.Rounded.AccountBalanceWallet, Color(0xFFFFA22B), Brush.verticalGradient(listOf(Color(0xD9DC7414), Color(0xF0461B04))), GcOrange.copy(alpha = 0.56f), false, onRecordPayment, Modifier.weight(1f).testTag("home_record_payment_button"))
                        ShortcutCard("Members", Icons.Rounded.Groups, Color(0xFF9CFF28), Brush.verticalGradient(listOf(Color(0xCC528410), Color(0xF0132406))), GcLime.copy(alpha = 0.46f), false, onOpenMembersAll, Modifier.weight(1f).testTag("sc_members_button"))
                        ShortcutCard("WhatsApp\nReminders", Icons.Rounded.Chat, Color.White, Brush.verticalGradient(listOf(Color(0xD96830C0), Color(0xF21D0B3A))), GcPurple.copy(alpha = 0.58f), true, onOpenReminders, Modifier.weight(1f).testTag("sc_wa_reminders"))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            ShortcutCard("Add\nMember", Icons.Rounded.PersonAddAlt1, Color(0xFF9CFF28), Brush.verticalGradient(listOf(Color(0xCC5AAE12), Color(0xEB152E05))), GcLime.copy(alpha = 0.54f), false, onAddMember, Modifier.weight(1f).testTag("home_add_member_button"))
                            ShortcutCard("Add\nFees", Icons.Rounded.AccountBalanceWallet, Color(0xFFFFA22B), Brush.verticalGradient(listOf(Color(0xD9DC7414), Color(0xF0461B04))), GcOrange.copy(alpha = 0.56f), false, onRecordPayment, Modifier.weight(1f).testTag("home_record_payment_button"))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            ShortcutCard("Members", Icons.Rounded.Groups, Color(0xFF9CFF28), Brush.verticalGradient(listOf(Color(0xCC528410), Color(0xF0132406))), GcLime.copy(alpha = 0.46f), false, onOpenMembersAll, Modifier.weight(1f).testTag("sc_members_button"))
                            ShortcutCard("WhatsApp\nReminders", Icons.Rounded.Chat, Color.White, Brush.verticalGradient(listOf(Color(0xD96830C0), Color(0xF21D0B3A))), GcPurple.copy(alpha = 0.58f), true, onOpenReminders, Modifier.weight(1f).testTag("sc_wa_reminders"))
                        }
                    }
                }
            }

            // Row 4: Recent Activity + WhatsApp Automation
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val splitWide = maxWidth >= 600.dp
                if (splitWide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        RecentActivityCard(recentActivities, onOpenMoney, onAddMember, Modifier.weight(1.32f))
                        WhatsAppAutoCard(waEnabled, stats.duesCount, profile.expiringSoonDays, onToggleWaAuto, onOpenReminders, Modifier.weight(0.95f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        RecentActivityCard(recentActivities, onOpenMoney, onAddMember, Modifier.fillMaxWidth())
                        WhatsAppAutoCard(waEnabled, stats.duesCount, profile.expiringSoonDays, onToggleWaAuto, onOpenReminders, Modifier.fillMaxWidth())
                    }
                }
            }

            // Bottom Security & Backup Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0C100B),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = GcLime, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Safe & secure", fontSize = 11.sp, color = c.textSecondary)
                    }
                    Box(modifier = Modifier.width(1.dp).height(18.dp).background(Color.White.copy(alpha = 0.16f)))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(onClick = onOpenBackup).testTag("security_backup_btn")
                    ) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = GcLime, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Auto Backup", fontSize = 11.sp, color = c.textSecondary)
                    }
                    Box(modifier = Modifier.width(1.dp).height(18.dp).background(Color.White.copy(alpha = 0.16f)))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = GcLime, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(color = c.textSecondary)) { append("by ") }
                                withStyle(SpanStyle(color = GcLime, fontWeight = FontWeight.Bold)) { append("GymChief") }
                            },
                            fontSize = 11.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun BigKpiCard(
    title: String,
    value: String,
    sub: String,
    icon: ImageVector,
    ringColor: Color,
    ringBg: Color,
    bgBrush: Brush,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = GcTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(ringBg)
                    .border(2.5.dp, ringColor.copy(alpha = 0.78f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = ringColor, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 13.sp, color = c.textSecondary, fontWeight = FontWeight.Medium)
                Text(value, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, letterSpacing = (-0.8).sp)
                Text(sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GcLime)
            }
        }
    }
}

@Composable
private fun AlertSummaryCard(
    title: String,
    value: String,
    valueColor: Color,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    circleIcon: Boolean,
    bgBrush: Brush,
    borderColor: Color,
    btnLabel: String,
    btnBrush: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = GcTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(if (circleIcon) CircleShape else RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 12.5.sp, color = c.textSecondary)
                Text(value, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(11.dp))
                    .background(btnBrush)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(btnLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ShortcutCard(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    bgBrush: Brush,
    borderColor: Color,
    waBadge: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 128.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (waBadge) {
                Box(
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(GcWaGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(23.dp))
                }
            } else {
                Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )
            Spacer(Modifier.height(4.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun RecentActivityCard(
    items: List<RecentActItem>,
    onViewAll: () -> Unit,
    onAddMember: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = GcTheme.colors
    val timeFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0E130D),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.BarChart, contentDescription = null, tint = GcLime, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Recent Activity", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Text(
                    text = "View All →",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = GcLime,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onViewAll).padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            if (items.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "No activity yet. Add your first member or payment to see live activity.",
                        fontSize = 12.5.sp,
                        color = c.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onAddMember,
                        border = BorderStroke(1.dp, GcLime.copy(alpha = 0.5f))
                    ) {
                        Text("+ Add Member", color = GcLime, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                items.forEachIndexed { idx, act ->
                    if (idx > 0) HorizontalDivider(color = c.divider, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (act.isExpiry) GcTeal else Color(0xFF7CE818)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (act.isExpiry) Icons.Rounded.CalendarMonth else Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color(0xFF0A1604),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(act.title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(act.sub, fontSize = 11.5.sp, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(timeFmt.format(Date(act.ts)), fontSize = 10.5.sp, color = c.textMuted, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun WhatsAppAutoCard(
    enabled: Boolean,
    duesCount: Int,
    daysBefore: Int,
    onToggle: (Boolean) -> Unit,
    onOpenReminders: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0E130D),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(GcWaGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(9.dp))
                Text("WhatsApp Automation", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF36C820),
                        uncheckedThumbColor = Color.LightGray,
                        uncheckedTrackColor = Color(0xFF2B3228)
                    ),
                    modifier = Modifier.testTag("home_wa_auto_toggle")
                )
            }
            Spacer(Modifier.height(10.dp))
            WaCheckRow("Fees Due Reminder${if (duesCount > 0) " ($duesCount)" else ""}")
            Spacer(Modifier.height(8.dp))
            WaCheckRow("Membership Expiry Reminder (${daysBefore}d)")
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            if (enabled) listOf(Color(0x662C580A), Color(0x88142A06))
                            else listOf(Color(0x33F59224), Color(0x33331A04))
                        )
                    )
                    .border(1.dp, if (enabled) GcLime.copy(alpha = 0.48f) else GcOrange.copy(alpha = 0.48f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenReminders)
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .testTag("home_wa_status_box"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = if (enabled) GcLime else GcOrange, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (enabled) "Automatic WhatsApp\nreminders are active!"
                    else "Automation paused —\ntap to open reminders & setup",
                    color = if (enabled) GcLime else GcOrange,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun WaCheckRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(21.dp).clip(CircleShape).background(GcLime),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = GcOnLime, modifier = Modifier.size(13.dp))
        }
        Spacer(Modifier.width(9.dp))
        Text(text, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Medium)
    }
}
