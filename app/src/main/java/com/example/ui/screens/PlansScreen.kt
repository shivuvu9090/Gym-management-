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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CardMembership
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.MembershipPlan
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GymCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnTealDark
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.Formatters

@Composable
fun PlansScreen(
    plans: List<MembershipPlan>,
    onSavePlan: (MembershipPlan, () -> Unit) -> Unit,
    onDeletePlan: (String) -> Unit,
    onAddStandardPlans: () -> Unit
) {
    var editing by remember { mutableStateOf<MembershipPlan?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<MembershipPlan?>(null) }

    Scaffold(
        containerColor = CharcoalBase,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showDialog = true },
                containerColor = TealPrimary,
                contentColor = OnTealDark,
                modifier = Modifier.testTag("add_plan_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add Membership Plan")
            }
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(16.dp)
        ) {
            if (plans.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.CardMembership,
                    title = "No Membership Plans",
                    description = "Create Monthly, 3 Months, 6 Months, 12 Months, or custom duration plans for Golds Gym Sindagi.",
                    actionLabel = "Create Custom Plan",
                    onAction = { editing = null; showDialog = true }
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onAddStandardPlans,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Quick-Add Standard Templates (1M / 3M / 6M / 12M)")
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(plans.sortedBy { it.durationDays }, key = { it.id }) { p ->
                        GymCard(highlighted = p.active, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(p.name, style = MaterialTheme.typography.titleLarge)
                                        Spacer(Modifier.width(8.dp))
                                        StatusPill(
                                            if (p.active) "Active" else "Inactive",
                                            if (p.active) StatusSuccess else TextTertiary,
                                            if (p.active) StatusSuccessContainer else CharcoalBase
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "${p.durationLabel} (${p.durationDays} days)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TealBright
                                    )
                                    if (p.description.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(p.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                Text(
                                    Formatters.formatInr(p.price),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = TealPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IconButton(onClick = { editing = p; showDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit Plan", tint = TealBright)
                                }
                                IconButton(onClick = { deleting = p }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Plan", tint = StatusError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf(editing?.name ?: "") }
        var daysText by remember { mutableStateOf(editing?.durationDays?.toString() ?: "30") }
        var label by remember { mutableStateOf(editing?.durationLabel ?: "1 Month") }
        var priceText by remember { mutableStateOf(editing?.price?.toInt()?.toString() ?: "") }
        var desc by remember { mutableStateOf(editing?.description ?: "") }
        var active by remember { mutableStateOf(editing?.active ?: true) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "New Membership Plan" else "Edit Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Plan Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = daysText,
                            onValueChange = { daysText = it.filter(Char::isDigit) },
                            label = { Text("Days *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Price (₹) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Active Plan")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val days = (daysText.toLongOrNull() ?: 30L).coerceIn(1L, 3650L)
                        val price = (priceText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                        if (name.trim().isNotEmpty()) {
                            onSavePlan(
                                (editing ?: MembershipPlan()).copy(
                                    name = name.trim(),
                                    durationDays = days,
                                    durationLabel = label.trim().ifBlank { "$days Days" },
                                    price = price,
                                    description = desc.trim(),
                                    active = active
                                )
                            ) { showDialog = false }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = OnTealDark)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }

    if (deleting != null) {
        ConfirmDeleteDialog(
            title = "Delete Plan",
            message = "Delete \"${deleting!!.name}\" from the plan catalog?",
            onConfirm = { onDeletePlan(deleting!!.id); deleting = null },
            onDismiss = { deleting = null }
        )
    }
}
