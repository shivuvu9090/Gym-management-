package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.GymProfileEntity
import com.example.data.local.PaymentEntity
import com.example.ui.components.*
import com.example.ui.theme.GcTheme
import com.example.util.GymChiefFormatters
import com.example.util.GymChiefIntents
import com.example.util.PeriodFilter

@Composable
fun GcMoneyScreen(
    profile: GymProfileEntity,
    payments: List<PaymentEntity>,
    selectedPeriod: PeriodFilter,
    onSelectPeriod: (PeriodFilter) -> Unit,
    onRecordPayment: () -> Unit,
    onOpenDues: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenExpenses: () -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit,
    onOpenGuide: () -> Unit
) {
    val c = GcTheme.colors
    val context = LocalContext.current
    var showHelp by remember { mutableStateOf(false) }

    val (start, end) = remember(selectedPeriod) { GymChiefFormatters.periodBounds(selectedPeriod) }
    val filtered = remember(payments, start, end) { payments.filter { it.paymentDate in start..end } }
    val totalCollected = remember(filtered) { filtered.sumOf { it.amount } }
    val rangeText = GymChiefFormatters.dateRangeLabel(start, end, includeYear = false)

    Box(modifier = Modifier.fillMaxSize().background(c.background)) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            GcTopBar(
                title = "Money",
                showHelp = profile.showHelpButtons,
                helpHighlighted = true,
                onHelpClick = { showHelp = true }
            )

            // Quick shortcuts: Dues | Reports | Expenses (exact screenshot layout)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GcFilterChip(label = "Dues", selected = false, leadingIcon = Icons.Outlined.AccountBalanceWallet, onClick = onOpenDues)
                GcFilterChip(label = "Reports", selected = false, leadingIcon = Icons.Outlined.BarChart, onClick = onOpenReports)
                if (profile.featureExpenses) {
                    GcFilterChip(label = "Expenses", selected = false, leadingIcon = Icons.Outlined.ReceiptLong, onClick = onOpenExpenses)
                }
            }

            Spacer(Modifier.height(12.dp))
            PeriodChipsRow(selected = selectedPeriod, onSelect = onSelectPeriod)
            Spacer(Modifier.height(16.dp))

            // Collected Summary Card
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                GcCard(contentPadding = PaddingValues(18.dp)) {
                    Text("Collected", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = GymChiefFormatters.currency(totalCollected, profile.currencySymbol),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp),
                        color = c.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${filtered.size} payments · $rangeText",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textMuted
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    GcEmptyState(
                        icon = Icons.Outlined.ReceiptLong,
                        title = "No payments in this period",
                        subtitle = "Payments you record will be listed here.",
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { p ->
                        GcCard(contentPadding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(CircleShape).background(c.oliveIconBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Payments, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.memberName, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                    Text(
                                        "${p.method} · ${GymChiefFormatters.shortDate(p.paymentDate)} · #${p.receiptNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        GymChiefFormatters.currency(p.amount, profile.currencySymbol),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.accent
                                    )
                                    Row {
                                        IconButton(onClick = {
                                            val receipt = buildString {
                                                appendLine("${profile.gymName} — Payment Receipt")
                                                appendLine("Receipt: ${p.receiptNumber}")
                                                appendLine("Member: ${p.memberName}")
                                                appendLine("Amount: ${GymChiefFormatters.currency(p.amount, profile.currencySymbol)}")
                                                appendLine("Method: ${p.method}")
                                                appendLine("Date: ${GymChiefFormatters.shortDate(p.paymentDate)}")
                                                if (p.balanceAfter > 0) appendLine("Balance due: ${GymChiefFormatters.currency(p.balanceAfter, profile.currencySymbol)}")
                                                if (profile.receiptFooter.isNotBlank()) appendLine(profile.receiptFooter)
                                            }
                                            GymChiefIntents.shareText(context, receipt, "Share receipt")
                                        }) {
                                            Icon(Icons.Outlined.Share, contentDescription = "Share receipt", tint = c.textSecondary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeletePayment(p) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete payment", tint = c.textMuted, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onRecordPayment,
            shape = RoundedCornerShape(16.dp),
            containerColor = c.accent,
            contentColor = c.onAccent,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .testTag("money_add_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Record payment")
        }
    }

    if (showHelp) {
        GcHelpBottomSheet(
            topic = MoneyHelpTopic,
            initialLanguage = profile.language,
            onDismiss = { showHelp = false },
            onReadGuide = { showHelp = false; onOpenGuide() }
        )
    }
}
