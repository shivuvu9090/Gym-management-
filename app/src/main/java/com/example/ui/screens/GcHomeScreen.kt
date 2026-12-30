package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.GymProfileEntity
import com.example.data.local.MemberEntity
import com.example.ui.components.*
import com.example.ui.theme.GcTheme
import com.example.util.GymChiefFormatters
import com.example.util.GymChiefIntents
import com.example.viewmodel.HomeStats

@Composable
fun GcHomeScreen(
    profile: GymProfileEntity,
    stats: HomeStats,
    members: List<MemberEntity>,
    amountsRevealed: Boolean,
    onToggleReveal: () -> Unit,
    onRecordPayment: () -> Unit,
    onAddMember: () -> Unit,
    onImportMembers: () -> Unit,
    onLoadSampleMembers: () -> Unit,
    onClearSampleMembers: () -> Unit,
    onHideSetupHelp: () -> Unit,
    onSetMonthlyGoal: (Double) -> Unit,
    onOpenTodayReport: () -> Unit,
    onOpenDues: () -> Unit,
    onOpenPt: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val c = GcTheme.colors
    val context = LocalContext.current
    var showHelp by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    val hideMoney = profile.hideAmountsOnHome && !amountsRevealed
    val hasSample = members.any { it.isSample }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 18.dp)
    ) {
        // Curved Hero Header Panel (matches screenshot pixel-for-pixel)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            color = c.heroSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // Top Row: Avatar + Gym name + Date | ? Search Bell
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(c.border)
                            .clickable(onClick = onOpenProfile)
                            .testTag("home_gym_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profile.logoUri.isNotBlank()) {
                            AsyncImage(
                                model = profile.logoUri,
                                contentDescription = profile.gymName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(
                                text = profile.gymName.firstOrNull()?.uppercase() ?: "S",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenProfile)) {
                        Text(
                            text = profile.gymName.ifBlank { "Sindagi" },
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                            color = c.textPrimary
                        )
                        Text(
                            text = GymChiefFormatters.fullTodayHeader(),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                    if (profile.showHelpButtons) {
                        IconButton(onClick = { showHelp = true }, modifier = Modifier.testTag("home_help_button")) {
                            Icon(Icons.Outlined.HelpOutline, contentDescription = "Help", tint = c.textSecondary)
                        }
                    }
                    IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("home_search_button")) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search members", tint = c.textPrimary)
                    }
                    IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("home_notifications_button")) {
                        Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = c.textPrimary)
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Collected today
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Collected today",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    if (profile.hideAmountsOnHome) {
                        IconButton(onClick = onToggleReveal) {
                            Icon(
                                imageVector = if (amountsRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (amountsRevealed) "Hide amounts" else "Show amounts",
                                tint = c.accent
                            )
                        }
                    }
                }
                Text(
                    text = GymChiefFormatters.currency(stats.collectedToday, profile.currencySymbol, hideMoney),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                    color = c.textPrimary
                )

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = c.divider, thickness = 1.dp)
                Spacer(Modifier.height(12.dp))

                // This month vs Last month
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text("This month", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = GymChiefFormatters.currency(stats.collectedThisMonth, profile.currencySymbol, hideMoney),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary
                        )
                        Text(
                            text = "Last month ${GymChiefFormatters.currency(stats.collectedLastMonth, profile.currencySymbol, hideMoney)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textMuted
                        )
                    }
                }

                // Goal progress bar if goal is set
                if (profile.monthlyGoal > 0) {
                    val progress = (stats.collectedThisMonth / profile.monthlyGoal).coerceIn(0.0, 1.0).toFloat()
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = c.accent,
                        trackColor = c.divider
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Goal link & Today's report link
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val goalLabel = if (profile.monthlyGoal > 0) {
                        "Goal: ${GymChiefFormatters.currency(profile.monthlyGoal, profile.currencySymbol, hideMoney)}"
                    } else "Set a monthly goal"
                    Text(
                        text = goalLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = c.accent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { showGoalDialog = true }
                            .padding(vertical = 8.dp)
                            .testTag("set_monthly_goal_link")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onOpenTodayReport)
                            .padding(vertical = 8.dp)
                            .testTag("see_today_report_link")
                    ) {
                        Text("See today's report", style = MaterialTheme.typography.labelLarge, color = c.accent)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = c.accent, modifier = Modifier.size(15.dp))
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Primary Actions Row: Record payment | Add member
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    LimePrimaryButton(
                        text = "Record payment",
                        icon = Icons.Rounded.CurrencyRupee,
                        onClick = onRecordPayment,
                        modifier = Modifier.weight(1f),
                        testTag = "home_record_payment_button"
                    )
                    DarkOutlinedButton(
                        text = "Add member",
                        icon = Icons.Outlined.PersonAddAlt,
                        onClick = onAddMember,
                        modifier = Modifier.weight(1f),
                        testTag = "home_add_member_button"
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Trial badge
            Text(
                text = "Trial · ${stats.trialDaysLeft} days left",
                style = MaterialTheme.typography.labelMedium,
                color = c.textSecondary,
                modifier = Modifier.padding(start = 2.dp)
            )

            // Empty members onboarding card (exact screenshot match)
            if (members.isEmpty()) {
                GcCard(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = "Add your first member",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        color = c.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Add members one by one, or bring in your whole list from a spreadsheet or your contacts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                    Spacer(Modifier.height(18.dp))
                    LimePrimaryButton(
                        text = "Add member",
                        icon = Icons.Outlined.PersonAddAlt,
                        onClick = onAddMember,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "first_member_add_button"
                    )
                    Spacer(Modifier.height(10.dp))
                    DarkOutlinedButton(
                        text = "Import members",
                        onClick = onImportMembers,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "first_member_import_button"
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = onLoadSampleMembers,
                        modifier = Modifier.align(Alignment.CenterHorizontally).testTag("load_sample_members_button")
                    ) {
                        Text(
                            "Show me with sample members",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.accent
                        )
                    }
                }
            } else if (hasSample) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.oliveIconBg,
                    border = BorderStroke(1.dp, c.olivePill)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Viewing sample members", style = MaterialTheme.typography.bodySmall, color = c.accent)
                        Text(
                            "Clear samples",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary,
                            modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onClearSampleMembers).padding(8.dp)
                        )
                    }
                }
            }

            // Free setup help card (navy blue tint from screenshot — WhatsApp changed to +91 63666 75503!)
            if (!profile.hideSetupHelpCard) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = c.helpCardBg,
                    border = BorderStroke(1.dp, c.helpCardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = c.helpCardTitle,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Free setup help",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                color = c.helpCardTitle
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Chat with the GymChief team on WhatsApp. We help you add your members, fees and reminders.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.helpCardBody
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onHideSetupHelp,
                                modifier = Modifier.testTag("setup_help_hide_button")
                            ) {
                                Text("Hide", style = MaterialTheme.typography.labelLarge, color = c.accent)
                            }
                            Spacer(Modifier.width(4.dp))
                            TextButton(
                                onClick = { GymChiefIntents.openSupportWhatsApp(context) },
                                modifier = Modifier.testTag("setup_help_whatsapp_button")
                            ) {
                                Text("Chat on WhatsApp", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = c.accent)
                            }
                        }
                    }
                }
            }

            // Do now section
            if (profile.featureWorkoutPlans) {
                Text(
                    text = "Do now",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                    color = c.textPrimary
                )
                GcCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FitnessCenter,
                            contentDescription = null,
                            tint = c.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Send workout",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            modifier = Modifier.minimumInteractiveComponentSize().clickable {
                                val msg = "Good morning from ${profile.gymName}! Here is today's workout focus: Warm-up 10 min, main strength circuit, stretching 10 min."
                                val firstPhone = members.firstOrNull()?.phone
                                if (!firstPhone.isNullOrBlank()) {
                                    GymChiefIntents.openWhatsApp(context, firstPhone, msg, profile.countryCode)
                                } else {
                                    GymChiefIntents.shareText(context, msg, "Send today's workout")
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = c.cardElevated,
                            border = BorderStroke(1.dp, c.border)
                        ) {
                            Text(
                                "Today",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            modifier = Modifier.minimumInteractiveComponentSize().clickable {
                                val msg = "Plan ahead! Tomorrow at ${profile.gymName}: Cardio + Core conditioning. See you on time!"
                                GymChiefIntents.shareText(context, msg, "Send tomorrow's workout")
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = c.cardElevated,
                            border = BorderStroke(1.dp, c.border)
                        ) {
                            Text(
                                "Tomorrow",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Members summary section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Members",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                    color = c.textPrimary
                )
                Text(
                    text = "Total ${stats.totalMembers}",
                    style = MaterialTheme.typography.labelLarge,
                    color = c.accent
                )
            }

            GcCard(contentPadding = PaddingValues(0.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MemberStatCell(stats.activeMembers.toString(), "Active", c.statusActive, Modifier.weight(1f))
                    MemberStatCell(stats.endingSoonMembers.toString(), "of these, ending soon", c.statusExpiring, Modifier.weight(1.2f))
                    MemberStatCell(stats.expiredMembers.toString(), "Expired", c.statusExpired, Modifier.weight(1f))
                }
                HorizontalDivider(color = c.divider, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDues)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("home_dues_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dues to collect", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = c.textPrimary)
                        Text("${stats.duesCount} members", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                    Text(
                        GymChiefFormatters.currency(stats.duesTotal, profile.currencySymbol, hideMoney),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.textMuted)
                }
                if (profile.featurePersonalTraining) {
                    HorizontalDivider(color = c.divider, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenPt)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("home_pt_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Personal training", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = c.textPrimary)
                            Text("${stats.ptClients} clients", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.textMuted)
                    }
                }
            }
        }
    }

    if (showHelp) {
        GcHelpBottomSheet(
            topic = HomeHelpTopic,
            initialLanguage = profile.language,
            onDismiss = { showHelp = false },
            onReadGuide = { showHelp = false; onOpenGuide() }
        )
    }
    if (showGoalDialog) {
        MonthlyGoalDialog(
            currentGoal = profile.monthlyGoal,
            currencySymbol = profile.currencySymbol,
            onDismiss = { showGoalDialog = false },
            onSave = { goal ->
                onSetMonthlyGoal(goal)
                showGoalDialog = false
            }
        )
    }
}

@Composable
private fun MemberStatCell(
    value: String,
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    val c = GcTheme.colors
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = c.textPrimary
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
                textAlign = TextAlign.Start
            )
        }
    }
}
