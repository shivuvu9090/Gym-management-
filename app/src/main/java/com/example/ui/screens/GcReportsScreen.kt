package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ExpenseEntity
import com.example.data.local.GymProfileEntity
import com.example.data.local.MemberEntity
import com.example.data.local.PaymentEntity
import com.example.ui.components.*
import com.example.ui.theme.GcTheme
import com.example.util.GymChiefFormatters
import com.example.util.PeriodFilter

@Composable
fun GcReportsScreen(
    profile: GymProfileEntity,
    members: List<MemberEntity>,
    payments: List<PaymentEntity>,
    expenses: List<ExpenseEntity>,
    selectedPeriod: PeriodFilter,
    onSelectPeriod: (PeriodFilter) -> Unit,
    onBack: () -> Unit,
    onOpenDues: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenMembers: () -> Unit,
    onOpenGuide: () -> Unit
) {
    val c = GcTheme.colors
    var showHelp by remember { mutableStateOf(false) }
    var revenueDetailOpen by remember { mutableStateOf(false) }

    val (start, end) = remember(selectedPeriod) { GymChiefFormatters.periodBounds(selectedPeriod) }
    val periodPayments = remember(payments, start, end) { payments.filter { it.paymentDate in start..end } }
    val periodExpenses = remember(expenses, start, end) { expenses.filter { it.expenseDate in start..end } }
    val newMembers = remember(members, start, end) { members.count { it.joiningDate in start..end } }
    val activeNow = remember(members) { members.count { GymChiefFormatters.daysUntil(it.expiryDate) >= 0 } }
    val duesMembers = remember(members) { members.filter { it.pendingAmount > 0 } }

    val revenue = periodPayments.sumOf { it.amount }
    val expenseTotal = periodExpenses.sumOf { it.amount }
    val profit = revenue - expenseTotal
    val duesTotal = duesMembers.sumOf { it.pendingAmount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
    ) {
        GcTopBar(
            title = "Reports",
            onBack = onBack,
            showHelp = profile.showHelpButtons,
            helpHighlighted = true,
            onHelpClick = { showHelp = true }
        )

        PeriodChipsRow(selected = selectedPeriod, onSelect = onSelectPeriod)
        Spacer(Modifier.height(14.dp))

        Text(
            text = GymChiefFormatters.dateRangeLabel(start, end, includeYear = true),
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ReportSummaryCard(
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                title = "Net revenue",
                value = GymChiefFormatters.currency(revenue, profile.currencySymbol),
                subtitle = "${periodPayments.size} payments",
                onClick = { revenueDetailOpen = true }
            )
            ReportSummaryCard(
                icon = Icons.Outlined.AccountBalanceWallet,
                title = "Outstanding dues",
                value = GymChiefFormatters.currency(duesTotal, profile.currencySymbol),
                subtitle = "${duesMembers.size} members",
                onClick = onOpenDues
            )
            ReportSummaryCard(
                icon = Icons.Outlined.Groups,
                title = "Members report",
                value = "$newMembers new members",
                subtitle = "$activeNow active now",
                onClick = onOpenMembers
            )
            ReportSummaryCard(
                icon = Icons.Outlined.Savings,
                title = "Profit",
                value = GymChiefFormatters.currency(profit, profile.currencySymbol),
                subtitle = "Expenses ${GymChiefFormatters.currency(expenseTotal, profile.currencySymbol)}",
                onClick = onOpenExpenses
            )
        }
    }

    if (revenueDetailOpen) {
        val byMethod = periodPayments.groupBy { it.method }.mapValues { it.value.sumOf { p -> p.amount } }
        AlertDialog(
            onDismissRequest = { revenueDetailOpen = false },
            containerColor = c.sheet,
            title = { Text("Revenue breakdown", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (byMethod.isEmpty()) {
                        Text("No payments recorded in this period.", color = c.textSecondary)
                    } else {
                        byMethod.forEach { (method, total) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(method, color = c.textSecondary)
                                Text(GymChiefFormatters.currency(total, profile.currencySymbol), color = c.accent)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                LimePrimaryButton(text = "Done", onClick = { revenueDetailOpen = false })
            }
        )
    }

    if (showHelp) {
        GcHelpBottomSheet(
            topic = ReportsHelpTopic,
            initialLanguage = profile.language,
            onDismiss = { showHelp = false },
            onReadGuide = { showHelp = false; onOpenGuide() }
        )
    }
}

@Composable
private fun ReportSummaryCard(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val c = GcTheme.colors
    GcCard(onClick = onClick, contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(icon, contentDescription = title, tint = c.accent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                Spacer(Modifier.height(2.dp))
                Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp), color = c.textPrimary)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textMuted)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.textMuted)
        }
    }
}
