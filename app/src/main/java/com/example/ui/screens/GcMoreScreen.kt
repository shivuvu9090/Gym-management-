package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.GymProfileEntity
import com.example.ui.components.GcCard
import com.example.ui.components.GcMenuGroup
import com.example.ui.components.GcMenuRow
import com.example.ui.components.GcTopBar
import com.example.ui.theme.GcTheme
import com.example.util.GymChiefFormatters
import com.example.util.GymChiefIntents

object MoreRoute {
    const val PROFILE = "gym_profile"
    const val PLANS = "membership_plans"
    const val GROUPS = "member_groups"
    const val DUES = "dues"
    const val REMINDERS = "send_reminders"
    const val TEMPLATES = "message_templates"
    const val PAYMENT_QR = "payment_qr"
    const val PT = "personal_training"
    const val ENQUIRIES = "enquiries"
    const val EXPENSES = "expenses"
    const val PRODUCTS = "products"
    const val WORKOUTS = "workout_plans"
    const val DIETS = "diet_plans"
    const val FOOD_LIST = "food_list"
    const val EXERCISE_LIBRARY = "exercise_library"
    const val BACKUP = "backup_restore"
    const val IMPORT_MEMBERS = "import_members"
    const val DOOR_MACHINE = "door_machine"
    const val SUBSCRIPTION = "subscription"
    const val RECEIPTS = "receipts_documents"
    const val PAYMENT_METHODS = "payment_methods"
    const val REMINDER_SETTINGS = "reminder_settings"
    const val NOTIFICATIONS = "notifications"
    const val APPEARANCE = "appearance"
    const val LANGUAGE = "language"
    const val SECURITY = "security"
    const val ADVANCED = "advanced_settings"
    const val USER_GUIDE = "user_guide"
    const val ABOUT = "about_privacy"
}

