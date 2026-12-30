package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.GymProfileEntity
import com.example.data.local.MemberEntity
import com.example.data.local.MembershipPlanEntity
import com.example.ui.theme.GcTheme
import com.example.util.GymChiefFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMemberSheet(
    profile: GymProfileEntity,
    plans: List<MembershipPlanEntity>,
    existingMember: MemberEntity? = null,
    onDismiss: () -> Unit,
    onSave: (MemberEntity, Double, String) -> Unit
) {
    val c = GcTheme.colors
    var fullName by remember { mutableStateOf(existingMember?.fullName ?: "") }
    var phone by remember { mutableStateOf(existingMember?.phone ?: "") }
    var email by remember { mutableStateOf(existingMember?.email ?: "") }
    var gender by remember { mutableStateOf(existingMember?.gender ?: "Male") }
    var dob by remember { mutableStateOf(existingMember?.dateOfBirth ?: "") }
    var address by remember { mutableStateOf(existingMember?.address ?: "") }
    var emergency by remember { mutableStateOf(existingMember?.emergencyContact ?: "") }
    var workoutSlot by remember { mutableStateOf(existingMember?.workoutSlot ?: "Morning") }
    var personalTraining by remember { mutableStateOf(existingMember?.personalTraining ?: false) }
    var ptFeeText by remember { mutableStateOf(if ((existingMember?.ptFee ?: 0.0) > 0) existingMember!!.ptFee.toLong().toString() else "") }
    var selectedPlan by remember { mutableStateOf(plans.firstOrNull { it.name == existingMember?.planName } ?: plans.firstOrNull()) }
    var totalFeeText by remember {
        mutableStateOf(
            when {
                existingMember != null -> existingMember.totalFee.toLong().toString()
                selectedPlan != null -> (selectedPlan!!.price + profile.admissionFee).toLong().toString()
                else -> "1000"
            }
        )
    }
    var paidNowText by remember {
        mutableStateOf(
            when {
                existingMember != null -> existingMember.amountPaid.toLong().toString()
                profile.payWhenJoin -> totalFeeText
                else -> "0"
            }
        )
    }
    var method by remember { mutableStateOf("UPI") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.sheet,
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 8.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(c.textMuted))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingMember == null) "Add member" else "Edit member",
                style = MaterialTheme.typography.headlineMedium,
                color = c.textPrimary
            )
            GcOutlinedTextField(value = fullName, onValueChange = { fullName = it; error = null }, label = "Full name *")
            GcOutlinedTextField(value = phone, onValueChange = { phone = it; error = null }, label = "Phone number *", keyboardType = KeyboardType.Phone)

            Text("Membership plan", style = MaterialTheme.typography.titleSmall, color = c.textSecondary)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                plans.forEach { plan ->
                    GcFilterChip(
                        label = "${plan.name} · ${GymChiefFormatters.currency(plan.price, profile.currencySymbol)}",
                        selected = selectedPlan?.id == plan.id,
                        brightSelected = true,
                        onClick = {
                            selectedPlan = plan
                            val total = plan.price + if (existingMember == null) profile.admissionFee else 0.0
                            totalFeeText = total.toLong().toString()
                            if (existingMember == null && profile.payWhenJoin) paidNowText = totalFeeText
                        }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GcOutlinedTextField(
                    value = totalFeeText,
                    onValueChange = { totalFeeText = it },
                    label = "Total fee (${profile.currencySymbol})",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
                if (existingMember == null) {
                    GcOutlinedTextField(
                        value = paidNowText,
                        onValueChange = { paidNowText = it },
                        label = "Paid now",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (existingMember == null && profile.payWhenJoin) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Cash", "UPI", "Bank", "Card").forEach { m ->
                        GcFilterChip(label = m, selected = method == m, onClick = { method = m })
                    }
                }
            }

            Text("Workout time", style = MaterialTheme.typography.titleSmall, color = c.textSecondary)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Morning", "Afternoon", "Evening", "Night", "").forEach { s ->
                    GcFilterChip(
                        label = s.ifBlank { "Not set" },
                        selected = workoutSlot == s,
                        onClick = { workoutSlot = s }
                    )
                }
            }

            Text("Gender", style = MaterialTheme.typography.titleSmall, color = c.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Male", "Female", "Other").forEach { g ->
                    GcFilterChip(label = g, selected = gender == g, onClick = { gender = g })
                }
            }

            if (profile.featurePersonalTraining) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Personal training", style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                        Text("Track as a PT client", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                    GcSwitch(checked = personalTraining, onCheckedChange = { personalTraining = it })
                }
                if (personalTraining) {
                    GcOutlinedTextField(
                        value = ptFeeText,
                        onValueChange = { ptFeeText = it },
                        label = "PT fee (${profile.currencySymbol})",
                        keyboardType = KeyboardType.Number
                    )
                }
            }

            if (profile.requireDob || dob.isNotBlank()) {
                GcOutlinedTextField(value = dob, onValueChange = { dob = it }, label = "Date of birth (DD/MM/YYYY)")
            }
            if (profile.requireAddress || address.isNotBlank()) {
                GcOutlinedTextField(value = address, onValueChange = { address = it }, label = "Address")
            }
            if (profile.requireEmergency || emergency.isNotBlank()) {
                GcOutlinedTextField(value = emergency, onValueChange = { emergency = it }, label = "Emergency contact", keyboardType = KeyboardType.Phone)
            }
            GcOutlinedTextField(value = email, onValueChange = { email = it }, label = "Email (optional)", keyboardType = KeyboardType.Email)

            if (error != null) {
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = c.statusExpired)
            }

            Spacer(Modifier.height(6.dp))
            LimePrimaryButton(
                text = if (existingMember == null) "Admit member" else "Save changes",
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_member_button",
                onClick = {
                    if (fullName.isBlank()) {
                        error = "Please enter member name."
                        return@LimePrimaryButton
                    }
                    if (phone.filter { it.isDigit() }.length < 7) {
                        error = "Please enter a valid phone number."
                        return@LimePrimaryButton
                    }
                    val now = System.currentTimeMillis()
                    val duration = selectedPlan?.durationDays ?: 30
                    val total = totalFeeText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 1000.0
                    val paid = if (existingMember == null) {
                        paidNowText.toDoubleOrNull()?.coerceIn(0.0, total) ?: 0.0
                    } else existingMember.amountPaid
                    val ptFee = if (personalTraining) ptFeeText.toDoubleOrNull() ?: 0.0 else 0.0
                    val entity = (existingMember ?: MemberEntity(
                        fullName = fullName.trim(),
                        phone = phone.trim(),
                        joiningDate = now,
                        startDate = now,
                        expiryDate = now + duration * 24L * 60 * 60 * 1000,
                        totalFee = total,
                        amountPaid = paid
                    )).copy(
                        fullName = fullName.trim(),
                        phone = phone.trim(),
                        email = email.trim(),
                        gender = gender,
                        dateOfBirth = dob.trim(),
                        address = address.trim(),
                        emergencyContact = emergency.trim(),
                        planId = selectedPlan?.id ?: 0L,
                        planName = selectedPlan?.name ?: "Monthly",
                        totalFee = total,
                        workoutSlot = workoutSlot,
                        personalTraining = personalTraining,
                        ptFee = ptFee
                    )
                    onSave(entity, paid, method)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentSheet(
    profile: GymProfileEntity,
    members: List<MemberEntity>,
    plans: List<MembershipPlanEntity>,
    preselectedMember: MemberEntity? = null,
    onDismiss: () -> Unit,
    onRecord: (MemberEntity, Double, String, String, MembershipPlanEntity?) -> Unit
) {
    val c = GcTheme.colors
    var selectedMember by remember { mutableStateOf(preselectedMember ?: members.firstOrNull()) }
    var isRenewal by remember { mutableStateOf(false) }
    var renewPlan by remember { mutableStateOf(plans.firstOrNull()) }
    var amountText by remember {
        mutableStateOf(
            when {
                preselectedMember != null && preselectedMember.pendingAmount > 0 -> preselectedMember.pendingAmount.toLong().toString()
                preselectedMember != null -> "1000"
                else -> ""
            }
        )
    }
    var method by remember { mutableStateOf("UPI") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.sheet,
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 8.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(c.textMuted))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Record payment", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)

            if (members.isEmpty()) {
                Text(
                    "Add a member first to record their fee payment.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary
                )
                LimePrimaryButton(text = "Got it", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
                return@Column
            }

            if (preselectedMember == null) {
                Text("Select member", style = MaterialTheme.typography.titleSmall, color = c.textSecondary)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    members.take(8).forEach { m ->
                        val active = selectedMember?.id == m.id
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedMember = m
                                amountText = if (m.pendingAmount > 0) m.pendingAmount.toLong().toString() else "1000"
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) c.olivePill else c.card,
                            border = BorderStroke(1.dp, if (active) c.accent else c.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(m.fullName, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = c.textPrimary)
                                    Text("${m.planName} · ${m.phone}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                                }
                                if (m.pendingAmount > 0) {
                                    Text(
                                        "Due ${GymChiefFormatters.currency(m.pendingAmount, profile.currencySymbol)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.statusExpired
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(shape = RoundedCornerShape(12.dp), color = c.olivePill) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(preselectedMember.fullName, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text(
                            "Due ${GymChiefFormatters.currency(preselectedMember.pendingAmount, profile.currencySymbol)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.accent
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GcFilterChip(
                    label = "Fee payment",
                    selected = !isRenewal,
                    brightSelected = true,
                    onClick = { isRenewal = false }
                )
                GcFilterChip(
                    label = "Renew plan",
                    selected = isRenewal,
                    brightSelected = true,
                    onClick = {
                        isRenewal = true
                        renewPlan?.let { amountText = it.price.toLong().toString() }
                    }
                )
            }

            if (isRenewal) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    plans.forEach { p ->
                        GcFilterChip(
                            label = "${p.name} · ${GymChiefFormatters.currency(p.price, profile.currencySymbol)}",
                            selected = renewPlan?.id == p.id,
                            onClick = {
                                renewPlan = p
                                amountText = p.price.toLong().toString()
                            }
                        )
                    }
                }
            }

            GcOutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; error = null },
                label = "Amount (${profile.currencySymbol}) *",
                keyboardType = KeyboardType.Number
            )

            Text("Payment method", style = MaterialTheme.typography.titleSmall, color = c.textSecondary)
            val methods = profile.enabledPaymentMethods.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("Cash", "UPI", "Bank transfer") }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                methods.forEach { m ->
                    GcFilterChip(label = m, selected = method == m, brightSelected = true, onClick = { method = m })
                }
            }

            GcOutlinedTextField(value = notes, onValueChange = { notes = it }, label = "Notes (optional)")

            if (error != null) Text(error!!, style = MaterialTheme.typography.bodySmall, color = c.statusExpired)

            LimePrimaryButton(
                text = "Save payment",
                modifier = Modifier.fillMaxWidth(),
                testTag = "confirm_record_payment_button",
                onClick = {
                    val m = selectedMember ?: return@LimePrimaryButton
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt <= 0.0) {
                        error = "Please enter an amount greater than 0."
                        return@LimePrimaryButton
                    }
                    onRecord(m, amt, method, notes.trim(), if (isRenewal) renewPlan else null)
                }
            )
        }
    }
}

@Composable
fun MonthlyGoalDialog(
    currentGoal: Double,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val c = GcTheme.colors
    var goalText by remember { mutableStateOf(if (currentGoal > 0) currentGoal.toLong().toString() else "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.sheet,
        title = { Text("Set a monthly goal", color = c.textPrimary) },
        text = {
            GcOutlinedTextField(
                value = goalText,
                onValueChange = { goalText = it },
                label = "Monthly target ($currencySymbol)",
                placeholder = "50000",
                keyboardType = KeyboardType.Number
            )
        },
        confirmButton = {
            LimePrimaryButton(text = "Save", onClick = { onSave(goalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0) })
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        }
    )
}
