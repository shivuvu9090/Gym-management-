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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.GymSettings
import com.example.data.model.Member
import com.example.data.model.Payment
import com.example.data.model.PaymentMethod
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GymCard
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnTealDark
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.ExportUtils
import com.example.util.Formatters
import com.example.util.WhatsappClient
import java.util.Calendar

enum class PaymentPeriod(val label: String) {
    ALL("All"),
    DAILY("Today"),
    MONTHLY("This Month"),
    YEARLY("This Year")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentsScreen(
    settings: GymSettings,
    members: List<Member>,
    payments: List<Payment>,
    openRecordOnLaunch: Boolean,
    onClearRecordOnLaunch: () -> Unit,
    onRecordPayment: (Member, Double, PaymentMethod, String) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var period by remember { mutableStateOf(PaymentPeriod.ALL) }
    var showRecordDialog by remember(openRecordOnLaunch) { mutableStateOf(openRecordOnLaunch) }
    var receiptPayment by remember { mutableStateOf<Payment?>(null) }

    val filtered = remember(payments, search, period) {
        val nowCal = Calendar.getInstance()
        val todayKey = Formatters.formatDateKey(nowCal.timeInMillis)
        val monthKey = Formatters.formatMonthYearKey(nowCal.timeInMillis)
        val yearStr = nowCal.get(Calendar.YEAR).toString()

        payments.filter { p ->
            val matchSearch = search.isBlank() ||
                p.memberName.contains(search, ignoreCase = true) ||
                p.receiptNumber.contains(search, ignoreCase = true)
            val matchPeriod = when (period) {
                PaymentPeriod.ALL -> true
                PaymentPeriod.DAILY -> Formatters.formatDateKey(p.paymentDate) == todayKey
                PaymentPeriod.MONTHLY -> Formatters.formatMonthYearKey(p.paymentDate) == monthKey
                PaymentPeriod.YEARLY -> Formatters.formatDateKey(p.paymentDate).startsWith(yearStr)
            }
            matchSearch && matchPeriod
        }.sortedByDescending { it.paymentDate }
    }

    val totalCollected = filtered.sumOf { it.amount }
    val totalPending = members.sumOf { it.pendingAmount }

    Scaffold(
        containerColor = CharcoalBase,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showRecordDialog = true },
                containerColor = TealPrimary,
                contentColor = OnTealDark,
                modifier = Modifier.testTag("record_payment_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Record Payment")
            }
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GymCard(highlighted = true, modifier = Modifier.weight(1f)) {
                    Text("Collected (${period.label})", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        Formatters.formatInr(totalCollected),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = StatusSuccess
                    )
                }
                GymCard(modifier = Modifier.weight(1f)) {
                    Text("Total Pending", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        Formatters.formatInr(totalPending),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = StatusWarning
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Filter by member or receipt #") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TealPrimary) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PaymentPeriod.entries) { p ->
                    FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p.label) })
                }
            }
            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.Payments,
                    title = "No Payments Yet",
                    description = "Payments are only marked paid when an actual transaction is recorded here.",
                    actionLabel = "Record Payment",
                    onAction = { showRecordDialog = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { p ->
                        GymCard(onClick = { receiptPayment = p }, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.memberName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${p.receiptNumber} · ${p.method.replace("_", " ")}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = TealBright
                                    )
                                    Text(
                                        "${Formatters.formatDateTime(p.paymentDate)} · Bal: ${Formatters.formatInr(p.balanceAfter)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextTertiary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        Formatters.formatInr(p.amount),
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = StatusSuccess,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(Icons.Outlined.ReceiptLong, contentDescription = "Open receipt", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecordDialog) {
        val membersWithDue = members.filter { it.pendingAmount > 0.0 }
        var pickedMember by remember { mutableStateOf(membersWithDue.firstOrNull() ?: members.firstOrNull()) }
        var memberMenu by remember { mutableStateOf(false) }
        var amountText by remember { mutableStateOf(pickedMember?.pendingAmount?.toInt()?.toString() ?: "") }
        var notes by remember { mutableStateOf("") }
        var method by remember { mutableStateOf(PaymentMethod.UPI) }

        AlertDialog(
            onDismissRequest = {
                showRecordDialog = false
                onClearRecordOnLaunch()
            },
            title = { Text("Record Fee Payment") },
            text = {
                if (membersWithDue.isEmpty()) {
                    Text("No members currently have pending balances.", color = TextSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExposedDropdownMenuBox(expanded = memberMenu, onExpandedChange = { memberMenu = it }) {
                            OutlinedTextField(
                                value = pickedMember?.let { "${it.fullName} (Due ${Formatters.formatInr(it.pendingAmount)})" } ?: "Select member",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Member *") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberMenu) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = memberMenu, onDismissRequest = { memberMenu = false }) {
                                membersWithDue.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text("${m.fullName} · Due ${Formatters.formatInr(m.pendingAmount)}") },
                                        onClick = {
                                            pickedMember = m
                                            amountText = m.pendingAmount.toInt().toString()
                                            memberMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Payment Amount (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(PaymentMethod.entries) { m ->
                                FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.label) })
                            }
                        }
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / UTR Ref") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                if (membersWithDue.isNotEmpty()) {
                    Button(
                        onClick = {
                            val m = pickedMember ?: return@Button
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (amt > 0.0) {
                                onRecordPayment(m, amt, method, notes)
                                showRecordDialog = false
                                onClearRecordOnLaunch()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = OnTealDark)
                    ) { Text("Record Payment") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecordDialog = false; onClearRecordOnLaunch() }) { Text("Close") }
            }
        )
    }

    if (receiptPayment != null) {
        val p = receiptPayment!!
        val member = members.firstOrNull { it.id == p.memberId }
        AlertDialog(
            onDismissRequest = { receiptPayment = null },
            title = { Text("Receipt ${p.receiptNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Gym: ${settings.gymName}", style = MaterialTheme.typography.titleSmall, color = TealBright)
                    Text("Member: ${p.memberName}")
                    Text("Amount: ${Formatters.formatInr(p.amount)}", color = StatusSuccess, fontWeight = FontWeight.Bold)
                    Text("Method: ${p.method.replace("_", " ")}")
                    Text("Date: ${Formatters.formatDateTime(p.paymentDate)}")
                    Text("Balance After: ${Formatters.formatInr(p.balanceAfter)}")
                    if (p.notes.isNotBlank()) Text("Notes: ${p.notes}")
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val file = ExportUtils.createReceiptPdf(context, settings, p, member)
                            val upiLink = if (p.balanceAfter > 0.0) {
                                WhatsappClient.buildUpiPayLink(
                                    upiId = settings.upiId,
                                    payeeName = settings.upiPayeeName.ifBlank { settings.gymName },
                                    amount = p.balanceAfter,
                                    note = "${settings.gymName} - ${p.memberName} (${p.receiptNumber})"
                                )
                            } else ""
                            val caption = buildString {
                                append("Receipt from ${settings.gymName}\n")
                                append("Member: ${p.memberName}\n")
                                append("Receipt: ${p.receiptNumber}\n")
                                append("Paid: ${Formatters.formatInr(p.amount)} (${p.method.replace("_", " ")})\n")
                                append("Balance Due: ${Formatters.formatInr(p.balanceAfter)}")
                                if (upiLink.isNotBlank()) {
                                    append("\n\nPay Balance via UPI (${settings.upiId.trim()}):\n$upiLink")
                                }
                            }
                            WhatsappClient.sharePdfOnWhatsApp(context, file, member?.phone ?: "", caption)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess, contentColor = OnTealDark),
                        modifier = Modifier.fillMaxWidth().testTag("share_receipt_whatsapp_btn")
                    ) {
                        Icon(Icons.Outlined.Message, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (p.balanceAfter > 0.0 && settings.upiId.isNotBlank()) "WhatsApp Receipt + Pay Link"
                            else "Send Receipt on WhatsApp",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val file = ExportUtils.createReceiptPdf(context, settings, p, member)
                                ExportUtils.shareFile(context, file, "application/pdf", "Share PDF Receipt")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                val file = ExportUtils.createReceiptPdf(context, settings, p, member)
                                ExportUtils.printPdfFile(context, file, "Receipt_${p.receiptNumber}")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Print")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { receiptPayment = null }) { Text("Done") } }
        )
    }
}
