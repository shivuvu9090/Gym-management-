package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceRecord
import com.example.data.model.GymSettings
import com.example.data.model.Member
import com.example.data.model.MemberStatus
import com.example.data.model.MembershipPlan
import com.example.data.model.Payment
import com.example.data.model.PaymentMethod
import com.example.data.model.Trainer
import com.example.data.model.WorkoutPlan
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GymCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MemberStatusPill
import com.example.ui.components.QrCodeImage
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnTealDark
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.ExportUtils
import com.example.util.Formatters
import com.example.util.QrUtils
import com.example.util.WhatsappClient
import com.example.util.WhatsappTemplate

enum class MemberFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    EXPIRING("Expiring"),
    EXPIRED("Expired")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembersScreen(
    settings: GymSettings,
    members: List<Member>,
    plans: List<MembershipPlan>,
    trainers: List<Trainer>,
    workouts: List<WorkoutPlan>,
    payments: List<Payment>,
    attendance: List<AttendanceRecord>,
    selectedMember: Member?,
    openCreateOnLaunch: Boolean,
    onClearCreateOnLaunch: () -> Unit,
    onSelectMember: (Member?) -> Unit,
    onSaveMember: (Member, PaymentMethod?, () -> Unit) -> Unit,
    onDeleteMember: (Member, () -> Unit) -> Unit,
    onRenewMember: (Member, MembershipPlan, Double, PaymentMethod, () -> Unit) -> Unit,
    onRecordPayment: (Member, Double, PaymentMethod, String) -> Unit,
    onSendWhatsapp: (Member, WhatsappTemplate, String) -> Unit,
    onOpenPlans: () -> Unit,
    isTrainerMode: Boolean = false
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(MemberFilter.ALL) }
    var editingMember by remember { mutableStateOf<Member?>(null) }
    var showForm by remember(openCreateOnLaunch) { mutableStateOf(openCreateOnLaunch) }
    var pendingDelete by remember { mutableStateOf<Member?>(null) }

    if (selectedMember != null) {
        BackHandler { onSelectMember(null) }
        val liveMember = members.firstOrNull { it.id == selectedMember.id } ?: selectedMember
        MemberDetailView(
            settings = settings,
            member = liveMember,
            plans = plans,
            payments = payments.filter { it.memberId == liveMember.id }.sortedByDescending { it.paymentDate },
            attendance = attendance.filter { it.memberId == liveMember.id }.sortedByDescending { it.checkInMillis },
            onBack = { onSelectMember(null) },
            onEdit = {
                editingMember = liveMember
                showForm = true
            },
            onDelete = { pendingDelete = liveMember },
            onRenew = { plan, paid, method ->
                onRenewMember(liveMember, plan, paid, method) {}
            },
            onRecordPayment = { amt, method, note ->
                onRecordPayment(liveMember, amt, method, note)
            },
            onSendWhatsapp = { template, text ->
                onSendWhatsapp(liveMember, template, text)
            },
            isTrainerMode = isTrainerMode
        )
    } else {
        val filtered = remember(members, search, filter) {
            members.filter { m ->
                val matchesSearch = search.isBlank() ||
                    m.fullName.contains(search, ignoreCase = true) ||
                    m.phone.contains(search, ignoreCase = true)
                val st = Formatters.computeMemberStatus(m.expiryDate)
                val matchesFilter = when (filter) {
                    MemberFilter.ALL -> true
                    MemberFilter.ACTIVE -> st == MemberStatus.ACTIVE
                    MemberFilter.EXPIRING -> st == MemberStatus.EXPIRING_SOON
                    MemberFilter.EXPIRED -> st == MemberStatus.EXPIRED
                }
                matchesSearch && matchesFilter
            }.sortedByDescending { it.joiningDate }
        }

        Scaffold(
            containerColor = CharcoalBase,
            floatingActionButton = {
                if (!isTrainerMode) {
                    FloatingActionButton(
                        onClick = {
                            editingMember = null
                            showForm = true
                        },
                        containerColor = TealPrimary,
                        contentColor = OnTealDark,
                        modifier = Modifier.testTag("add_member_fab")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Member")
                    }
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
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search by name or mobile number") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TealPrimary) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("members_search_input")
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MemberFilter.entries) { f ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text(f.label) },
                            modifier = Modifier.testTag("member_filter_${f.name.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.Groups,
                        title = if (members.isEmpty()) "No Members Yet" else "No Matching Members",
                        description = if (plans.isEmpty()) {
                            "Create a membership plan first so you can assign it when adding members."
                        } else {
                            "Tap the + button to register a member and auto-generate their QR pass."
                        },
                        actionLabel = if (plans.isEmpty()) "Go to Plans" else "Add Member",
                        onAction = {
                            if (plans.isEmpty()) onOpenPlans() else {
                                editingMember = null
                                showForm = true
                            }
                        }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(filtered, key = { it.id }) { m ->
                            val status = Formatters.computeMemberStatus(m.expiryDate)
                            GymCard(
                                onClick = { onSelectMember(m) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("member_card_${m.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    MemberAvatar(m.fullName, m.photoUri, 46.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${m.phone} · ${m.planName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            if (isTrainerMode) {
                                                "Exp ${Formatters.formatDate(m.expiryDate)}" +
                                                    if (m.workoutSchedule.isNotBlank()) " · ${m.workoutSchedule}" else ""
                                            } else {
                                                "Exp ${Formatters.formatDate(m.expiryDate)}" +
                                                    if (m.pendingAmount > 0) " · Due ${Formatters.formatInr(m.pendingAmount)}" else " · Paid"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (!isTrainerMode && m.pendingAmount > 0) StatusWarning else StatusSuccess
                                        )
                                    }
                                    MemberStatusPill(status)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        MemberFormSheet(
            initial = editingMember,
            plans = plans,
            trainers = trainers,
            workouts = workouts,
            onDismiss = {
                showForm = false
                editingMember = null
                onClearCreateOnLaunch()
            },
            onSave = { member, method ->
                onSaveMember(member, method) {
                    showForm = false
                    editingMember = null
                    onClearCreateOnLaunch()
                }
            },
            onOpenPlans = {
                showForm = false
                onClearCreateOnLaunch()
                onOpenPlans()
            }
        )
    }

    if (pendingDelete != null) {
        val target = pendingDelete!!
        ConfirmDeleteDialog(
            title = "Delete Member",
            message = "Remove ${target.fullName} from ${settings.gymName}? This action is logged in the audit trail.",
            onConfirm = {
                onDeleteMember(target) {
                    pendingDelete = null
                    if (selectedMember?.id == target.id) onSelectMember(null)
                }
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberFormSheet(
    initial: Member?,
    plans: List<MembershipPlan>,
    trainers: List<Trainer>,
    workouts: List<WorkoutPlan>,
    onDismiss: () -> Unit,
    onSave: (Member, PaymentMethod?) -> Unit,
    onOpenPlans: () -> Unit
) {
    val today = remember { Formatters.startOfTodayMillis() }
    val activePlans = remember(plans) { plans.filter { it.active }.ifEmpty { plans } }

    var fullName by remember { mutableStateOf(initial?.fullName ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var photoUri by remember { mutableStateOf(initial?.photoUri ?: "") }
    var joiningDate by remember { mutableStateOf(initial?.joiningDate?.takeIf { it > 0 } ?: today) }
    var selectedPlan by remember {
        mutableStateOf(activePlans.firstOrNull { it.id == initial?.planId } ?: activePlans.firstOrNull())
    }
    var startDate by remember { mutableStateOf(initial?.startDate?.takeIf { it > 0 } ?: today) }
    var expiryDate by remember {
        mutableStateOf(
            initial?.expiryDate?.takeIf { it > 0 }
                ?: selectedPlan?.let { Formatters.addDaysMillis(startDate, it.durationDays.toInt()) }
                ?: Formatters.addDaysMillis(startDate, 30)
        )
    }
    var totalFeeText by remember { mutableStateOf(initial?.totalFee?.toInt()?.toString() ?: selectedPlan?.price?.toInt()?.toString() ?: "0") }
    var amountPaidText by remember { mutableStateOf(initial?.amountPaid?.toInt()?.toString() ?: "0") }
    var payMethod by remember { mutableStateOf(PaymentMethod.UPI) }
    var selectedTrainer by remember { mutableStateOf(trainers.firstOrNull { it.id == initial?.trainerId }) }
    var selectedWorkout by remember { mutableStateOf(workouts.firstOrNull { it.id == initial?.workoutPlanId }) }
    var workoutSchedule by remember { mutableStateOf(initial?.workoutSchedule ?: "") }
    var bodyType by remember { mutableStateOf(initial?.bodyType ?: "") }
    var emergencyContact by remember { mutableStateOf(initial?.emergencyContact ?: "") }
    var dateOfBirth by remember { mutableStateOf(initial?.dateOfBirth ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var consent by remember { mutableStateOf(initial?.whatsappConsent ?: false) }
    var optOut by remember { mutableStateOf(initial?.whatsappOptOut ?: false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var planMenu by remember { mutableStateOf(false) }
    var trainerMenu by remember { mutableStateOf(false) }
    var workoutMenu by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    val totalFee = totalFeeText.toDoubleOrNull() ?: 0.0
    val amountPaid = amountPaidText.toDoubleOrNull() ?: 0.0
    val pending = (totalFee - amountPaid).coerceAtLeast(0.0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (initial == null) "Register New Member" else "Edit Member",
                style = MaterialTheme.typography.headlineSmall
            )

            if (activePlans.isEmpty()) {
                GymCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Text("No Membership Plans Available", style = MaterialTheme.typography.titleMedium, color = StatusWarning)
                    Spacer(Modifier.height(4.dp))
                    Text("Create at least one plan (e.g. Monthly, 3 Months) before registering members.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onOpenPlans) { Text("Create Membership Plan") }
                }
            }

            // Photo Picker row
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                MemberAvatar(fullName.ifBlank { "M" }, photoUri, 56.dp)
                Spacer(Modifier.width(12.dp))
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (photoUri.isBlank()) "Select Photo" else "Change Photo")
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("member_name_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Mobile Number *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("member_phone_input")
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email (optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Plan Dropdown
            ExposedDropdownMenuBox(expanded = planMenu, onExpandedChange = { planMenu = it }) {
                OutlinedTextField(
                    value = selectedPlan?.let { "${it.name} (${Formatters.formatInr(it.price)})" } ?: "Select Plan",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Membership Plan *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = planMenu) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = planMenu, onDismissRequest = { planMenu = false }) {
                    activePlans.forEach { p ->
                        DropdownMenuItem(
                            text = { Text("${p.name} · ${p.durationLabel} · ${Formatters.formatInr(p.price)}") },
                            onClick = {
                                selectedPlan = p
                                expiryDate = Formatters.addDaysMillis(startDate, p.durationDays.toInt())
                                totalFeeText = p.price.toInt().toString()
                                planMenu = false
                            }
                        )
                    }
                }
            }

            DatePickerField("Joining Date", joiningDate, { joiningDate = it })
            DatePickerField("Start Date", startDate, {
                startDate = it
                selectedPlan?.let { p -> expiryDate = Formatters.addDaysMillis(it, p.durationDays.toInt()) }
            })
            DatePickerField("Expiry Date (auto-calculated)", expiryDate, { expiryDate = it })

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = totalFeeText,
                    onValueChange = { totalFeeText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Total Fee (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = amountPaidText,
                    onValueChange = { amountPaidText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount Paid (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    enabled = initial == null,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                "Pending Balance: ${Formatters.formatInr(pending)}",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (pending > 0) StatusWarning else StatusSuccess
            )

            if (initial == null && amountPaid > 0) {
                Text("Initial Payment Method", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PaymentMethod.entries) { m ->
                        FilterChip(
                            selected = payMethod == m,
                            onClick = { payMethod = m },
                            label = { Text(m.label) }
                        )
                    }
                }
            }

            // Trainer Dropdown
            ExposedDropdownMenuBox(expanded = trainerMenu, onExpandedChange = { trainerMenu = it }) {
                OutlinedTextField(
                    value = selectedTrainer?.fullName ?: "No Trainer Assigned",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Trainer (optional)") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = trainerMenu) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = trainerMenu, onDismissRequest = { trainerMenu = false }) {
                    DropdownMenuItem(text = { Text("None") }, onClick = { selectedTrainer = null; trainerMenu = false })
                    trainers.forEach { t ->
                        DropdownMenuItem(text = { Text(t.fullName) }, onClick = { selectedTrainer = t; trainerMenu = false })
                    }
                }
            }

            // Workout Plan Dropdown
            ExposedDropdownMenuBox(expanded = workoutMenu, onExpandedChange = { workoutMenu = it }) {
                OutlinedTextField(
                    value = selectedWorkout?.name ?: "None",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Workout Plan (optional)") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = workoutMenu) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = workoutMenu, onDismissRequest = { workoutMenu = false }) {
                    DropdownMenuItem(text = { Text("None") }, onClick = { selectedWorkout = null; workoutMenu = false })
                    workouts.forEach { w ->
                        DropdownMenuItem(
                            text = { Text(w.name) },
                            onClick = {
                                selectedWorkout = w
                                workoutSchedule = w.name
                                workoutMenu = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(value = workoutSchedule, onValueChange = { workoutSchedule = it }, label = { Text("Workout Schedule Notes") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = bodyType, onValueChange = { bodyType = it }, label = { Text("Body Type") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = dateOfBirth, onValueChange = { dateOfBirth = it }, label = { Text("DOB (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = emergencyContact, onValueChange = { emergencyContact = it }, label = { Text("Emergency Contact") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("WhatsApp Consent", style = MaterialTheme.typography.titleSmall)
                    Text("Member agreed to reminders & receipts", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                }
                Switch(checked = consent, onCheckedChange = { consent = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("WhatsApp Opt-Out", style = MaterialTheme.typography.titleSmall)
                    Text("Blocks all automated messages", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                }
                Switch(checked = optOut, onCheckedChange = { optOut = it })
            }

            if (validationError != null) {
                Text(validationError ?: "", color = StatusError, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val p = selectedPlan
                    when {
                        fullName.trim().isEmpty() -> validationError = "Full name is required."
                        Formatters.normalizePhone(phone).length < 7 -> validationError = "Enter a valid mobile number."
                        p == null -> validationError = "Please create and select a membership plan first."
                        amountPaid > totalFee -> validationError = "Amount paid cannot exceed total fee."
                        expiryDate < startDate -> validationError = "Expiry date cannot be before start date."
                        else -> {
                            validationError = null
                            val member = (initial ?: Member()).copy(
                                fullName = fullName.trim(),
                                phone = phone.trim(),
                                email = email.trim(),
                                photoUri = photoUri,
                                joiningDate = joiningDate,
                                planId = p.id,
                                planName = p.name,
                                startDate = startDate,
                                expiryDate = expiryDate,
                                totalFee = totalFee,
                                amountPaid = amountPaid,
                                pendingAmount = pending,
                                trainerId = selectedTrainer?.id ?: "",
                                trainerName = selectedTrainer?.fullName ?: "",
                                workoutPlanId = selectedWorkout?.id ?: "",
                                workoutSchedule = workoutSchedule.trim(),
                                bodyType = bodyType.trim(),
                                emergencyContact = emergencyContact.trim(),
                                dateOfBirth = dateOfBirth.trim(),
                                notes = notes.trim(),
                                whatsappConsent = consent,
                                whatsappOptOut = optOut
                            )
                            onSave(member, if (initial == null && amountPaid > 0) payMethod else null)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = OnTealDark),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_member_button")
            ) {
                Text(if (initial == null) "Register Member" else "Save Changes", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberDetailView(
    settings: GymSettings,
    member: Member,
    plans: List<MembershipPlan>,
    payments: List<Payment>,
    attendance: List<AttendanceRecord>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRenew: (MembershipPlan, Double, PaymentMethod) -> Unit,
    onRecordPayment: (Double, PaymentMethod, String) -> Unit,
    onSendWhatsapp: (WhatsappTemplate, String) -> Unit,
    isTrainerMode: Boolean = false
) {
    val context = LocalContext.current
    val status = Formatters.computeMemberStatus(member.expiryDate)
    var showRenewDialog by remember { mutableStateOf(false) }
    var showPayDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = CharcoalBase,
        topBar = {
            TopAppBar(
                title = { Text(member.fullName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!isTrainerMode) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit Member", tint = TealBright)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Member", tint = StatusError)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalBase)
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GymCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        MemberAvatar(member.fullName, member.photoUri, 64.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.fullName, style = MaterialTheme.typography.headlineSmall)
                            Text(member.phone, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            MemberStatusPill(status)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))
                    InfoRow("Plan", member.planName)
                    InfoRow("Joined", Formatters.formatDate(member.joiningDate))
                    InfoRow("Valid", "${Formatters.formatDate(member.startDate)} → ${Formatters.formatDate(member.expiryDate)}")
                    if (!isTrainerMode) {
                        InfoRow("Total Fee", Formatters.formatInr(member.totalFee))
                        InfoRow("Paid", Formatters.formatInr(member.amountPaid), StatusSuccess)
                        InfoRow("Pending", Formatters.formatInr(member.pendingAmount), if (member.pendingAmount > 0) StatusWarning else StatusSuccess)
                    }
                    if (member.trainerName.isNotBlank()) InfoRow("Trainer", member.trainerName)
                    if (member.workoutSchedule.isNotBlank()) InfoRow("Workout", member.workoutSchedule)
                    if (!isTrainerMode && member.email.isNotBlank()) InfoRow("Email", member.email)
                    if (member.bodyType.isNotBlank()) InfoRow("Body Type", member.bodyType)
                    if (member.emergencyContact.isNotBlank()) InfoRow("Emergency", member.emergencyContact)
                    if (member.dateOfBirth.isNotBlank()) InfoRow("DOB", member.dateOfBirth)
                    if (!isTrainerMode) {
                        InfoRow("WhatsApp", if (member.whatsappOptOut) "Opted Out" else if (member.whatsappConsent) "Consented" else "No Consent")
                    }
                    if (member.notes.isNotBlank()) InfoRow("Notes", member.notes)

                    if (!isTrainerMode) {
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { showRenewDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = OnTealDark),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Renew")
                            }
                            if (member.pendingAmount > 0) {
                                OutlinedButton(
                                    onClick = { showPayDialog = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pay Due")
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val tmpl = if (member.pendingAmount > 0) WhatsappTemplate.PENDING_FEE else WhatsappTemplate.WELCOME
                                val upiLink = if (member.pendingAmount > 0) {
                                    WhatsappClient.buildUpiPayLink(
                                        upiId = settings.upiId,
                                        payeeName = settings.upiPayeeName.ifBlank { settings.gymName },
                                        amount = member.pendingAmount,
                                        note = "${settings.gymName} - ${member.fullName}"
                                    )
                                } else ""
                                val msg = WhatsappClient.buildPreview(
                                    template = tmpl,
                                    gymName = settings.gymName,
                                    memberName = member.fullName,
                                    planName = member.planName,
                                    expiryDate = Formatters.formatDate(member.expiryDate),
                                    pendingAmount = Formatters.formatInr(member.pendingAmount),
                                    paidAmount = Formatters.formatInr(member.amountPaid),
                                    upiPayLink = upiLink,
                                    upiId = settings.upiId
                                )
                                WhatsappClient.openDirectWhatsApp(context, member.phone, msg)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess, contentColor = OnTealDark),
                            modifier = Modifier.fillMaxWidth().testTag("member_whatsapp_pay_btn")
                        ) {
                            Icon(Icons.Outlined.Message, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (member.pendingAmount > 0 && settings.upiId.isNotBlank()) "WhatsApp + Pay Link"
                                else if (member.pendingAmount > 0) "WhatsApp Fee Reminder"
                                else "Send WhatsApp Message",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                val tmpl = if (member.pendingAmount > 0) WhatsappTemplate.PENDING_FEE else WhatsappTemplate.WELCOME
                                onSendWhatsapp(tmpl, "")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Message, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Send via Cloud API (Log)")
                        }
                    }
                }
            }

            // QR Code Card
            item {
                GymCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.QrCode2, contentDescription = null, tint = TealPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Official QR Access Pass", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        QrCodeImage(content = member.qrToken, size = 190.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            member.qrToken,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = {
                                val bmp = QrUtils.generateBrandedQrCard(
                                    settings.gymName,
                                    member.fullName,
                                    member.planName,
                                    Formatters.formatDate(member.expiryDate),
                                    member.qrToken
                                )
                                ExportUtils.saveBitmapAndShare(context, bmp, "qr_${member.id}.png")
                            }) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share QR")
                            }
                            OutlinedButton(onClick = {
                                val pdf = ExportUtils.createSummaryReportPdf(context, settings, "Member QR Pass", listOf(member), payments, attendance)
                                ExportUtils.printPdfFile(context, pdf, "QR_${member.fullName}")
                            }) {
                                Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Print")
                            }
                        }
                    }
                }
            }

            // Payment History (Owner only)
            if (!isTrainerMode) {
                item {
                    GymCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Payment History (${payments.size})", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        if (payments.isEmpty()) {
                            Text("No payments recorded for this member.", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                        } else {
                            payments.forEach { p ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("${p.receiptNumber} · ${p.method.replace("_", " ")}", style = MaterialTheme.typography.bodyMedium)
                                        Text(Formatters.formatDate(p.paymentDate), style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                                    }
                                    Text(Formatters.formatInr(p.amount), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = StatusSuccess)
                                }
                            }
                        }
                    }
                }
            }

            // Attendance History
            item {
                GymCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Attendance History (${attendance.size})", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    if (attendance.isEmpty()) {
                        Text("No check-ins recorded yet.", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    } else {
                        attendance.take(10).forEach { a ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(a.dateKey, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily))
                                Text(
                                    "${Formatters.formatTime(a.checkInMillis)} → ${if (a.checkOutMillis > 0) Formatters.formatTime(a.checkOutMillis) else "Active"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TealBright
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenewDialog && plans.isNotEmpty()) {
        var pickedPlan by remember { mutableStateOf(plans.firstOrNull { it.id == member.planId } ?: plans.first()) }
        var paidText by remember { mutableStateOf(pickedPlan.price.toInt().toString()) }
        var method by remember { mutableStateOf(PaymentMethod.UPI) }
        AlertDialog(
            onDismissRequest = { showRenewDialog = false },
            title = { Text("Renew ${member.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(plans) { p ->
                            FilterChip(
                                selected = pickedPlan.id == p.id,
                                onClick = { pickedPlan = p; paidText = p.price.toInt().toString() },
                                label = { Text("${p.name} (${Formatters.formatInr(p.price)})") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Amount Paid Now (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PaymentMethod.entries) { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRenew(pickedPlan, (paidText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, pickedPlan.price), method)
                    showRenewDialog = false
                }) { Text("Confirm Renewal") }
            },
            dismissButton = { TextButton(onClick = { showRenewDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPayDialog) {
        var amtText by remember { mutableStateOf(member.pendingAmount.toInt().toString()) }
        var notes by remember { mutableStateOf("") }
        var method by remember { mutableStateOf(PaymentMethod.UPI) }
        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text("Record Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pending: ${Formatters.formatInr(member.pendingAmount)}", color = StatusWarning, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = amtText,
                        onValueChange = { amtText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PaymentMethod.entries) { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.label) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amtText.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        onRecordPayment(amt, method, notes)
                        showPayDialog = false
                    }
                }) { Text("Save Payment") }
            },
            dismissButton = { TextButton(onClick = { showPayDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = valueColor, fontWeight = FontWeight.Medium)
    }
}
