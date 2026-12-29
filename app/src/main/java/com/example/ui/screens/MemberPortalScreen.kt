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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceRecord
import com.example.data.model.GymSettings
import com.example.data.model.Member
import com.example.data.model.Payment
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GymCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MemberStatusPill
import com.example.ui.components.QrCodeImage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnTealDark
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.Formatters

@Composable
fun MemberPortalScreen(
    settings: GymSettings,
    members: List<Member>,
    payments: List<Payment>,
    attendance: List<AttendanceRecord>
) {
    var activeMemberId by remember { mutableStateOf<String?>(null) }
    val activeMember = members.firstOrNull { it.id == activeMemberId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (activeMember == null) {
            item {
                GymCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = TealPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Member Self-View Portal", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Preview what a member sees: strictly their own profile, status, expiry date, payment history, attendance history, and QR code. No admin tools or other members' records are accessible inside this view.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            if (members.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Badge,
                        title = "No Members Registered",
                        description = "Register members first to preview their isolated self-service pass."
                    )
                }
            } else {
                items(members, key = { it.id }) { m ->
                    GymCard(onClick = { activeMemberId = m.id }, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            MemberAvatar(m.fullName, m.photoUri, 44.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.fullName, style = MaterialTheme.typography.titleMedium)
                                Text(m.planName, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Text("Open Pass", style = MaterialTheme.typography.labelLarge, color = TealBright)
                        }
                    }
                }
            }
        } else {
            val status = Formatters.computeMemberStatus(activeMember.expiryDate)
            val myPayments = payments.filter { it.memberId == activeMember.id }.sortedByDescending { it.paymentDate }
            val myAttendance = attendance.filter { it.memberId == activeMember.id }.sortedByDescending { it.checkInMillis }

            item {
                GymCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(settings.gymName.uppercase(), style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = TealBright)
                        Spacer(Modifier.height(8.dp))
                        MemberAvatar(activeMember.fullName, activeMember.photoUri, 68.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(activeMember.fullName, style = MaterialTheme.typography.headlineSmall)
                        Text(activeMember.phone, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(Modifier.height(8.dp))
                        MemberStatusPill(status)
                        Spacer(Modifier.height(12.dp))
                        Text("Plan: ${activeMember.planName}", style = MaterialTheme.typography.bodyMedium)
                        Text("Valid Until: ${Formatters.formatDate(activeMember.expiryDate)}", style = MaterialTheme.typography.bodyMedium, color = TealBright, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(16.dp))
                        QrCodeImage(content = activeMember.qrToken, size = 190.dp)
                        Spacer(Modifier.height(6.dp))
                        Text("Show this QR code at the front desk", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    }
                }
            }

            item {
                GymCard(modifier = Modifier.fillMaxWidth()) {
                    Text("My Payment History", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Balance Due: ${Formatters.formatInr(activeMember.pendingAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (activeMember.pendingAmount > 0) StatusWarning else StatusSuccess
                    )
                    Spacer(Modifier.height(8.dp))
                    if (myPayments.isEmpty()) {
                        Text("No payments yet.", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    } else {
                        myPayments.forEach { p ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${Formatters.formatDate(p.paymentDate)} · ${p.method}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text(Formatters.formatInr(p.amount), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = StatusSuccess)
                            }
                        }
                    }
                }
            }

            item {
                GymCard(modifier = Modifier.fillMaxWidth()) {
                    Text("My Attendance History (${myAttendance.size})", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    if (myAttendance.isEmpty()) {
                        Text("No check-ins recorded.", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    } else {
                        myAttendance.take(15).forEach { a ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(a.dateKey, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily))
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

            item {
                OutlinedButton(onClick = { activeMemberId = null }, modifier = Modifier.fillMaxWidth()) {
                    Text("Exit Member Portal View")
                }
            }
        }
    }
}
