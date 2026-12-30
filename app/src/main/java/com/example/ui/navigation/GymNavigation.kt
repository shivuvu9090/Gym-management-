package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CardMembership
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.OwnerPinManager
import com.example.data.local.GymProDatabase
import com.example.data.model.AppRole
import com.example.data.model.GymSettings
import com.example.data.model.Member
import com.example.data.repository.GymRepository
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MemberPortalScreen
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.ReportsSettingsScreen
import com.example.ui.screens.TrainersWorkoutsScreen
import com.example.ui.screens.WhatsappScreen
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.CharcoalDivider
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.viewmodel.GymViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.launch

enum class GymRoute(val title: String, val icon: ImageVector, val primaryTab: Boolean = false) {
    DASHBOARD("Dashboard", Icons.Outlined.Dashboard, true),
    MEMBERS("Members", Icons.Outlined.Groups, true),
    ATTENDANCE("QR Scan", Icons.Outlined.QrCodeScanner, true),
    PAYMENTS("Payments", Icons.Outlined.Payments, true),
    PLANS("Plans", Icons.Outlined.CardMembership, false),
    TRAINERS("Trainers", Icons.Outlined.Person, false),
    WORKOUTS("Workouts", Icons.Outlined.FitnessCenter, false),
    WHATSAPP("WhatsApp", Icons.Outlined.Sms, false),
    NOTIFICATIONS("Alerts", Icons.Outlined.Notifications, false),
    PORTAL("Member Portal", Icons.Outlined.Badge, false),
    REPORTS("Reports", Icons.Outlined.Assessment, false),
    SETTINGS("Settings", Icons.Outlined.Settings, false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GymMainApp(
    role: AppRole,
    pinManager: OwnerPinManager,
    onLockApp: () -> Unit
) {
    val vm: GymViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dao = GymProDatabase.getInstance(app).gymDao()
                GymViewModel(GymRepository(dao))
            }
        }
    )

    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val settingsState by vm.settingsState.collectAsStateWithLifecycle()
    val plansState by vm.plansState.collectAsStateWithLifecycle()
    val membersState by vm.membersState.collectAsStateWithLifecycle()
    val paymentsState by vm.paymentsState.collectAsStateWithLifecycle()
    val attendanceState by vm.attendanceState.collectAsStateWithLifecycle()
    val trainersState by vm.trainersState.collectAsStateWithLifecycle()
    val workoutsState by vm.workoutsState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val whatsappLogsState by vm.whatsappLogsState.collectAsStateWithLifecycle()
    val auditLogsState by vm.auditLogsState.collectAsStateWithLifecycle()
    val metrics by vm.dashboardMetrics.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    val settings = (settingsState as? UiState.Success)?.data ?: GymSettings()
    val plans = (plansState as? UiState.Success)?.data.orEmpty()
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
    val trainers = (trainersState as? UiState.Success)?.data.orEmpty()
    val workouts = (workoutsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val whatsappLogs = (whatsappLogsState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(Unit) {
        vm.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Dedicated ultra-fast QR Attendance Kiosk Mode
    if (role == AppRole.QR_KIOSK) {
        BackHandler { onLockApp() }
        Scaffold(
            containerColor = CharcoalBase,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("QR Attendance", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${settings.gymName} · Fast Kiosk",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = TealBright
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onLockApp, modifier = Modifier.testTag("kiosk_back_btn")) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to Role Lock", tint = TealBright)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface)
                )
            }
        ) { inner ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
            ) {
                AttendanceScreen(
                    members = members,
                    attendance = attendance,
                    kioskMode = true,
                    onProcessAttendance = { code, src, cb -> vm.processAttendance(code, src, cb) }
                )
            }
        }
        return
    }

    val isTrainer = role == AppRole.TRAINER
    val allowedRoutes = remember(isTrainer) {
        if (isTrainer) {
            listOf(GymRoute.ATTENDANCE, GymRoute.MEMBERS, GymRoute.WORKOUTS)
        } else {
            GymRoute.entries
        }
    }
    val primaryTabs = remember(isTrainer) {
        if (isTrainer) {
            listOf(GymRoute.ATTENDANCE, GymRoute.MEMBERS, GymRoute.WORKOUTS)
        } else {
            GymRoute.entries.filter { it.primaryTab }
        }
    }
    val homeRoute = if (isTrainer) GymRoute.ATTENDANCE else GymRoute.DASHBOARD

    var route by remember(role) { mutableStateOf(homeRoute) }
    var selectedMember by remember(role) { mutableStateOf<Member?>(null) }
    var openAddMember by remember { mutableStateOf(false) }
    var openRecordPayment by remember { mutableStateOf(false) }

    if (route != homeRoute && selectedMember == null) {
        BackHandler { route = homeRoute }
    }

    val navigate: (GymRoute) -> Unit = { target ->
        if (target in allowedRoutes) {
            route = target
            if (target != GymRoute.MEMBERS) selectedMember = null
        }
        scope.launch { drawerState.close() }
    }

    val roleAccent = if (isTrainer) StatusWarning else TealPrimary

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = CharcoalSurface) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("GYM PRO", style = MaterialTheme.typography.headlineMedium, color = NavyDeep)
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                color = roleAccent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    role.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = roleAccent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            "${settings.gymName} · ${settings.ownerName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    allowedRoutes.forEach { item ->
                        NavigationDrawerItem(
                            icon = {
                                if (!isTrainer && item == GymRoute.NOTIFICATIONS && metrics.unreadNotifications > 0) {
                                    BadgedBox(badge = { Badge { Text("${metrics.unreadNotifications}") } }) {
                                        Icon(item.icon, contentDescription = null)
                                    }
                                } else {
                                    Icon(item.icon, contentDescription = null)
                                }
                            },
                            label = { Text(item.title) },
                            selected = route == item,
                            onClick = { navigate(item) },
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .testTag("drawer_nav_${item.name.lowercase()}")
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = TealBright) },
                        label = { Text("Lock / Switch Role") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onLockApp()
                        },
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("drawer_switch_role_btn")
                    )
                    Spacer(Modifier.height(14.dp))
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            "App Developer",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary
                        )
                        Text(
                            "Shivaraj Biradar",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = TealBright
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(CharcoalBase)) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = CharcoalSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.Menu, contentDescription = "Open Menu", tint = TealBright)
                        }
                        Spacer(Modifier.height(8.dp))
                        primaryTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = route == tab,
                                onClick = { navigate(tab) },
                                icon = { Icon(tab.icon, contentDescription = tab.title) },
                                label = { Text(tab.title) }
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = CharcoalBase,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        if (selectedMember == null) {
                            Column {
                                TopAppBar(
                                    title = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                if (route == GymRoute.DASHBOARD) "GYM PRO" else route.title,
                                                style = MaterialTheme.typography.titleLarge
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Surface(
                                                color = roleAccent.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    role.label.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                    color = roleAccent,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    },
                                    navigationIcon = {
                                        if (!useRail) {
                                            IconButton(
                                                onClick = { scope.launch { drawerState.open() } },
                                                modifier = Modifier.testTag("open_drawer_btn")
                                            ) {
                                                Icon(Icons.Outlined.Menu, contentDescription = "Navigation Menu", tint = TealBright)
                                            }
                                        }
                                    },
                                    actions = {
                                        if (!isTrainer) {
                                            IconButton(
                                                onClick = { navigate(GymRoute.NOTIFICATIONS) },
                                                modifier = Modifier.testTag("topbar_alerts_btn")
                                            ) {
                                                if (metrics.unreadNotifications > 0) {
                                                    BadgedBox(badge = { Badge { Text("${metrics.unreadNotifications}") } }) {
                                                        Icon(Icons.Outlined.Notifications, contentDescription = "Alerts")
                                                    }
                                                } else {
                                                    Icon(Icons.Outlined.Notifications, contentDescription = "Alerts")
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = onLockApp,
                                            modifier = Modifier.testTag("topbar_lock_btn")
                                        ) {
                                            Icon(Icons.Outlined.Lock, contentDescription = "Lock / Switch Role", tint = roleAccent, modifier = Modifier.size(20.dp))
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface)
                                )
                                HorizontalDivider(color = CharcoalDivider, thickness = 1.dp)
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail && selectedMember == null) {
                            Column {
                                HorizontalDivider(color = CharcoalDivider, thickness = 1.dp)
                                NavigationBar(
                                    containerColor = CharcoalSurface,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                primaryTabs.forEach { tab ->
                                    NavigationBarItem(
                                        selected = route == tab,
                                        onClick = { navigate(tab) },
                                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                                        label = { Text(tab.title) },
                                        modifier = Modifier.testTag("bottom_nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (busy) {
                            LinearProgressIndicator(
                                color = TealPrimary,
                                modifier = Modifier.fillMaxWidth().height(2.dp)
                            )
                        }

                        Crossfade(
                            targetState = route,
                            animationSpec = tween(durationMillis = 120),
                            label = "gym_route_transition"
                        ) { current ->
                            when (current) {
                                GymRoute.DASHBOARD -> DashboardScreen(
                                    settings = settings,
                                    metrics = metrics,
                                    onAddMember = {
                                        openAddMember = true
                                        navigate(GymRoute.MEMBERS)
                                    },
                                    onScanQr = { navigate(GymRoute.ATTENDANCE) },
                                    onRecordPayment = {
                                        openRecordPayment = true
                                        navigate(GymRoute.PAYMENTS)
                                    },
                                    onOpenNotifications = { navigate(GymRoute.NOTIFICATIONS) },
                                    onOpenMembers = { navigate(GymRoute.MEMBERS) },
                                    onOpenPayments = { navigate(GymRoute.PAYMENTS) },
                                    onOpenMember = { m ->
                                        selectedMember = m
                                        route = GymRoute.MEMBERS
                                    },
                                    onOpenPlans = { navigate(GymRoute.PLANS) },
                                    onOpenWorkouts = { navigate(GymRoute.WORKOUTS) },
                                    onOpenReports = { navigate(GymRoute.REPORTS) }
                                )

                                GymRoute.MEMBERS -> MembersScreen(
                                    settings = settings,
                                    members = members,
                                    plans = plans,
                                    trainers = trainers,
                                    workouts = workouts,
                                    payments = payments,
                                    attendance = attendance,
                                    selectedMember = selectedMember,
                                    openCreateOnLaunch = openAddMember && !isTrainer,
                                    onClearCreateOnLaunch = { openAddMember = false },
                                    onSelectMember = { selectedMember = it },
                                    onSaveMember = { m, method, done -> vm.saveMember(m, method) { done() } },
                                    onDeleteMember = { m, done -> vm.deleteMember(m, done) },
                                    onRenewMember = { m, plan, paid, method, done -> vm.renewMember(m, plan, paid, method, done) },
                                    onRecordPayment = { m, amt, method, note -> vm.recordPayment(m, amt, method, note) },
                                    onSendWhatsapp = { m, tmpl, text -> vm.sendWhatsapp(m, tmpl, text) },
                                    onOpenPlans = { navigate(GymRoute.PLANS) },
                                    isTrainerMode = isTrainer
                                )

                                GymRoute.ATTENDANCE -> AttendanceScreen(
                                    members = members,
                                    attendance = attendance,
                                    kioskMode = false,
                                    onProcessAttendance = { code, src, cb -> vm.processAttendance(code, src, cb) }
                                )

                                GymRoute.PAYMENTS -> PaymentsScreen(
                                    settings = settings,
                                    members = members,
                                    payments = payments,
                                    openRecordOnLaunch = openRecordPayment,
                                    onClearRecordOnLaunch = { openRecordPayment = false },
                                    onRecordPayment = { m, amt, method, note -> vm.recordPayment(m, amt, method, note) }
                                )

                                GymRoute.PLANS -> PlansScreen(
                                    plans = plans,
                                    onSavePlan = { p, done -> vm.savePlan(p, done) },
                                    onDeletePlan = { vm.deletePlan(it) },
                                    onAddStandardPlans = { vm.addStandardPlans() }
                                )

                                GymRoute.TRAINERS -> TrainersWorkoutsScreen(
                                    initialTab = 0,
                                    trainers = trainers,
                                    workouts = workouts,
                                    members = members,
                                    onSaveTrainer = { t, done -> vm.saveTrainer(t, done) },
                                    onDeleteTrainer = { vm.deleteTrainer(it) },
                                    onSaveWorkout = { w, done -> vm.saveWorkoutPlan(w, done) },
                                    onDeleteWorkout = { vm.deleteWorkoutPlan(it) },
                                    onAssignWorkout = { id, wk -> vm.assignWorkoutToMember(id, wk) },
                                    isTrainerMode = isTrainer
                                )

                                GymRoute.WORKOUTS -> TrainersWorkoutsScreen(
                                    initialTab = 1,
                                    trainers = trainers,
                                    workouts = workouts,
                                    members = members,
                                    onSaveTrainer = { t, done -> vm.saveTrainer(t, done) },
                                    onDeleteTrainer = { vm.deleteTrainer(it) },
                                    onSaveWorkout = { w, done -> vm.saveWorkoutPlan(w, done) },
                                    onDeleteWorkout = { vm.deleteWorkoutPlan(it) },
                                    onAssignWorkout = { id, wk -> vm.assignWorkoutToMember(id, wk) },
                                    isTrainerMode = isTrainer
                                )

                                GymRoute.WHATSAPP -> WhatsappScreen(
                                    settings = settings,
                                    members = members,
                                    logs = whatsappLogs,
                                    onSendMessage = { m, t, txt -> vm.sendWhatsapp(m, t, txt) },
                                    onRetryLog = { vm.retryWhatsapp(it) },
                                    onOpenSettings = { navigate(GymRoute.SETTINGS) }
                                )

                                GymRoute.NOTIFICATIONS -> NotificationsScreen(
                                    notifications = notifications,
                                    onMarkRead = { vm.markNotificationRead(it) },
                                    onMarkAllRead = { vm.markAllNotificationsRead() },
                                    onRunSweep = { vm.runReminderSweep() }
                                )

                                GymRoute.PORTAL -> MemberPortalScreen(
                                    settings = settings,
                                    members = members,
                                    payments = payments,
                                    attendance = attendance
                                )

                                GymRoute.REPORTS -> ReportsSettingsScreen(
                                    initialTab = 0,
                                    settings = settings,
                                    members = members,
                                    payments = payments,
                                    attendance = attendance,
                                    auditLogs = auditLogs,
                                    onSaveSettings = { vm.saveSettings(it) },
                                    onBuildBackupJson = { vm.buildBackupJson() },
                                    onRestoreBackupJson = { vm.restoreBackupJson(it) },
                                    onVerifyPin = { pinManager.verifyPin(it) },
                                    onChangePin = { pinManager.setPin(it) },
                                    onChangeTrainerPin = { pinManager.setTrainerPin(it) },
                                    onLockApp = onLockApp,
                                    onMessage = { vm.emitMessage(it) }
                                )

                                GymRoute.SETTINGS -> ReportsSettingsScreen(
                                    initialTab = 1,
                                    settings = settings,
                                    members = members,
                                    payments = payments,
                                    attendance = attendance,
                                    auditLogs = auditLogs,
                                    onSaveSettings = { vm.saveSettings(it) },
                                    onBuildBackupJson = { vm.buildBackupJson() },
                                    onRestoreBackupJson = { vm.restoreBackupJson(it) },
                                    onVerifyPin = { pinManager.verifyPin(it) },
                                    onChangePin = { pinManager.setPin(it) },
                                    onChangeTrainerPin = { pinManager.setTrainerPin(it) },
                                    onLockApp = onLockApp,
                                    onMessage = { vm.emitMessage(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