@Composable
fun GcMoreScreen(
    profile: GymProfileEntity,
    trialDaysLeft: Int,
    onNavigate: (String) -> Unit,
    onLockApp: () -> Unit
) {
    val c = GcTheme.colors
    val context = LocalContext.current
    val backupSubtitle = if (profile.lastBackupMillis > 0L) {
        "Last backup ${GymChiefFormatters.shortDate(profile.lastBackupMillis)}"
    } else "Never backed up"

    val themeLabel = when (profile.themeMode) {
        "dark" -> "Dark"
        "light" -> "Light"
        else -> "Same as phone"
    }
    val languageLabel = when (profile.language) {
        "hi" -> "हिंदी"
        "kn" -> "ಕನ್ನಡ"
        "ml" -> "മലയാളം"
        else -> "English"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        GcTopBar(title = "More")

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Gym Profile Header Card (matches screenshot)
            GcCard(
                onClick = { onNavigate(MoreRoute.PROFILE) },
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(c.border),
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
                                style = MaterialTheme.typography.titleLarge,
                                color = c.textPrimary
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.gymName.ifBlank { "Sindagi" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary
                        )
                        Text(
                            text = "Name, logo, receipts and rules",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.accent)
                }
            }

            // FEES AND REMINDERS
            GcMenuGroup(title = "Fees and reminders") {
                GcMenuRow(Icons.Outlined.CardMembership, "Membership plans", onClick = { onNavigate(MoreRoute.PLANS) })
                GcMenuRow(Icons.Outlined.Groups, "Member groups", onClick = { onNavigate(MoreRoute.GROUPS) })
                GcMenuRow(Icons.Outlined.AccountBalanceWallet, "Dues", onClick = { onNavigate(MoreRoute.DUES) })
                GcMenuRow(Icons.Outlined.NotificationsActive, "Send reminders", onClick = { onNavigate(MoreRoute.REMINDERS) })
                GcMenuRow(Icons.Outlined.ChatBubbleOutline, "Message templates", onClick = { onNavigate(MoreRoute.TEMPLATES) })
                GcMenuRow(
                    icon = Icons.Outlined.QrCode2,
                    title = "Payment QR code",
                    subtitle = if (profile.upiId.isNotBlank()) profile.upiId else if (profile.qrImageUri.isNotBlank()) "Image QR added" else "Not added yet",
                    onClick = { onNavigate(MoreRoute.PAYMENT_QR) },
                    showDivider = false
                )
            }

            // TRAINING AND BUSINESS
            GcMenuGroup(title = "Training and business") {
                if (profile.featurePersonalTraining) {
                    GcMenuRow(Icons.Outlined.FitnessCenter, "Personal training", onClick = { onNavigate(MoreRoute.PT) })
                }
                if (profile.featureEnquiries) {
                    GcMenuRow(Icons.Outlined.PersonSearch, "Enquiries", onClick = { onNavigate(MoreRoute.ENQUIRIES) })
                }
                if (profile.featureExpenses) {
                    GcMenuRow(Icons.Outlined.ReceiptLong, "Expenses", onClick = { onNavigate(MoreRoute.EXPENSES) })
                }
                if (profile.featureProducts) {
                    GcMenuRow(
                        icon = Icons.Outlined.Storefront,
                        title = "Products",
                        subtitle = "Protein, supplements and other things the gym sells",
                        onClick = { onNavigate(MoreRoute.PRODUCTS) }
                    )
                }
                if (profile.featureWorkoutPlans) {
                    GcMenuRow(Icons.Outlined.Checklist, "Workout plans", onClick = { onNavigate(MoreRoute.WORKOUTS) })
                }
                if (profile.featureDietPlans) {
                    GcMenuRow(Icons.Outlined.Restaurant, "Diet plans", onClick = { onNavigate(MoreRoute.DIETS) })
                }
                GcMenuRow(Icons.Outlined.Fastfood, "Food list", onClick = { onNavigate(MoreRoute.FOOD_LIST) })
                GcMenuRow(
                    icon = Icons.Outlined.SelfImprovement,
                    title = "Exercise library",
                    onClick = { onNavigate(MoreRoute.EXERCISE_LIBRARY) },
                    showDivider = false
                )
            }

            // DATA AND SUBSCRIPTION
            GcMenuGroup(title = "Data and subscription") {
                GcMenuRow(Icons.Outlined.CloudUpload, "Backup and restore", subtitle = backupSubtitle, onClick = { onNavigate(MoreRoute.BACKUP) })
                GcMenuRow(Icons.Outlined.FileUpload, "Import members", onClick = { onNavigate(MoreRoute.IMPORT_MEMBERS) })
                GcMenuRow(
                    icon = Icons.Outlined.Fingerprint,
                    title = "Door machine",
                    subtitle = "Fingerprint or face machine · block, allow, who came",
                    onClick = { onNavigate(MoreRoute.DOOR_MACHINE) }
                )
                GcMenuRow(
                    icon = Icons.Outlined.WorkspacePremium,
                    title = "Subscription",
                    subtitle = "Free trial · $trialDaysLeft days left",
                    onClick = { onNavigate(MoreRoute.SUBSCRIPTION) },
                    showDivider = false
                )
            }

            // SETTINGS
            GcMenuGroup(title = "Settings") {
                GcMenuRow(
                    icon = Icons.Outlined.Receipt,
                    title = "Receipts and documents",
                    subtitle = "Colours, signature, paper size, GST",
                    onClick = { onNavigate(MoreRoute.RECEIPTS) }
                )
                GcMenuRow(Icons.Outlined.Payments, "Payment methods", onClick = { onNavigate(MoreRoute.PAYMENT_METHODS) })
                GcMenuRow(Icons.Outlined.Tune, "Reminder settings", onClick = { onNavigate(MoreRoute.REMINDER_SETTINGS) })
                GcMenuRow(Icons.Outlined.Notifications, "Notifications", onClick = { onNavigate(MoreRoute.NOTIFICATIONS) })
                GcMenuRow(
                    icon = Icons.Outlined.DarkMode,
                    title = "Appearance and colour",
                    subtitle = themeLabel,
                    onClick = { onNavigate(MoreRoute.APPEARANCE) }
                )
                GcMenuRow(
                    icon = Icons.Outlined.Language,
                    title = "Language",
                    subtitle = languageLabel,
                    onClick = { onNavigate(MoreRoute.LANGUAGE) }
                )
                GcMenuRow(Icons.Outlined.Shield, "Security", onClick = { onNavigate(MoreRoute.SECURITY) })
                GcMenuRow(
                    icon = Icons.Outlined.SettingsSuggest,
                    title = "Advanced settings",
                    subtitle = "Features, member ID, fees, privacy",
                    onClick = { onNavigate(MoreRoute.ADVANCED) }
                )
                GcMenuRow(
                    icon = Icons.Outlined.MenuBook,
                    title = "User guide",
                    subtitle = "How to use every feature, the door machine too",
                    onClick = { onNavigate(MoreRoute.USER_GUIDE) }
                )
                GcMenuRow(
                    icon = Icons.Outlined.Info,
                    title = "About and privacy",
                    onClick = { onNavigate(MoreRoute.ABOUT) },
                    showDivider = false
                )
            }

            // HELP AND SUPPORT (EXACT requested replacements: +91 63666 75503 & shivarajbiradar656@gmail.com!)
            GcMenuGroup(title = "Help and support") {
                GcMenuRow(
                    icon = Icons.Outlined.PictureAsPdf,
                    title = "View demo PDF",
                    subtitle = "Open 4-page GymChief brochure for gym owners",
                    onClick = { GymChiefIntents.viewDemoPdf(context) },
                    testTag = "more_view_demo_pdf"
                )
                GcMenuRow(
                    icon = Icons.Outlined.Share,
                    title = "Share demo PDF",
                    subtitle = "Send brochure straight to WhatsApp or email",
                    onClick = { GymChiefIntents.shareDemoPdf(context) },
                    testTag = "more_share_demo_pdf"
                )
                GcMenuRow(
                    icon = Icons.Outlined.Chat,
                    title = "Chat on WhatsApp",
                    subtitle = "Free help from the GymChief team · ${GymChiefIntents.SUPPORT_PHONE_DISPLAY}",
                    onClick = { GymChiefIntents.openSupportWhatsApp(context) },
                    testTag = "more_whatsapp_support"
                )
                GcMenuRow(
                    icon = Icons.Outlined.Email,
                    title = "Contact us",
                    subtitle = GymChiefIntents.SUPPORT_EMAIL,
                    onClick = { GymChiefIntents.openSupportEmail(context, subject = "GymChief Support") },
                    testTag = "more_contact_email"
                )
                GcMenuRow(
                    icon = Icons.Outlined.BugReport,
                    title = "Report a problem",
                    subtitle = "Something not working? Tell us and we will fix it as soon as possible.",
                    onClick = {
                        GymChiefIntents.openSupportEmail(
                            context,
                            subject = "GymChief Bug Report",
                            body = "Hi Shivaraj,\n\nI found an issue in GymChief:\n"
                        )
                    },
                    showDivider = false,
                    testTag = "more_report_problem"
                )
            }

            // Lock the app now button card
            GcMenuGroup {
                GcMenuRow(
                    icon = Icons.Outlined.Lock,
                    title = "Lock the app now",
                    onClick = onLockApp,
                    showDivider = false,
                    showChevron = false,
                    testTag = "more_lock_app"
                )
            }
        }
    }
}
