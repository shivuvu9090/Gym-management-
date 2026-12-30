package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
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
import com.example.data.local.MemberEntity
import com.example.ui.components.*
import com.example.ui.theme.GcTheme
import com.example.util.GymChiefFormatters
import com.example.util.GymChiefIntents
import com.example.viewmodel.MemberSort
import com.example.viewmodel.MemberStatusFilter
import com.example.viewmodel.PtFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GcMembersScreen(
    profile: GymProfileEntity,
    members: List<MemberEntity>,
    query: String,
    statusFilter: MemberStatusFilter,
    sortBy: MemberSort,
    ptFilter: PtFilter,
    slotFilter: String,
    genderFilter: String,
    onQueryChange: (String) -> Unit,
    onStatusFilterChange: (MemberStatusFilter) -> Unit,
    onSortChange: (MemberSort) -> Unit,
    onPtFilterChange: (PtFilter) -> Unit,
    onSlotFilterChange: (String) -> Unit,
    onGenderFilterChange: (String) -> Unit,
    onAddMember: () -> Unit,
    onEditMember: (MemberEntity) -> Unit,
    onRecordPaymentFor: (MemberEntity) -> Unit,
    onDeleteMember: (MemberEntity) -> Unit,
    onToggleDoorBlock: (MemberEntity) -> Unit,
    onOpenGuide: () -> Unit
) {
    val c = GcTheme.colors
    val context = LocalContext.current
    var showSortSheet by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var selectedMember by remember { mutableStateOf<MemberEntity?>(null) }

    val soonDays = profile.expiringSoonDays.coerceAtLeast(1)

    val filtered = remember(members, query, statusFilter, sortBy, ptFilter, slotFilter, genderFilter, soonDays) {
        members.filter { m ->
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                m.fullName.lowercase().contains(q) ||
                m.phone.contains(q) ||
                m.memberCode.lowercase().contains(q)
            val days = GymChiefFormatters.daysUntil(m.expiryDate)
            val matchesStatus = when (statusFilter) {
                MemberStatusFilter.ALL -> true
                MemberStatusFilter.ACTIVE -> days >= 0
                MemberStatusFilter.EXPIRING -> days in 0..soonDays
                MemberStatusFilter.EXPIRED -> days < 0
            }
            val matchesPt = when (ptFilter) {
                PtFilter.ALL -> true
                PtFilter.WITH_PT -> m.personalTraining
                PtFilter.WITHOUT_PT -> !m.personalTraining
            }
            val matchesSlot = when (slotFilter) {
                "All times" -> true
                "Time not set" -> m.workoutSlot.isBlank()
                else -> m.workoutSlot.equals(slotFilter, ignoreCase = true)
            }
            val matchesGender = genderFilter == "All" || m.gender.equals(genderFilter, ignoreCase = true)
            matchesQuery && matchesStatus && matchesPt && matchesSlot && matchesGender
        }.let { list ->
            when (sortBy) {
                MemberSort.NAME -> list.sortedBy { it.fullName.lowercase() }
                MemberSort.EXPIRY -> list.sortedBy { it.expiryDate }
                MemberSort.DUES -> list.sortedByDescending { it.pendingAmount }
                MemberSort.NEWEST -> list.sortedByDescending { it.joiningDate }
            }
        }
    }

    val activeCount = members.count { GymChiefFormatters.daysUntil(it.expiryDate) >= 0 }
    val expiringCount = members.count { val d = GymChiefFormatters.daysUntil(it.expiryDate); d in 0..soonDays }
    val expiredCount = members.count { GymChiefFormatters.daysUntil(it.expiryDate) < 0 }

    Box(modifier = Modifier.fillMaxSize().background(c.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Curved olive top header with search bar (matches screenshot)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                color = c.heroSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Members", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
                            Text("${members.size} members", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        if (profile.showHelpButtons) {
                            IconButton(onClick = { showHelp = true }, modifier = Modifier.testTag("members_help_button")) {
                                Icon(Icons.Outlined.HelpOutline, contentDescription = "Help", tint = c.textSecondary)
                            }
                        }
                        IconButton(onClick = { showSortSheet = true }, modifier = Modifier.testTag("members_filter_button")) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Sort and filter", tint = c.textPrimary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = { Text("Search name, phone or ID", color = c.textMuted) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = c.textMuted) },
                        trailingIcon = if (query.isNotBlank()) {
                            {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = c.textSecondary)
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("members_search_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = c.card,
                            unfocusedContainerColor = c.card,
                            focusedBorderColor = c.accent,
                            unfocusedBorderColor = c.border,
                            focusedTextColor = c.textPrimary,
                            unfocusedTextColor = c.textPrimary,
                            cursorColor = c.accent
                        )
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Filter row 1: Status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GcFilterChip(
                    label = "All ${members.size}",
                    selected = statusFilter == MemberStatusFilter.ALL,
                    onClick = { onStatusFilterChange(MemberStatusFilter.ALL) }
                )
                if (activeCount > 0) {
                    GcFilterChip(
                        label = "Active $activeCount",
                        selected = statusFilter == MemberStatusFilter.ACTIVE,
                        onClick = { onStatusFilterChange(MemberStatusFilter.ACTIVE) }
                    )
                }
                if (expiringCount > 0) {
                    GcFilterChip(
                        label = "Expiring $expiringCount",
                        selected = statusFilter == MemberStatusFilter.EXPIRING,
                        onClick = { onStatusFilterChange(MemberStatusFilter.EXPIRING) }
                    )
                }
                if (expiredCount > 0) {
                    GcFilterChip(
                        label = "Expired $expiredCount",
                        selected = statusFilter == MemberStatusFilter.EXPIRED,
                        onClick = { onStatusFilterChange(MemberStatusFilter.EXPIRED) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Filter row 2: All / Personal training
            if (profile.featurePersonalTraining) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GcFilterChip(
                        label = "All",
                        selected = ptFilter == PtFilter.ALL,
                        onClick = { onPtFilterChange(PtFilter.ALL) }
                    )
                    GcFilterChip(
                        label = "Personal training",
                        selected = ptFilter == PtFilter.WITH_PT,
                        onClick = { onPtFilterChange(PtFilter.WITH_PT) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    GcEmptyState(
                        icon = Icons.Outlined.Groups,
                        title = if (members.isEmpty()) "Add your first member" else "No matching members",
                        subtitle = if (members.isEmpty()) {
                            "Add members one by one, or bring in your whole list from a spreadsheet or your contacts."
                        } else {
                            "Try changing the search text or filters."
                        },
                        actionLabel = if (members.isEmpty()) "Add member" else null,
                        onAction = if (members.isEmpty()) onAddMember else null
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { member ->
                        MemberListCard(
                            member = member,
                            profile = profile,
                            onClick = { selectedMember = member },
                            onCall = { GymChiefIntents.openDialer(context, member.phone) },
                            onWhatsApp = {
                                val msg = "Hi ${member.fullName}, greeting from ${profile.gymName}! Your ${member.planName} plan ends on ${GymChiefFormatters.shortDate(member.expiryDate)}."
                                GymChiefIntents.openWhatsApp(context, member.phone, msg, profile.countryCode)
                            }
                        )
                    }
                }
            }
        }

        // Square rounded lime FAB (matches screenshot)
        FloatingActionButton(
            onClick = onAddMember,
            shape = RoundedCornerShape(16.dp),
            containerColor = c.accent,
            contentColor = c.onAccent,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .testTag("members_add_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add member")
        }
    }

    // Sort & Filter Modal Bottom Sheet (matches screenshot 4 pixel-for-pixel!)
    if (showSortSheet) {
        val morning = members.count { it.workoutSlot.equals("Morning", true) }
        val afternoon = members.count { it.workoutSlot.equals("Afternoon", true) }
        val evening = members.count { it.workoutSlot.equals("Evening", true) }
        val night = members.count { it.workoutSlot.equals("Night", true) }
        val notSet = members.count { it.workoutSlot.isBlank() }

        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            containerColor = c.sheet,
            dragHandle = {
                Box(Modifier.padding(top = 12.dp, bottom = 10.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(c.textMuted))
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sort by", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MemberSort.entries.forEach { s ->
                            GcFilterChip(label = s.label, selected = sortBy == s, brightSelected = true, onClick = { onSortChange(s) })
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Personal training", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PtFilter.entries.forEach { p ->
                            GcFilterChip(label = p.label, selected = ptFilter == p, brightSelected = true, onClick = { onPtFilterChange(p) })
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Workout time", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "All times" to "All times",
                            "Morning" to "Morning $morning",
                            "Afternoon" to "Afternoon $afternoon",
                            "Evening" to "Evening $evening",
                            "Night" to "Night $night",
                            "Time not set" to "Time not set $notSet"
                        ).forEach { (value, label) ->
                            GcFilterChip(label = label, selected = slotFilter == value, brightSelected = true, onClick = { onSlotFilterChange(value) })
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gender", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Male", "Female", "Other").forEach { g ->
                            GcFilterChip(label = g, selected = genderFilter == g, brightSelected = true, onClick = { onGenderFilterChange(g) })
                        }
                    }
                }
            }
        }
    }

    // Member Detail Sheet
    selectedMember?.let { member ->
        val days = GymChiefFormatters.daysUntil(member.expiryDate)
        ModalBottomSheet(
            onDismissRequest = { selectedMember = null },
            containerColor = c.sheet,
            dragHandle = {
                Box(Modifier.padding(top = 12.dp, bottom = 10.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(c.textMuted))
            }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(52.dp).clip(CircleShape).background(c.oliveIconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(member.fullName.firstOrNull()?.uppercase() ?: "M", style = MaterialTheme.typography.titleLarge, color = c.accent)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.fullName, style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                        Text("#${member.memberCode} · ${member.phone}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                }
                GcCard(contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Plan", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
                        Text(member.planName, color = c.textPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Expiry", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${GymChiefFormatters.shortDate(member.expiryDate)} (${if (days < 0) "Expired" else "$days d left"})",
                            color = if (days < 0) c.statusExpired else if (days <= soonDays) c.statusExpiring else c.statusActive,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Balance due", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            GymChiefFormatters.currency(member.pendingAmount, profile.currencySymbol),
                            color = if (member.pendingAmount > 0) c.statusExpired else c.statusActive,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    LimePrimaryButton(
                        text = "Record payment",
                        icon = Icons.Rounded.CurrencyRupee,
                        onClick = { val m = member; selectedMember = null; onRecordPaymentFor(m) },
                        modifier = Modifier.weight(1f)
                    )
                    DarkOutlinedButton(
                        text = "Edit",
                        icon = Icons.Outlined.Edit,
                        onClick = { val m = member; selectedMember = null; onEditMember(m) },
                        modifier = Modifier.weight(0.7f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DarkOutlinedButton(
                        text = "Call",
                        icon = Icons.Outlined.Call,
                        onClick = { GymChiefIntents.openDialer(context, member.phone) },
                        modifier = Modifier.weight(1f)
                    )
                    DarkOutlinedButton(
                        text = "WhatsApp",
                        icon = Icons.Outlined.Chat,
                        onClick = {
                            val msg = "Hi ${member.fullName}, reminder from ${profile.gymName}: plan ${member.planName}, valid till ${GymChiefFormatters.shortDate(member.expiryDate)}." +
                                if (member.pendingAmount > 0) " Balance due: ${GymChiefFormatters.currency(member.pendingAmount, profile.currencySymbol)}." else ""
                            GymChiefIntents.openWhatsApp(context, member.phone, msg, profile.countryCode)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { onToggleDoorBlock(member); selectedMember = member.copy(doorBlocked = !member.doorBlocked) }) {
                        Text(if (member.doorBlocked) "Unblock door access" else "Block door access", color = c.statusExpiring)
                    }
                    TextButton(onClick = { onDeleteMember(member); selectedMember = null }) {
                        Text("Delete member", color = c.statusExpired)
                    }
                }
            }
        }
    }

    if (showHelp) {
        GcHelpBottomSheet(
            topic = MembersHelpTopic,
            initialLanguage = profile.language,
            onDismiss = { showHelp = false },
            onReadGuide = { showHelp = false; onOpenGuide() }
        )
    }
}

@Composable
private fun MemberListCard(
    member: MemberEntity,
    profile: GymProfileEntity,
    onClick: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val c = GcTheme.colors
    val days = GymChiefFormatters.daysUntil(member.expiryDate)
    val badgeColor = when {
        days < 0 -> c.statusExpired
        days <= profile.expiringSoonDays -> c.statusExpiring
        else -> c.statusActive
    }
    val statusText = when {
        days < 0 -> "Expired ${-days}d ago"
        days == 0 -> "Ends today"
        else -> "$days days left"
    }

    GcCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(c.oliveIconBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = member.fullName.firstOrNull()?.uppercase() ?: "M",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    color = c.accent
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(member.fullName, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    if (member.personalTraining) {
                        Surface(shape = RoundedCornerShape(6.dp), color = c.olivePill) {
                            Text("PT", style = MaterialTheme.typography.labelSmall, color = c.accent, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
                Text(
                    text = "${member.planName}${if (member.workoutSlot.isNotBlank()) " · ${member.workoutSlot}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(badgeColor))
                    Text(statusText, style = MaterialTheme.typography.labelMedium, color = badgeColor)
                    if (member.pendingAmount > 0) {
                        Text(
                            "· Due ${GymChiefFormatters.currency(member.pendingAmount, profile.currencySymbol)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.statusExpired
                        )
                    }
                }
            }
            IconButton(onClick = onCall) {
                Icon(Icons.Outlined.Call, contentDescription = "Call ${member.fullName}", tint = c.textSecondary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onWhatsApp) {
                Icon(Icons.Outlined.Chat, contentDescription = "WhatsApp ${member.fullName}", tint = c.accent, modifier = Modifier.size(20.dp))
            }
        }
    }
}
