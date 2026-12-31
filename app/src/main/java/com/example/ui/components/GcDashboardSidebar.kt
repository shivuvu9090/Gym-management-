package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.navigation.GcTab
import com.example.ui.theme.GcLime
import com.example.ui.theme.GcOnLime
import com.example.ui.theme.GcTheme

@Composable
fun GymChiefCrownLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 58.dp, height = 46.dp)) {
        val sx = size.width / 64f
        val sy = size.height / 52f
        val green = GcLime

        // Outer barbell plates
        drawRoundRect(green, Offset(2f * sx, 21f * sy), Size(5f * sx, 12f * sy), CornerRadius(1.6f * sx, 1.6f * sy))
        drawRoundRect(green, Offset(8.5f * sx, 16f * sy), Size(5.5f * sx, 22f * sy), CornerRadius(1.8f * sx, 1.8f * sy))
        drawRoundRect(green, Offset(57f * sx, 21f * sy), Size(5f * sx, 12f * sy), CornerRadius(1.6f * sx, 1.6f * sy))
        drawRoundRect(green, Offset(50f * sx, 16f * sy), Size(5.5f * sx, 22f * sy), CornerRadius(1.8f * sx, 1.8f * sy))

        // Crown outline + subtle glow fill
        val crown = Path().apply {
            moveTo(16f * sx, 39f * sy)
            lineTo(12f * sx, 13f * sy)
            lineTo(24f * sx, 22f * sy)
            lineTo(32f * sx, 8f * sy)
            lineTo(40f * sx, 22f * sy)
            lineTo(52f * sx, 13f * sy)
            lineTo(48f * sx, 39f * sy)
            close()
        }
        drawPath(crown, green.copy(alpha = 0.16f))
        drawPath(crown, green, style = Stroke(width = 4f * sx, join = StrokeJoin.Round, cap = StrokeCap.Round))

        // Crown base bar
        drawRoundRect(green, Offset(16f * sx, 42f * sy), Size(32f * sx, 5f * sy), CornerRadius(2.5f * sx, 2.5f * sy))

        // Inner dumbbell
        drawLine(green, Offset(26f * sx, 30f * sy), Offset(38f * sx, 30f * sy), strokeWidth = 3.6f * sx, cap = StrokeCap.Round)
        drawRoundRect(green, Offset(22f * sx, 24f * sy), Size(4f * sx, 12f * sy), CornerRadius(1.2f * sx, 1.2f * sy))
        drawRoundRect(green, Offset(38f * sx, 24f * sy), Size(4f * sx, 12f * sy), CornerRadius(1.2f * sx, 1.2f * sy))
    }
}

@Composable
fun GcDashboardSidebar(
    currentTab: GcTab,
    onSelectTab: (GcTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = GcTheme.colors
    val infinite = rememberInfiniteTransition(label = "sidebar_fx")
    val auraAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "aura_alpha"
    )
    val heroScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "hero_scale"
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(244.dp)
            .background(Color(0xFF050805))
            .padding(horizontal = 14.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(4.dp))
        GymChiefCrownLogo()
        Spacer(Modifier.height(6.dp))
        Text(
            text = "GymChief",
            fontSize = 23.sp,
            fontWeight = FontWeight.ExtraBold,
            color = GcLime,
            letterSpacing = (-0.5).sp
        )
        Text(
            text = "Train • Track • Grow",
            fontSize = 11.sp,
            color = c.textSecondary,
            letterSpacing = 0.4.sp
        )
        Spacer(Modifier.height(18.dp))

        SidebarNavButton("Dashboard", Icons.Rounded.Home, currentTab == GcTab.HOME, "sb_home") {
            onSelectTab(GcTab.HOME)
        }
        Spacer(Modifier.height(6.dp))
        SidebarNavButton("Members", Icons.Rounded.Groups, currentTab == GcTab.MEMBERS, "sb_members") {
            onSelectTab(GcTab.MEMBERS)
        }
        Spacer(Modifier.height(6.dp))
        SidebarNavButton("Money", Icons.Rounded.AccountBalanceWallet, currentTab == GcTab.MONEY, "sb_money") {
            onSelectTab(GcTab.MONEY)
        }
        Spacer(Modifier.height(6.dp))
        SidebarNavButton("Settings", Icons.Rounded.Settings, currentTab == GcTab.MORE, "sb_settings") {
            onSelectTab(GcTab.MORE)
        }

        Spacer(Modifier.height(16.dp))

        // Bodybuilder Banner with user's uploaded photo + neon-green aura + subtle motion
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
                .heightIn(min = 210.dp, max = 320.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF020402),
            border = BorderStroke(1.dp, GcLime.copy(alpha = 0.34f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.bodybuilder_banner),
                    contentDescription = "Stronger Together",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = heroScale
                            scaleY = heroScale
                        }
                )
                // Pulsing neon-green rim glow overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(GcLime.copy(alpha = 0.16f * auraAlpha), Color.Transparent),
                                radius = 420f
                            )
                        )
                )
                // Smooth top & bottom vignette so caption stays razor-sharp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x99020402),
                                0.18f to Color.Transparent,
                                0.58f to Color.Transparent,
                                0.88f to Color(0xF0020402),
                                1.0f to Color(0xFF020402)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Stronger\nTogether",
                        color = Color.White,
                        fontSize = 19.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Canvas(modifier = Modifier.size(width = 112.dp, height = 10.dp)) {
                        val slash = Path().apply {
                            moveTo(0f, size.height)
                            quadraticTo(size.width * 0.48f, 0f, size.width, size.height * 0.35f)
                        }
                        drawPath(slash, GcLime, style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = GcLime, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("GymChief v1.0", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
        }
    }
}

@Composable
private fun SidebarNavButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val c = GcTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(
                if (selected) Brush.horizontalGradient(
                    listOf(Color(0xFF98FF24), Color(0xFF539E0A), Color(0xCC1B3606))
                ) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag(tag),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) GcOnLime else c.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                fontSize = 14.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) Color.White else c.textSecondary
            )
        }
    }
}
