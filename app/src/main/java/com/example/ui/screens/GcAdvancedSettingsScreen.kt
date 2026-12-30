package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.GymProfileEntity
import com.example.ui.components.*
import com.example.ui.theme.GcTheme
import com.example.util.GymChiefFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GcAdvancedSettingsScreen(
    profile: GymProfileEntity,
    onBack: () -> Unit,
    onSave: (GymProfileEntity) -> Unit
) {
    val c = GcTheme.colors

    var fEnquiries by remember(profile) { mutableStateOf(profile.featureEnquiries) }
    var fPt by remember(profile) { mutableStateOf(profile.featurePersonalTraining) }
    var fExpenses by remember(profile) { mutableStateOf(profile.featureExpenses) }
    var fWorkouts by remember(profile) { mutableStateOf(profile.featureWorkoutPlans) }
    var fDiets by remember(profile) { mutableStateOf(profile.featureDietPlans) }
    var fProducts by remember(profile) { mutableStateOf(profile.featureProducts) }

    var idPrefix by remember(profile) { mutableStateOf(profile.memberIdPrefix) }
    var idPadding by remember(profile) { mutableStateOf(profile.memberIdPadding) }
    var padMenuOpen by remember { mutableStateOf(false) }

    var admissionFee by remember(profile) { mutableStateOf(if (profile.admissionFee > 0) profile.admissionFee.toLong().toString() else "") }
    var chargeMissed by remember(profile) { mutableStateOf(profile.chargeMissedMonths) }
    var payWhenJoin by remember(profile) { mutableStateOf(profile.payWhenJoin) }

    var reqGender by remember(profile) { mutableStateOf(profile.requireGender) }
    var reqDob by remember(profile) { mutableStateOf(profile.requireDob) }
    var reqAddress by remember(profile) { mutableStateOf(profile.requireAddress) }
    var reqEmergency by remember(profile) { mutableStateOf(profile.requireEmergency) }
    var reqPhoto by remember(profile) { mutableStateOf(profile.requirePhoto) }

    var hideAmounts by remember(profile) { mutableStateOf(profile.hideAmountsOnHome) }
    var showHelpBtns by remember(profile) { mutableStateOf(profile.showHelpButtons) }

    val padOptions = listOf(1 to "1, 2, 3 ...", 2 to "01, 02 ...", 3 to "001, 002 ...", 4 to "0001, 0002 ...")
    val exampleCode = GymChiefFormatters.formatMemberCode(idPrefix.trim(), 42L, idPadding)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
            .navigationBarsPadding()
    ) {
        GcTopBar(title = "Advanced settings", onBack = onBack)

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Features", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Text(
                "Switch off what your gym does not use. Nothing is deleted; it is only hidden.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            AdvSwitchRow("Enquiries", checked = fEnquiries, onChange = { fEnquiries = it })
            AdvSwitchRow("Personal training", checked = fPt, onChange = { fPt = it })
            AdvSwitchRow("Expenses", checked = fExpenses, onChange = { fExpenses = it })
            AdvSwitchRow("Workout plans", checked = fWorkouts, onChange = { fWorkouts = it })
            AdvSwitchRow("Diet plans", checked = fDiets, onChange = { fDiets = it })
            AdvSwitchRow("Products", "Protein, supplements and other things the gym sells", fProducts) { fProducts = it }

            Spacer(Modifier.height(6.dp))
            Text("Member ID", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GcOutlinedTextField(
                    value = idPrefix,
                    onValueChange = { idPrefix = it },
                    label = "Prefix",
                    helper = "Optional\nExample: $exampleCode",
                    modifier = Modifier.weight(1f)
                )
                ExposedDropdownMenuBox(
                    expanded = padMenuOpen,
                    onExpandedChange = { padMenuOpen = !padMenuOpen },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = padOptions.firstOrNull { it.first == idPadding }?.second ?: "1, 2, 3 ...",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Number length") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = padMenuOpen) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = c.accent,
                            unfocusedBorderColor = c.inputBorder,
                            focusedLabelColor = c.accent,
                            unfocusedLabelColor = c.textSecondary,
                            focusedTextColor = c.textPrimary,
                            unfocusedTextColor = c.textPrimary
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = padMenuOpen,
                        onDismissRequest = { padMenuOpen = false },
                        containerColor = c.sheet
                    ) {
                        padOptions.forEach { (pad, label) ->
                            DropdownMenuItem(
                                text = { Text(label, color = c.textPrimary) },
                                onClick = { idPadding = pad; padMenuOpen = false }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text("Fees", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            GcOutlinedTextField(
                value = admissionFee,
                onValueChange = { admissionFee = it },
                label = "Admission fee",
                helper = "Added automatically when a new member joins with a plan. Leave empty for none.",
                keyboardType = KeyboardType.Number
            )
            AdvSwitchRow(
                "Charge for missed months",
                "A member who pays late pays for every month since their plan ended, and the reminder says the full amount. Members away longer than the reminder limit start afresh.",
                chargeMissed
            ) { chargeMissed = it }

            Spacer(Modifier.height(6.dp))
            Text("New members", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Text("How do you add members?", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier.weight(1f).clickable { payWhenJoin = true },
                    shape = RoundedCornerShape(10.dp),
                    color = if (payWhenJoin) c.accent else Color.Transparent,
                    border = BorderStroke(1.dp, if (payWhenJoin) c.accent else c.inputBorder)
                ) {
                    Text(
                        "They pay when they join",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (payWhenJoin) FontWeight.Bold else FontWeight.Medium),
                        color = if (payWhenJoin) c.onAccent else c.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
                Surface(
                    modifier = Modifier.weight(1f).clickable { payWhenJoin = false },
                    shape = RoundedCornerShape(10.dp),
                    color = if (!payWhenJoin) c.accent else Color.Transparent,
                    border = BorderStroke(1.dp, if (!payWhenJoin) c.accent else c.inputBorder)
                ) {
                    Text(
                        "Add first, collect fees later",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (!payWhenJoin) FontWeight.Bold else FontWeight.Medium),
                        color = if (!payWhenJoin) c.onAccent else c.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }
            Text(
                if (payWhenJoin) {
                    "Add member takes the payment on the same screen: fee filled in, pick Cash or UPI, Admit. No second page."
                } else {
                    "Add member saves the member right away with balance due, and you can collect fees whenever they pay."
                },
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )

            Text("Must be filled in for every member", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
            AdvSwitchRow("Gender", checked = reqGender, onChange = { reqGender = it })
            AdvSwitchRow("Date of birth", checked = reqDob, onChange = { reqDob = it })
            AdvSwitchRow("Address", checked = reqAddress, onChange = { reqAddress = it })
            AdvSwitchRow("Emergency contact", checked = reqEmergency, onChange = { reqEmergency = it })
            AdvSwitchRow("Photo", checked = reqPhoto, onChange = { reqPhoto = it })

            Spacer(Modifier.height(6.dp))
            Text("Privacy", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            AdvSwitchRow(
                title = "Hide amounts on Home",
                subtitle = "Money totals stay hidden until you tap the eye. Useful when staff use this phone.",
                checked = hideAmounts,
                showQuestionMark = true,
                onChange = { hideAmounts = it }
            )
            AdvSwitchRow(
                title = "Show help buttons (?)",
                subtitle = "A small ? next to options explains them in simple words, in your language",
                checked = showHelpBtns,
                onChange = { showHelpBtns = it }
            )

            Spacer(Modifier.height(8.dp))
            LimePrimaryButton(
                text = "Save",
                modifier = Modifier.fillMaxWidth(),
                testTag = "advanced_settings_save_button",
                onClick = {
                    onSave(
                        profile.copy(
                            featureEnquiries = fEnquiries,
                            featurePersonalTraining = fPt,
                            featureExpenses = fExpenses,
                            featureWorkoutPlans = fWorkouts,
                            featureDietPlans = fDiets,
                            featureProducts = fProducts,
                            memberIdPrefix = idPrefix.trim(),
                            memberIdPadding = idPadding,
                            admissionFee = admissionFee.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            chargeMissedMonths = chargeMissed,
                            payWhenJoin = payWhenJoin,
                            requireGender = reqGender,
                            requireDob = reqDob,
                            requireAddress = reqAddress,
                            requireEmergency = reqEmergency,
                            requirePhoto = reqPhoto,
                            hideAmountsOnHome = hideAmounts,
                            showHelpButtons = showHelpBtns
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun AdvSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    showQuestionMark: Boolean = false,
    onChange: (Boolean) -> Unit
) {
    val c = GcTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                if (showQuestionMark) {
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Outlined.HelpOutline, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
        }
        GcSwitch(checked = checked, onCheckedChange = onChange)
    }
}
