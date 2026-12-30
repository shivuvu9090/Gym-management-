package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntity
import com.example.data.local.GymProfileEntity
import com.example.data.local.PaymentEntity
import com.example.ui.components.*
import com.example.ui.theme.GcTheme
import com.example.util.GymChiefFormatters
import com.example.util.PeriodFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GcExpensesScreen(
    profile: GymProfileEntity,
    payments: List<PaymentEntity>,
    expenses: List<ExpenseEntity>,
    onBack: () -> Unit,
    onAddExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit
) {
    val c = GcTheme.colors
    var period by remember { mutableStateOf(PeriodFilter.THIS_MONTH) }
    var showAddSheet by remember { mutableStateOf(false) }

    val (start, end) = remember(period) { GymChiefFormatters.periodBounds(period) }
    val collected = remember(payments, start, end) { payments.filter { it.paymentDate in start..end }.sumOf { it.amount } }
    val filteredExpenses = remember(expenses, start, end) { expenses.filter { it.expenseDate in start..end } }
    val expTotal = remember(filteredExpenses) { filteredExpenses.sumOf { it.amount } }
    val profit = collected - expTotal

    Box(modifier = Modifier.fillMaxSize().background(c.background)) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            GcTopBar(title = "Expenses", onBack = onBack)

            PeriodChipsRow(
                selected = period,
                onSelect = { period = it },
                periods = listOf(PeriodFilter.THIS_MONTH, PeriodFilter.LAST_MONTH, PeriodFilter.THIS_YEAR, PeriodFilter.CUSTOM)
            )
            Spacer(Modifier.height(14.dp))

            // Collected / Expenses / Profit card (exact screenshot match)
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                GcCard(contentPadding = PaddingValues(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Collected", style = MaterialTheme.typography.bodyLarge, color = c.textSecondary)
                        Text(GymChiefFormatters.currency(collected, profile.currencySymbol), style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Expenses", style = MaterialTheme.typography.bodyLarge, color = c.textSecondary)
                        Text(GymChiefFormatters.currency(expTotal, profile.currencySymbol), style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = c.divider, thickness = 1.dp)
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Profit", style = MaterialTheme.typography.bodyLarge, color = c.textSecondary)
                        Text(
                            GymChiefFormatters.currency(profit, profile.currencySymbol),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (profit >= 0) c.statusActive else c.statusExpired
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (filteredExpenses.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    GcEmptyState(
                        icon = Icons.Outlined.ReceiptLong,
                        title = "No expenses in this period",
                        subtitle = "Add rent, salaries and bills to see your real profit.",
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredExpenses, key = { it.id }) { e ->
                        GcCard(contentPadding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(CircleShape).background(c.oliveIconBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(e.title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                    Text("${e.category} · ${GymChiefFormatters.shortDate(e.expenseDate)}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                                }
                                Text(
                                    GymChiefFormatters.currency(e.amount, profile.currencySymbol),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.statusExpired
                                )
                                IconButton(onClick = { onDeleteExpense(e) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete expense", tint = c.textMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddSheet = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Add expense", fontWeight = FontWeight.Bold) },
            shape = RoundedCornerShape(16.dp),
            containerColor = c.accent,
            contentColor = c.onAccent,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .navigationBarsPadding()
                .testTag("add_expense_fab")
        )
    }

    if (showAddSheet) {
        var title by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Rent") }
        var notes by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            containerColor = c.sheet,
            dragHandle = {
                Box(Modifier.padding(top = 12.dp, bottom = 10.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(c.textMuted))
            }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Add expense", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
                GcOutlinedTextField(value = title, onValueChange = { title = it; error = null }, label = "Expense title *")
                GcOutlinedTextField(value = amountText, onValueChange = { amountText = it; error = null }, label = "Amount (${profile.currencySymbol}) *", keyboardType = KeyboardType.Number)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Rent", "Salary", "Electricity", "Equipment", "Maintenance", "Other").forEach { cat ->
                        GcFilterChip(label = cat, selected = category == cat, brightSelected = true, onClick = { category = cat })
                    }
                }
                GcOutlinedTextField(value = notes, onValueChange = { notes = it }, label = "Notes (optional)")
                if (error != null) Text(error!!, style = MaterialTheme.typography.bodySmall, color = c.statusExpired)
                LimePrimaryButton(
                    text = "Save expense",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (title.isBlank() || amt <= 0.0) {
                            error = "Please enter title and valid amount."
                            return@LimePrimaryButton
                        }
                        onAddExpense(ExpenseEntity(title = title.trim(), category = category, amount = amt, expenseDate = System.currentTimeMillis(), notes = notes.trim()))
                        showAddSheet = false
                    }
                )
            }
        }
    }
}
