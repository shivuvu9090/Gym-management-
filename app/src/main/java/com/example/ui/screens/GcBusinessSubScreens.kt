package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.GcTheme
import com.example.util.GymChiefFormatters
import com.example.util.GymChiefIntents
import com.example.viewmodel.GymChiefViewModel

@Composable
fun GcDuesScreen(
    profile: GymProfileEntity,
    members: List<MemberEntity>,
    onBack: () -> Unit,
    onCollect: (MemberEntity) -> Unit
) {
    val c = GcTheme.colors
    val context = LocalContext.current
    val dues = remember(members) { members.filter { it.pendingAmount > 0.0 }.sortedByDescending { it.pendingAmount } }
    val total = dues.sumOf { it.pendingAmount }

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        GcTopBar("Dues", onBack = onBack)
        Box(Modifier.padding(horizontal = 16.dp)) {
            GcCard(contentPadding = PaddingValues(16.dp)) {
                Text("Total dues to collect", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                Text(GymChiefFormatters.currency(total, profile.currencySymbol), style = MaterialTheme.typography.headlineLarge, color = c.statusExpired)
                Text("${dues.size} members pending", style = MaterialTheme.typography.bodySmall, color = c.textMuted)
            }
        }
        Spacer(Modifier.height(12.dp))
        if (dues.isEmpty()) {
            GcEmptyState(Icons.Outlined.CheckCircleOutline, "All caught up!", "No member has pending dues right now.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(dues, key = { it.id }) { m ->
                    GcCard(contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(m.fullName, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                Text("${m.planName} · ${m.phone}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                            Text(GymChiefFormatters.currency(m.pendingAmount, profile.currencySymbol), style = MaterialTheme.typography.titleMedium, color = c.statusExpired)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LimePrimaryButton("Collect", onClick = { onCollect(m) }, modifier = Modifier.weight(1f))
                            DarkOutlinedButton(
                                text = "Remind",
                                icon = Icons.Outlined.Chat,
                                onClick = {
                                    val msg = "Hi ${m.fullName}, a fee balance of ${GymChiefFormatters.currency(m.pendingAmount, profile.currencySymbol)} is pending at ${profile.gymName}." +
                                        if (profile.upiId.isNotBlank()) " Pay via UPI: ${profile.upiId}" else ""
                                    GymChiefIntents.openWhatsApp(context, m.phone, msg, profile.countryCode)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GcRemindersScreen(
    profile: GymProfileEntity,
    members: List<MemberEntity>,
    onBack: () -> Unit
) {
    val c = GcTheme.colors
    val context = LocalContext.current
    val targets = remember(members, profile.expiringSoonDays) {
        members.filter { GymChiefFormatters.daysUntil(it.expiryDate) <= profile.expiringSoonDays || it.pendingAmount > 0 }
    }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        GcTopBar("Send reminders", onBack = onBack)
        if (targets.isEmpty()) {
            GcEmptyState(Icons.Outlined.NotificationsActive, "No reminders due", "Expiring plans and members with pending dues will appear here.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(targets, key = { it.id }) { m ->
                    val d = GymChiefFormatters.daysUntil(m.expiryDate)
                    GcCard(contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(m.fullName, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                Text(
                                    when {
                                        d < 0 -> "Expired ${-d}d ago"
                                        d <= profile.expiringSoonDays -> "Expires in $d days"
                                        else -> "Due ${GymChiefFormatters.currency(m.pendingAmount, profile.currencySymbol)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (d < 0) c.statusExpired else c.statusExpiring
                                )
                            }
                            LimePrimaryButton(
                                text = "WhatsApp",
                                icon = Icons.Outlined.Chat,
                                onClick = {
                                    val msg = "Hi ${m.fullName}, reminder from ${profile.gymName}: your ${m.planName} plan ${if (d < 0) "expired" else "ends"} on ${GymChiefFormatters.shortDate(m.expiryDate)}." +
                                        if (m.pendingAmount > 0) " Due: ${GymChiefFormatters.currency(m.pendingAmount, profile.currencySymbol)}." else "" +
                                        if (profile.sendQrWithReminders && profile.upiId.isNotBlank()) " UPI: ${profile.upiId}" else ""
                                    GymChiefIntents.openWhatsApp(context, m.phone, msg, profile.countryCode)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GcPlansScreen(vm: GymChiefViewModel, profile: GymProfileEntity, plans: List<MembershipPlanEntity>, onBack: () -> Unit) {
    val c = GcTheme.colors
    var showAdd by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            GcTopBar("Membership plans", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(plans, key = { it.id }) { p ->
                    GcCard(contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                Text("${p.durationDays} days${if (p.description.isNotBlank()) " · ${p.description}" else ""}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                            Text(GymChiefFormatters.currency(p.price, profile.currencySymbol), style = MaterialTheme.typography.titleMedium, color = c.accent)
                            IconButton(onClick = { vm.deletePlan(p) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete plan", tint = c.textMuted)
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true },
            shape = RoundedCornerShape(16.dp),
            containerColor = c.accent,
            contentColor = c.onAccent,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).navigationBarsPadding()
        ) { Icon(Icons.Rounded.Add, contentDescription = "Add plan") }
    }
    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var days by remember { mutableStateOf("30") }
        var price by remember { mutableStateOf("1000") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = c.sheet,
            title = { Text("Add membership plan", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GcOutlinedTextField(name, { name = it }, "Plan name")
                    GcOutlinedTextField(days, { days = it }, "Duration (days)", keyboardType = KeyboardType.Number)
                    GcOutlinedTextField(price, { price = it }, "Price (${profile.currencySymbol})", keyboardType = KeyboardType.Number)
                }
            },
            confirmButton = {
                LimePrimaryButton("Save", onClick = {
                    if (name.isNotBlank()) {
                        vm.savePlan(MembershipPlanEntity(name = name.trim(), durationDays = days.toIntOrNull()?.coerceAtLeast(1) ?: 30, price = price.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0))
                        showAdd = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel", color = c.textSecondary) } }
        )
    }
}

@Composable
fun GcGroupsScreen(vm: GymChiefViewModel, groups: List<MemberGroupEntity>, onBack: () -> Unit) {
    val c = GcTheme.colors
    var showAdd by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            GcTopBar("Member groups", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(groups, key = { it.id }) { g ->
                    GcCard(contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(g.name, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                if (g.description.isNotBlank()) Text(g.description, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                            IconButton(onClick = { vm.deleteGroup(g) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete group", tint = c.textMuted)
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true }, shape = RoundedCornerShape(16.dp), containerColor = c.accent, contentColor = c.onAccent,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).navigationBarsPadding()
        ) { Icon(Icons.Rounded.Add, contentDescription = "Add group") }
    }
    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false }, containerColor = c.sheet,
            title = { Text("New group", color = c.textPrimary) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { GcOutlinedTextField(name, { name = it }, "Group name"); GcOutlinedTextField(desc, { desc = it }, "Timing / note") } },
            confirmButton = { LimePrimaryButton("Save", onClick = { if (name.isNotBlank()) { vm.addGroup(MemberGroupEntity(name = name.trim(), description = desc.trim())); showAdd = false } }) },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel", color = c.textSecondary) } }
        )
    }
}

@Composable
fun GcTemplatesScreen(vm: GymChiefViewModel, templates: List<MessageTemplateEntity>, onBack: () -> Unit) {
    val c = GcTheme.colors
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            GcTopBar("Message templates", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(templates, key = { it.id }) { t ->
                    GcCard(contentPadding = PaddingValues(14.dp)) {
                        Text(t.title, style = MaterialTheme.typography.titleMedium, color = c.accent)
                        Spacer(Modifier.height(4.dp))
                        Text(t.body, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { GymChiefIntents.shareText(context, t.body, t.title) }) { Text("Share", color = c.accent) }
                            TextButton(onClick = { vm.deleteTemplate(t) }) { Text("Delete", color = c.textMuted) }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true }, shape = RoundedCornerShape(16.dp), containerColor = c.accent, contentColor = c.onAccent,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).navigationBarsPadding()
        ) { Icon(Icons.Rounded.Add, contentDescription = "Add template") }
    }
    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false }, containerColor = c.sheet,
            title = { Text("New template", color = c.textPrimary) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { GcOutlinedTextField(title, { title = it }, "Title"); GcOutlinedTextField(body, { body = it }, "Message body", singleLine = false) } },
            confirmButton = { LimePrimaryButton("Save", onClick = { if (title.isNotBlank() && body.isNotBlank()) { vm.saveTemplate(MessageTemplateEntity(title = title.trim(), body = body.trim())); showAdd = false } }) },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel", color = c.textSecondary) } }
        )
    }
}

@Composable
fun GcEnquiriesScreen(vm: GymChiefViewModel, enquiries: List<EnquiryEntity>, onBack: () -> Unit) {
    val c = GcTheme.colors
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            GcTopBar("Enquiries", onBack = onBack)
            if (enquiries.isEmpty()) {
                GcEmptyState(Icons.Outlined.PersonSearch, "No enquiries yet", "Save walk-in visitors and follow up on WhatsApp.")
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(enquiries, key = { it.id }) { e ->
                        GcCard(contentPadding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(e.fullName, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                    Text("${e.phone} · ${e.interest}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                                }
                                IconButton(onClick = { GymChiefIntents.openWhatsApp(context, e.phone, "Hi ${e.fullName}, thanks for visiting our gym! Let us know if you have any questions.") }) {
                                    Icon(Icons.Outlined.Chat, contentDescription = "WhatsApp enquiry", tint = c.accent)
                                }
                                IconButton(onClick = { vm.deleteEnquiry(e) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete enquiry", tint = c.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true }, shape = RoundedCornerShape(16.dp), containerColor = c.accent, contentColor = c.onAccent,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).navigationBarsPadding()
        ) { Icon(Icons.Rounded.Add, contentDescription = "Add enquiry") }
    }
    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var interest by remember { mutableStateOf("Monthly plan") }
        AlertDialog(
            onDismissRequest = { showAdd = false }, containerColor = c.sheet,
            title = { Text("Add enquiry", color = c.textPrimary) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { GcOutlinedTextField(name, { name = it }, "Name"); GcOutlinedTextField(phone, { phone = it }, "Phone", keyboardType = KeyboardType.Phone); GcOutlinedTextField(interest, { interest = it }, "Interested in") } },
            confirmButton = { LimePrimaryButton("Save", onClick = { if (name.isNotBlank() && phone.isNotBlank()) { vm.saveEnquiry(EnquiryEntity(fullName = name.trim(), phone = phone.trim(), interest = interest.trim())); showAdd = false } }) },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel", color = c.textSecondary) } }
        )
    }
}

@Composable
fun GcProductsScreen(vm: GymChiefViewModel, profile: GymProfileEntity, products: List<ProductEntity>, onBack: () -> Unit) {
    val c = GcTheme.colors
    var showAdd by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            GcTopBar("Products", onBack = onBack)
            if (products.isEmpty()) {
                GcEmptyState(Icons.Outlined.Storefront, "No products added", "Add protein, supplements, shakes or gym merchandise.")
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(products, key = { it.id }) { p ->
                        GcCard(contentPadding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                    Text("${p.category} · Stock: ${p.stock}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                                }
                                Text(GymChiefFormatters.currency(p.price, profile.currencySymbol), style = MaterialTheme.typography.titleMedium, color = c.accent)
                                IconButton(onClick = { vm.deleteProduct(p) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete product", tint = c.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true }, shape = RoundedCornerShape(16.dp), containerColor = c.accent, contentColor = c.onAccent,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).navigationBarsPadding()
        ) { Icon(Icons.Rounded.Add, contentDescription = "Add product") }
    }
    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }
        var stock by remember { mutableStateOf("10") }
        AlertDialog(
            onDismissRequest = { showAdd = false }, containerColor = c.sheet,
            title = { Text("Add product", color = c.textPrimary) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { GcOutlinedTextField(name, { name = it }, "Product name"); GcOutlinedTextField(price, { price = it }, "Price (${profile.currencySymbol})", keyboardType = KeyboardType.Number); GcOutlinedTextField(stock, { stock = it }, "Stock qty", keyboardType = KeyboardType.Number) } },
            confirmButton = { LimePrimaryButton("Save", onClick = { if (name.isNotBlank()) { vm.saveProduct(ProductEntity(name = name.trim(), price = price.toDoubleOrNull() ?: 0.0, stock = stock.toIntOrNull() ?: 0)); showAdd = false } }) },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel", color = c.textSecondary) } }
        )
    }
}

@Composable
fun GcWorkoutsScreen(vm: GymChiefViewModel, plans: List<WorkoutPlanEntity>, onBack: () -> Unit) {
    val c = GcTheme.colors
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            GcTopBar("Workout plans", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(plans, key = { it.id }) { p ->
                    GcCard(contentPadding = PaddingValues(14.dp)) {
                        Text(p.name, style = MaterialTheme.typography.titleMedium, color = c.accent)
                        Text("${p.level} · ${p.description}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        if (p.monday.isNotBlank()) Text("Mon: ${p.monday}", style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                        if (p.wednesday.isNotBlank()) Text("Wed: ${p.wednesday}", style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                        if (p.friday.isNotBlank()) Text("Fri: ${p.friday}", style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { GymChiefIntents.shareText(context, "${p.name}\nMon: ${p.monday}\nTue: ${p.tuesday}\nWed: ${p.wednesday}\nThu: ${p.thursday}\nFri: ${p.friday}\nSat: ${p.saturday}", "Share workout plan") }) {
                                Text("Share", color = c.accent)
                            }
                            TextButton(onClick = { vm.deleteWorkoutPlan(p) }) { Text("Delete", color = c.textMuted) }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true }, shape = RoundedCornerShape(16.dp), containerColor = c.accent, contentColor = c.onAccent,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).navigationBarsPadding()
        ) { Icon(Icons.Rounded.Add, contentDescription = "Add workout plan") }
    }
    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var mon by remember { mutableStateOf("") }
        var level by remember { mutableStateOf("Beginner") }
        AlertDialog(
            onDismissRequest = { showAdd = false }, containerColor = c.sheet,
            title = { Text("Add workout plan", color = c.textPrimary) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { GcOutlinedTextField(name, { name = it }, "Plan name"); GcOutlinedTextField(level, { level = it }, "Level"); GcOutlinedTextField(mon, { mon = it }, "Workout details", singleLine = false) } },
            confirmButton = { LimePrimaryButton("Save", onClick = { if (name.isNotBlank()) { vm.saveWorkoutPlan(WorkoutPlanEntity(name = name.trim(), level = level.trim(), description = "Custom plan", monday = mon.trim())); showAdd = false } }) },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel", color = c.textSecondary) } }
        )
    }
}

@Composable
fun GcDietsScreen(vm: GymChiefViewModel, plans: List<DietPlanEntity>, onBack: () -> Unit) {
    val c = GcTheme.colors
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            GcTopBar("Diet plans", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(plans, key = { it.id }) { p ->
                    GcCard(contentPadding = PaddingValues(14.dp)) {
                        Text(p.name, style = MaterialTheme.typography.titleMedium, color = c.accent)
                        Text("${p.goal} · ${p.calories} kcal/day", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        if (p.breakfast.isNotBlank()) Text("Breakfast: ${p.breakfast}", style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                        if (p.lunch.isNotBlank()) Text("Lunch: ${p.lunch}", style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                        if (p.dinner.isNotBlank()) Text("Dinner: ${p.dinner}", style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { GymChiefIntents.shareText(context, "${p.name} (${p.calories} kcal)\nBreakfast: ${p.breakfast}\nLunch: ${p.lunch}\nSnacks: ${p.snacks}\nDinner: ${p.dinner}", "Share diet plan") }) { Text("Share", color = c.accent) }
                            TextButton(onClick = { vm.deleteDietPlan(p) }) { Text("Delete", color = c.textMuted) }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true }, shape = RoundedCornerShape(16.dp), containerColor = c.accent, contentColor = c.onAccent,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).navigationBarsPadding()
        ) { Icon(Icons.Rounded.Add, contentDescription = "Add diet plan") }
    }
    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var cal by remember { mutableStateOf("2000") }
        var breakfast by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false }, containerColor = c.sheet,
            title = { Text("Add diet plan", color = c.textPrimary) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { GcOutlinedTextField(name, { name = it }, "Plan name"); GcOutlinedTextField(cal, { cal = it }, "Calories", keyboardType = KeyboardType.Number); GcOutlinedTextField(breakfast, { breakfast = it }, "Meals summary", singleLine = false) } },
            confirmButton = { LimePrimaryButton("Save", onClick = { if (name.isNotBlank()) { vm.saveDietPlan(DietPlanEntity(name = name.trim(), calories = cal.toIntOrNull() ?: 2000, breakfast = breakfast.trim())); showAdd = false } }) },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel", color = c.textSecondary) } }
        )
    }
}

@Composable
fun GcFoodListScreen(onBack: () -> Unit) {
    val c = GcTheme.colors
    var query by remember { mutableStateOf("") }
    val foods = remember {
        listOf(
            Triple("Paneer (100g)", "18g protein · 265 kcal", "Vegetarian"),
            Triple("Chicken Breast (100g)", "31g protein · 165 kcal", "Non-veg"),
            Triple("Boiled Eggs (2)", "12g protein · 155 kcal", "Non-veg"),
            Triple("Soya Chunks (50g dry)", "26g protein · 172 kcal", "Vegetarian"),
            Triple("Moong Dal (100g cooked)", "7g protein · 105 kcal", "Vegetarian"),
            Triple("Whey Protein (1 scoop)", "24g protein · 120 kcal", "Supplement"),
            Triple("Roasted Chana (50g)", "10g protein · 180 kcal", "Vegetarian"),
            Triple("Curd / Dahi (200g)", "7g protein · 120 kcal", "Vegetarian"),
            Triple("Oats (50g dry)", "6g protein · 190 kcal", "Carbs"),
            Triple("Banana (1 medium)", "1.3g protein · 105 kcal", "Carbs"),
            Triple("Peanut Butter (2 tbsp)", "8g protein · 190 kcal", "Healthy fats")
        )
    }
    val filtered = foods.filter { query.isBlank() || it.first.contains(query, true) || it.third.contains(query, true) }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        GcTopBar("Food list", onBack = onBack)
        GcOutlinedTextField(query, { query = it }, "Search food", modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(10.dp))
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered) { (name, macros, tag) ->
                GcCard(contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(name, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            Text(macros, style = MaterialTheme.typography.bodySmall, color = c.accent)
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = c.olivePill) {
                            Text(tag, style = MaterialTheme.typography.labelSmall, color = c.textPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GcExerciseLibraryScreen(onBack: () -> Unit) {
    val c = GcTheme.colors
    var muscle by remember { mutableStateOf("All") }
    val exercises = remember {
        listOf(
            "Barbell Bench Press" to "Chest",
            "Incline Dumbbell Press" to "Chest",
            "Push-ups" to "Chest",
            "Deadlift" to "Back",
            "Lat Pulldown" to "Back",
            "Seated Cable Row" to "Back",
            "Barbell Squat" to "Legs",
            "Leg Press" to "Legs",
            "Romanian Deadlift" to "Legs",
            "Overhead Press" to "Shoulders",
            "Lateral Raises" to "Shoulders",
            "Barbell Curl" to "Arms",
            "Tricep Rope Pushdown" to "Arms",
            "Plank & Hanging Leg Raise" to "Core"
        )
    }
    val groups = listOf("All", "Chest", "Back", "Legs", "Shoulders", "Arms", "Core")
    val filtered = exercises.filter { muscle == "All" || it.second == muscle }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        GcTopBar("Exercise library", onBack = onBack)
        FlowRow(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            groups.forEach { g ->
                GcFilterChip(g, selected = muscle == g, brightSelected = true, onClick = { muscle = g })
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered) { (name, group) ->
                GcCard(contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(name, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Surface(shape = RoundedCornerShape(8.dp), color = c.olivePill) {
                            Text(group, style = MaterialTheme.typography.labelSmall, color = c.accent, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }
}
