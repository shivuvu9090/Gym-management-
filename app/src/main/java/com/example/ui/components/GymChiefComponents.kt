package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GcTheme
import com.example.util.PeriodFilter

@Composable
fun GcTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    showHelp: Boolean = false,
    helpHighlighted: Boolean = false,
    onHelpClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val c = GcTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (onBack != null) 4.dp else 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = c.textPrimary
                )
            }
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = c.textPrimary,
            modifier = Modifier.weight(1f)
        )
        trailing()
        if (showHelp && onHelpClick != null) {
            IconButton(
                onClick = onHelpClick,
                modifier = Modifier.testTag("help_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.HelpOutline,
                    contentDescription = "Help",
                    tint = if (helpHighlighted) c.accent else c.textSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun GcCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val c = GcTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        color = c.card,
        border = BorderStroke(1.dp, c.border)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun GcMenuGroup(
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = GcTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = c.textMuted,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp, top = 6.dp)
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = c.card,
            border = BorderStroke(1.dp, c.border)
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun GcMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    showDivider: Boolean = true,
    showChevron: Boolean = true,
    testTag: String = title.lowercase().replace(" ", "_")
) {
    val c = GcTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(c.oliveIconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = c.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = c.textPrimary
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = c.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                color = c.divider,
                thickness = 1.dp,
                modifier = Modifier.padding(start = 68.dp, end = 14.dp)
            )
        }
    }
}

@Composable
fun LimePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val c = GcTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 50.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = c.accent,
            contentColor = c.onAccent
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
fun DarkOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    val c = GcTheme.colors
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 50.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, c.inputBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = c.textPrimary
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun GcFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    brightSelected: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    val c = GcTheme.colors
    val bg = when {
        selected && brightSelected -> c.accent
        selected -> c.olivePill
        else -> Color.Transparent
    }
    val fg = when {
        selected && brightSelected -> c.onAccent
        selected -> c.accent
        else -> c.textSecondary
    }
    val borderColor = if (selected) bg else c.inputBorder
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = if (selected) fg else c.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PeriodChipsRow(
    selected: PeriodFilter,
    onSelect: (PeriodFilter) -> Unit,
    periods: List<PeriodFilter> = PeriodFilter.entries
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        periods.forEach { p ->
            GcFilterChip(
                label = p.label,
                selected = selected == p,
                onClick = { onSelect(p) }
            )
        }
    }
}

@Composable
fun GcSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = GcTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = c.onAccent,
            checkedTrackColor = c.accent,
            checkedBorderColor = c.accent,
            uncheckedThumbColor = c.switchThumbOff,
            uncheckedTrackColor = c.switchTrackOff,
            uncheckedBorderColor = c.inputBorder
        )
    )
}

