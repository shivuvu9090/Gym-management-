package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceSource
import com.example.data.model.Member
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GymCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnTealDark
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.Formatters
import com.example.util.ZxingQrAnalyzer
import java.util.concurrent.Executors

@Composable
fun AttendanceScreen(
    members: List<Member>,
    attendance: List<AttendanceRecord>,
    kioskMode: Boolean = false,
    onProcessAttendance: (String, AttendanceSource, (Boolean, String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var scannerActive by remember(kioskMode, hasCameraPerm) { mutableStateOf(kioskMode && hasCameraPerm) }
    var lastResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
        if (granted) scannerActive = true
    }

    val todayKey = Formatters.formatDateKey()
    val monthKey = Formatters.formatMonthYearKey(System.currentTimeMillis())

    val filteredToday = remember(attendance, search, todayKey) {
        attendance.filter {
            it.dateKey == todayKey &&
                (search.isBlank() || it.memberName.contains(search, ignoreCase = true))
        }.sortedByDescending { it.checkInMillis }
    }
    val filteredHistory = remember(attendance, search) {
        attendance.filter {
            search.isBlank() || it.memberName.contains(search, ignoreCase = true) || it.dateKey.contains(search)
        }.sortedByDescending { it.checkInMillis }
    }
    val monthlyCount = remember(attendance, monthKey) {
        attendance.count { it.dateKey.startsWith(monthKey) }
    }
    val todayByMemberId = remember(attendance, todayKey) {
        attendance.filter { it.dateKey == todayKey }.associateBy { it.memberId }
    }
    val matchMembers = remember(members, search) {
        members.filter {
            search.isBlank() || it.fullName.contains(search, ignoreCase = true) || it.phone.contains(search)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(CharcoalBase)) {
        TabRow(selectedTabIndex = selectedTab, containerColor = CharcoalBase) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Scan QR") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Today (${filteredToday.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("History") })
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        GymCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(if (kioskMode) "Fast QR Attendance Kiosk" else "QR Check-In / Check-Out", style = MaterialTheme.typography.titleLarge)
                                    Text("Instant offline check-in · Duplicate protected", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                StatusPill(
                                    "$monthlyCount / mo",
                                    TealBright,
                                    TealPrimary.copy(alpha = 0.16f)
                                )
                            }
                            Spacer(Modifier.height(14.dp))

                            if (scannerActive && hasCameraPerm) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(270.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(2.dp, TealPrimary, RoundedCornerShape(16.dp))
                                ) {
                                    CameraQrPreview(
                                        onQrDetected = { code ->
                                            onProcessAttendance(code, AttendanceSource.QR_SCAN) { ok, msg ->
                                                lastResult = ok to msg
                                            }
                                        }
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { scannerActive = false },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Stop Camera") }
                            } else {
                                Button(
                                    onClick = {
                                        if (hasCameraPerm) {
                                            scannerActive = true
                                        } else {
                                            permLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = OnTealDark),
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("open_qr_scanner_btn")
                                ) {
                                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (hasCameraPerm) "Start QR Camera Scanner" else "Grant Camera Permission & Scan", fontWeight = FontWeight.Bold)
                                }
                            }

                            if (lastResult != null) {
                                val (ok, msg) = lastResult!!
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    color = if (ok) StatusSuccessContainer else StatusErrorContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (ok) StatusSuccess else StatusError
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(msg, style = MaterialTheme.typography.bodyMedium, color = if (ok) StatusSuccess else StatusError)
                                    }
                                }
                            }
                        }
                    }

                    // Manual fallback check-in list
                    item {
                        Text("Manual Check-In / Check-Out", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Search member to check in/out") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TealPrimary) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (matchMembers.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.QrCodeScanner,
                                title = "No Members Found",
                                description = "Register members to generate QR passes and record attendance."
                            )
                        }
                    } else {
                        items(matchMembers, key = { it.id }) { m ->
                            val todayRec = todayByMemberId[m.id]
                            GymCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.fullName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            when {
                                                todayRec == null -> "Not checked in today"
                                                todayRec.checkOutMillis == 0L -> "In since ${Formatters.formatTime(todayRec.checkInMillis)}"
                                                else -> "Done (${Formatters.formatTime(todayRec.checkInMillis)}–${Formatters.formatTime(todayRec.checkOutMillis)})"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (todayRec != null && todayRec.checkOutMillis == 0L) StatusSuccess else TextSecondary
                                        )
                                    }
                                    if (todayRec == null || todayRec.checkOutMillis == 0L) {
                                        FilterChip(
                                            selected = todayRec != null,
                                            onClick = {
                                                onProcessAttendance(m.id, AttendanceSource.MANUAL) { ok, msg ->
                                                    lastResult = ok to msg
                                                }
                                            },
                                            label = { Text(if (todayRec == null) "Check In" else "Check Out") }
                                        )
                                    } else {
                                        StatusPill("Completed", StatusSuccess, StatusSuccessContainer)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> AttendanceListView(filteredToday, search, { search = it }, "No Check-Ins Today", "Scan a member's QR pass to record today's attendance.")
            2 -> AttendanceListView(filteredHistory, search, { search = it }, "No Attendance History", "Monthly and historical attendance logs will appear here.")
        }
    }
}

@Composable
private fun AttendanceListView(
    items: List<AttendanceRecord>,
    search: String,
    onSearch: (String) -> Unit,
    emptyTitle: String,
    emptyDesc: String
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = search,
            onValueChange = onSearch,
            placeholder = { Text("Search by member name or date") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TealPrimary) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) {
            EmptyStateCard(icon = Icons.Outlined.HowToReg, title = emptyTitle, description = emptyDesc)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items, key = { it.id }) { a ->
                    GymCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(a.memberName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${a.dateKey} · ${a.source.replace("_", " ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "In: ${Formatters.formatTime(a.checkInMillis)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = StatusSuccess
                                )
                                Text(
                                    if (a.checkOutMillis > 0) "Out: ${Formatters.formatTime(a.checkOutMillis)}" else "Inside gym",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = TealBright
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraQrPreview(onQrDetected: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(executor, ZxingQrAnalyzer(onQrDetected))
                    }
                try {
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                } catch (_: Exception) {
                    // Camera unavailable on device/emulator
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}