@Composable
fun GcOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    helper: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val c = GcTheme.colors
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = if (placeholder != null) { { Text(placeholder, color = c.textMuted) } } else null,
            singleLine = singleLine,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = c.accent,
                unfocusedBorderColor = c.inputBorder,
                focusedLabelColor = c.accent,
                unfocusedLabelColor = c.textSecondary,
                focusedTextColor = c.textPrimary,
                unfocusedTextColor = c.textPrimary,
                cursorColor = c.accent
            )
        )
        if (!helper.isNullOrBlank()) {
            Text(
                text = helper,
                style = MaterialTheme.typography.bodySmall,
                color = c.textMuted,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun GcEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = GcTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = c.textMuted.copy(alpha = 0.65f),
            modifier = Modifier.size(56.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            color = c.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(22.dp))
            LimePrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

data class HelpTopicContent(
    val title: String,
    val whatIsIt: Map<String, String>,
    val example: Map<String, String>,
    val whenToUse: Map<String, String>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GcHelpBottomSheet(
    topic: HelpTopicContent,
    initialLanguage: String = "en",
    onDismiss: () -> Unit,
    onReadGuide: () -> Unit
) {
    val c = GcTheme.colors
    var lang by remember { mutableStateOf(initialLanguage) }
    val langs = listOf("en" to "English", "kn" to "ಕನ್ನಡ", "hi" to "हिंदी", "ml" to "മലയാളം")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.sheet,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 10.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(c.textMuted)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(c.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.HelpOutline, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(14.dp))
                Text(topic.title, style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                langs.forEach { (code, label) ->
                    GcFilterChip(label = label, selected = lang == code, onClick = { lang = code })
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("What is it?", style = MaterialTheme.typography.titleSmall, color = c.accent)
            Spacer(Modifier.height(6.dp))
            Text(
                text = topic.whatIsIt[lang] ?: topic.whatIsIt["en"].orEmpty(),
                style = MaterialTheme.typography.bodyLarge,
                color = c.textPrimary
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.oliveExampleBg)
                    .border(1.dp, c.olivePill, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Example", style = MaterialTheme.typography.titleSmall, color = c.accent)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = topic.example[lang] ?: topic.example["en"].orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textPrimary
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("When to use it", style = MaterialTheme.typography.titleSmall, color = c.accent)
            Spacer(Modifier.height(6.dp))
            Text(
                text = topic.whenToUse[lang] ?: topic.whenToUse["en"].orEmpty(),
                style = MaterialTheme.typography.bodyLarge,
                color = c.textPrimary
            )
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                DarkOutlinedButton(text = "Read more in the guide", onClick = onReadGuide, modifier = Modifier.weight(1f))
                LimePrimaryButton(text = "Got it", onClick = onDismiss, modifier = Modifier.weight(1f))
            }
        }
    }
}

val HomeHelpTopic = HelpTopicContent(
    title = "Home screen",
    whatIsIt = mapOf(
        "en" to "Your gym today on one screen: money collected, members whose plan ends soon, and members who owe money.",
        "hi" to "आज का आपका जिम एक ही स्क्रीन पर: आज की कमाई, जिनकी मेम्बरशिप जल्द खत्म हो रही है और बकाया फीस।",
        "kn" to "ಇಂದಿನ ನಿಮ್ಮ ಜಿಮ್ ಒಂದೇ ಪರದೆಯಲ್ಲಿ: ಇಂದಿನ ಸಂಗ್ರಹ, ಶೀಘ್ರದಲ್ಲಿ ಮುಗಿಯುವ ಸದಸ್ಯತ್ವಗಳು ಮತ್ತು ಬಾಕಿ ಹಣ.",
        "ml" to "ഇന്നത്തെ നിങ്ങളുടെ ജിം ഒരൊറ്റ സ്ക്രീനിൽ: ഇന്ന് ലഭിച്ച തുക, ഉടൻ അവസാനിക്കുന്ന പ്ലാനുകൾ, ബാക്കി തുക."
    ),
    example = mapOf(
        "en" to "If 3 plans end this week, Home shows those 3 members, so you can remind them.",
        "hi" to "अगर इस हफ्ते 3 प्लान खत्म हो रहे हैं, तो होम पर वे 3 सदस्य दिखेंगे ताकि आप रिमाइंडर भेज सकें।",
        "kn" to "ಈ ವಾರ 3 ಪ್ಲಾನ್‌ಗಳು ಮುಗಿಯುತ್ತಿದ್ದರೆ, ಹೋಮ್ ಅವುಗಳನ್ನು ತೋರಿಸುತ್ತದೆ.",
        "ml" to "ഈ ആഴ്ച 3 പ്ലാനുകൾ അവസാനിക്കുകയാണെങ്കിൽ, ഹോം അത് കാണിക്കും."
    ),
    whenToUse = mapOf(
        "en" to "Open it every morning to see whom to call or remind.",
        "hi" to "हर सुबह इसे खोलें और देखें कि किसे कॉल या रिमाइंडर भेजना है।",
        "kn" to "ಯಾರಿಗೆ ಕರೆ ಮಾಡಬೇಕು ಅಥವಾ ನೆನಪಿಸಬೇಕು ಎಂಬುದನ್ನು ನೋಡಲು ಪ್ರತಿ ಬೆಳಿಗ್ಗೆ ತೆರೆಯಿರಿ.",
        "ml" to "ആരെ വിളിക്കണമെന്നും ഓർമ്മിപ്പിക്കണമെന്നും കാണാൻ എല്ലാ രാവിലെയും തുറക്കുക."
    )
)

val MembersHelpTopic = HelpTopicContent(
    title = "Members screen",
    whatIsIt = mapOf(
        "en" to "Complete list of every gym member with quick search, expiry filters, sorting, call, and WhatsApp reminders.",
        "hi" to "सभी जिम सदस्यों की पूरी सूची, तेज़ खोज, फ़िल्टर, कॉल और व्हाट्सऐप रिमाइंडर के साथ।",
        "kn" to "ಎಲ್ಲಾ ಜಿಮ್ ಸದಸ್ಯರ ಸಂಪೂರ್ಣ ಪಟ್ಟಿ, ಹುಡುಕಾಟ, ಫಿಲ್ಟರ್ ಮತ್ತು ವಾಟ್ಸಾಪ್ ಜ್ಞಾಪನೆಗಳೊಂದಿಗೆ.",
        "ml" to "എല്ലാ ജിം അംഗങ്ങളുടെയും പൂർണ്ണ പട്ടിക, തിരയൽ, ഫിൽട്ടർ, വാട്സ്ആപ്പ് ഓർമ്മപ്പെടുത്തലുകൾ."
    ),
    example = mapOf(
        "en" to "Tap the filter icon to view only Morning batch members with Personal Training.",
        "hi" to "फ़िल्टर आइकन दबाएं और सिर्फ मॉर्निंग बैच या पर्सनल ट्रेनिंग वाले सदस्य देखें।",
        "kn" to "ಮಾರ್ನಿಂಗ್ ಬ್ಯಾಚ್ ಸದಸ್ಯರನ್ನು ನೋಡಲು ಫಿಲ್ಟರ್ ಐಕಾನ್ ಒತ್ತಿ.",
        "ml" to "മോർണിംഗ് ബാച്ച് അംഗങ്ങളെ കാണാൻ ഫിൽട്ടർ ഐക്കൺ അമർത്തുക."
    ),
    whenToUse = mapOf(
        "en" to "Whenever someone joins, renews, or asks about their plan expiry.",
        "hi" to "जब भी कोई नया सदस्य जुड़े, रिन्यू करे या प्लान की तारीख पूछे।",
        "kn" to "ಹೊಸ ಸದಸ್ಯರು ಸೇರಿದಾಗ ಅಥವಾ ಪ್ಲಾನ್ ನವೀಕರಿಸುವಾಗ.",
        "ml" to "പുതിയ അംഗങ്ങൾ ചേരുമ്പോഴോ പ്ലാൻ പുതുക്കുമ്പോഴോ."
    )
)

val MoneyHelpTopic = HelpTopicContent(
    title = "Money screen",
    whatIsIt = mapOf(
        "en" to "Track every fee payment collected by day, week, month, or year. Jump quickly to Dues, Reports, and Expenses.",
        "hi" to "हर दिन, हफ्ते, महीने या साल की फीस कलेक्शन देखें। यहीं से बकाया, रिपोर्ट्स और खर्च खोलें।",
        "kn" to "ದಿನ, ವಾರ, ತಿಂಗಳು ಅಥವಾ ವರ್ಷದ ಶುಲ್ಕ ಸಂಗ್ರಹವನ್ನು ನೋಡಿ.",
        "ml" to "ദിവസം, ആഴ്ച, മാസം, വർഷം തിരിച്ചുള്ള ഫീസ് വരുമാനം ട്രാക്ക് ചെയ്യുക."
    ),
    example = mapOf(
        "en" to "Pick 'This month' to see your exact collection and compare with your monthly goal.",
        "hi" to "'This month' चुनें और इस महीने का कुल कलेक्शन तुरंत देखें।",
        "kn" to "ಈ ತಿಂಗಳ ಒಟ್ಟು ಸಂಗ್ರಹ ನೋಡಲು 'This month' ಆಯ್ಕೆಮಾಡಿ.",
        "ml" to "ഈ മാസത്തെ ആകെ വരുമാനം കാണാൻ 'This month' തിരഞ്ഞെടുക്കുക."
    ),
    whenToUse = mapOf(
        "en" to "Every time a member pays via Cash, UPI, or Bank transfer.",
        "hi" to "हर बार जब कोई सदस्य कैश, UPI या बैंक से फीस दे।",
        "kn" to "ಸದಸ್ಯರು ನಗದು ಅಥವಾ UPI ಮೂಲಕ ಶುಲ್ಕ ಪಾವತಿಸಿದಾಗ.",
        "ml" to "ഒരു അംഗം പണമോ UPI വഴിയോ ഫീസ് അടയ്ക്കുമ്പോഴെല്ലാം."
    )
)

val ReportsHelpTopic = HelpTopicContent(
    title = "Reports screen",
    whatIsIt = mapOf(
        "en" to "Clear business summary showing Net revenue, Outstanding dues, New members, and real Profit after expenses.",
        "hi" to "नेट रेवेन्यू, बकाया फीस, नए सदस्य और खर्च घटाकर असली प्रॉफिट की साफ रिपोर्ट।",
        "kn" to "ನಿವ್ವಳ ಆದಾಯ, ಬಾಕಿ, ಹೊಸ ಸದಸ್ಯರು ಮತ್ತು ಲಾಭದ ಸ್ಪಷ್ಟ ವರದಿ.",
        "ml" to "വരുമാനം, ബാക്കി തുക, പുതിയ അംഗങ്ങൾ, ചെലവ് കഴിഞ്ഞുള്ള ലാഭം എന്നിവയുടെ റിപ്പോർട്ട്."
    ),
    example = mapOf(
        "en" to "Tap Profit to check how much rent and electricity reduced your net income.",
        "hi" to "Profit कार्ड दबाकर देखें कि किराए और बिजली बिल के बाद कितनी बचत हुई।",
        "kn" to "ಖರ್ಚುಗಳ ನಂತರ ಉಳಿದ ಲಾಭ ನೋಡಲು Profit ಟ್ಯಾಪ್ ಮಾಡಿ.",
        "ml" to "ചെലവുകൾ കഴിഞ്ഞുള്ള ലാഭം കാണാൻ Profit ടാപ്പ് ചെയ്യുക."
    ),
    whenToUse = mapOf(
        "en" to "At the end of every week or month to understand gym growth.",
        "hi" to "हर हफ्ते या महीने के अंत में अपने जिम की ग्रोथ देखने के लिए।",
        "kn" to "ಪ್ರತಿ ವಾರ ಅಥವಾ ತಿಂಗಳ ಕೊನೆಯಲ್ಲಿ ಜಿಮ್ ಪ್ರಗತಿ ನೋಡಲು.",
        "ml" to "എല്ലാ ആഴ്ചയുടെയോ മാസത്തിന്റെയോ അവസാനം വളർച്ച കാണാൻ."
    )
)
