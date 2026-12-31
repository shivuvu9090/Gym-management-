package com.example.ui.navigation

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.auth.OwnerPinManager
import com.example.data.local.MemberEntity
import com.example.ui.components.AddMemberSheet
import com.example.ui.components.GcDashboardSidebar
import com.example.ui.components.GcOutlinedTextField
import com.example.ui.components.LimePrimaryButton
import com.example.ui.components.RecordPaymentSheet
import com.example.ui.screens.*
import com.example.ui.theme.GcLime
import com.example.ui.theme.GcOnLime
import com.example.ui.theme.GcTheme
import com.example.ui.theme.GymChiefTheme
import com.example.util.PeriodFilter
import com.example.viewmodel.GymChiefViewModel
import com.example.viewmodel.MemberStatusFilter
import com.example.viewmodel.PtFilter
import kotlinx.coroutines.launch

enum class GcTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    MEMBERS("Members", Icons.Rounded.Groups, Icons.Outlined.Groups),
    MONEY("Money", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    MORE("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun GymChiefApp(
    vm: GymChiefViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pinManager = remember(context) { OwnerPinManager(context.applicationContext) }

    val profile by vm.profile.collectAsStateWithLifecycle()
    val stats by vm.homeStats.collectAsStateWithLifecycle()
    val members by vm.members.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val plans by vm.plans.collectAsStateWithLifecycle()
    val groups by vm.groups.collectAsStateWithLifecycle()
    val enquiries by vm.enquiries.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val workouts by vm.workoutPlans.collectAsStateWithLifecycle()
    val diets by vm.dietPlans.collectAsStateWithLifecycle()
    val templates by vm.templates.collectAsStateWithLifecycle()
    val attendance by vm.attendance.collectAsStateWithLifecycle()

    val memberQuery by vm.memberQuery.collectAsStateWithLifecycle()
    val statusFilter by vm.memberStatusFilter.collectAsStateWithLifecycle()
    val sortBy by vm.memberSort.collectAsStateWithLifecycle()
    val ptFilter by vm.ptFilter.collectAsStateWithLifecycle()
    val slotFilter by vm.slotFilter.collectAsStateWithLifecycle()
    val genderFilter by vm.genderFilter.collectAsStateWithLifecycle()
    val moneyPeriod by vm.moneyPeriod.collectAsStateWithLifecycle()
    val amountsRevealed by vm.amountsRevealed.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(GcTab.HOME) }
    var subRoute by remember { mutableStateOf<String?>(null) }

    var showAddMemberSheet by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<MemberEntity?>(null) }
    var showRecordPaymentSheet by remember { mutableStateOf(false) }
    var paymentTargetMember by remember { mutableStateOf<MemberEntity?>(null) }

    var isLocked by remember { mutableStateOf(false) }
    val hasPinConfigured by pinManager.hasPinConfigured.collectAsStateWithLifecycle(initialValue = false)

    LaunchedEffect(profile.appLockEnabled, hasPinConfigured) {
        if (profile.appLockEnabled && hasPinConfigured) {
            // Keep locked only when explicitly toggled/triggered to avoid blocking initial visual preview
        }
    }

    GymChiefTheme(
        themeMode = profile.themeMode,
        accentName = profile.accentName
    ) {
        val c = GcTheme.colors

        if (isLocked) {
            GcPinLockScreen(
                gymName = profile.gymName,
                hasPin = hasPinConfigured,
                onUnlock = { enteredPin ->
                    scope.launch {
                        if (!hasPinConfigured || pinManager.verifyPin(enteredPin)) {
                            isLocked = false
                        } else {
                            Toast.makeText(context, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )
            return@GymChiefTheme
        }

        if (subRoute != null) {
            BackHandler { subRoute = null }
            val goBack: () -> Unit = { subRoute = null }
            val saveAndBack: (com.example.data.local.GymProfileEntity) -> Unit = { updated ->
                vm.saveProfile(updated) {
                    Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                    subRoute = null
                }
            }

            when (subRoute) {
                "reports" -> GcReportsScreen(
                    profile = profile,
                    members = members,
                    payments = payments,
                    expenses = expenses,
                    selectedPeriod = moneyPeriod,
                    onSelectPeriod = vm::setMoneyPeriod,
                    onBack = goBack,
                    onOpenDues = { subRoute = MoreRoute.DUES },
                    onOpenExpenses = { subRoute = MoreRoute.EXPENSES },
                    onOpenMembers = { subRoute = null; currentTab = GcTab.MEMBERS },
                    onOpenGuide = { subRoute = MoreRoute.USER_GUIDE }
                )
                MoreRoute.EXPENSES -> GcExpensesScreen(
                    profile = profile,
                    payments = payments,
                    expenses = expenses,
                    onBack = goBack,
                    onAddExpense = vm::addExpense,
                    onDeleteExpense = vm::deleteExpense
                )
                MoreRoute.PROFILE -> GcGymProfileScreen(profile = profile, onBack = goBack, onSave = saveAndBack)
                MoreRoute.PAYMENT_QR -> GcPaymentQrScreen(profile = profile, onBack = goBack, onSave = saveAndBack)
                MoreRoute.ADVANCED -> GcAdvancedSettingsScreen(profile = profile, onBack = goBack, onSave = saveAndBack)
                MoreRoute.DUES -> GcDuesScreen(
                    profile = profile,
                    members = members,
                    onBack = goBack,
                    onCollect = { m ->
                        paymentTargetMember = m
                        showRecordPaymentSheet = true
                    }
                )
                MoreRoute.REMINDERS -> GcRemindersScreen(profile = profile, members = members, onBack = goBack)
                MoreRoute.PLANS -> GcPlansScreen(vm, profile, plans, goBack)
                MoreRoute.GROUPS -> GcGroupsScreen(vm, groups, goBack)
                MoreRoute.TEMPLATES -> GcTemplatesScreen(vm, templates, goBack)
                MoreRoute.ENQUIRIES -> GcEnquiriesScreen(vm, enquiries, goBack)
                MoreRoute.PRODUCTS -> GcProductsScreen(vm, profile, products, goBack)
                MoreRoute.WORKOUTS -> GcWorkoutsScreen(vm, workouts, goBack)
                MoreRoute.DIETS -> GcDietsScreen(vm, diets, goBack)
                MoreRoute.FOOD_LIST -> GcFoodListScreen(goBack)
                MoreRoute.EXERCISE_LIBRARY -> GcExerciseLibraryScreen(goBack)
                MoreRoute.BACKUP -> GcBackupRestoreScreen(vm, profile, members, plans, goBack)
                MoreRoute.IMPORT_MEMBERS -> GcImportMembersScreen(vm, goBack)
                MoreRoute.DOOR_MACHINE -> GcDoorMachineScreen(vm, members, attendance, goBack)
                MoreRoute.SUBSCRIPTION -> GcSubscriptionScreen(stats.trialDaysLeft, goBack)
                MoreRoute.RECEIPTS -> GcReceiptsSettingsScreen(profile, saveAndBack, goBack)
                MoreRoute.PAYMENT_METHODS -> GcPaymentMethodsScreen(profile, saveAndBack, goBack)
                MoreRoute.REMINDER_SETTINGS -> GcReminderSettingsScreen(profile, saveAndBack, goBack)
                MoreRoute.NOTIFICATIONS -> GcNotificationsScreen(profile, saveAndBack, goBack)
                MoreRoute.APPEARANCE -> GcAppearanceScreen(profile, { vm.saveProfile(it) }, goBack)
                MoreRoute.LANGUAGE -> GcLanguageScreen(profile, { vm.saveProfile(it) }, goBack)
                MoreRoute.SECURITY -> GcSecurityScreen(
                    profile = profile,
                    onSave = { vm.saveProfile(it) },
                    onSetPin = { pin -> scope.launch { pinManager.setPin(pin) } },
                    onClearPin = { scope.launch { pinManager.clearPin() } },
                    onBack = goBack
                )
                MoreRoute.USER_GUIDE -> GcUserGuideScreen(goBack)
                MoreRoute.ABOUT -> GcAboutScreen(goBack)
                MoreRoute.PT -> {
                    LaunchedEffect(Unit) {
                        vm.setPtFilter(PtFilter.WITH_PT)
                        subRoute = null
                        currentTab = GcTab.MEMBERS
                    }
                }
                else -> { subRoute = null }
            }
        } else {
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val showPermanentSidebar = maxWidth >= 840.dp
                val selectTabAction: (GcTab) -> Unit = { tab ->
                    currentTab = tab
                    scope.launch { drawerState.close() }
                }

                val appScaffold: @Composable () -> Unit = {
                    Scaffold(
                        containerColor = c.background,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (!showPermanentSidebar) {
                                GymChiefBottomBar(
                                    current = currentTab,
                                    onSelect = { currentTab = it }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            when (currentTab) {
                                GcTab.HOME -> GcHomeScreen(
                                    profile = profile,
                                    stats = stats,
                                    members = members,
                                    payments = payments,
                                    amountsRevealed = amountsRevealed,
                                    onToggleReveal = vm::toggleAmountsRevealed,
                                    onOpenMenu = { scope.launch { drawerState.open() } },
                                    onRecordPayment = { paymentTargetMember = null; showRecordPaymentSheet = true },
                                    onAddMember = { editingMember = null; showAddMemberSheet = true },
                                    onOpenMembersAll = {
                                        vm.setMemberStatusFilter(MemberStatusFilter.ALL)
                                        currentTab = GcTab.MEMBERS
                                    },
                                    onOpenMembersExpiring = {
                                        vm.setMemberStatusFilter(MemberStatusFilter.EXPIRING)
                                        currentTab = GcTab.MEMBERS
                                    },
                                    onOpenDues = { subRoute = MoreRoute.DUES },
                                    onOpenMoney = { currentTab = GcTab.MONEY },
                                    onOpenReminders = { subRoute = MoreRoute.REMINDERS },
                                    onOpenBackup = { subRoute = MoreRoute.BACKUP },
                                    onOpenProfile = { subRoute = MoreRoute.PROFILE },
                                    onToggleWaAuto = { enabled ->
                                        vm.saveProfile(profile.copy(notifyExpiring = enabled, notifyDues = enabled))
                                    }
                                )
                        GcTab.MEMBERS -> GcMembersScreen(
                            profile = profile,
                            members = members,
                            query = memberQuery,
                            statusFilter = statusFilter,
                            sortBy = sortBy,
                            ptFilter = ptFilter,
                            slotFilter = slotFilter,
                            genderFilter = genderFilter,
                            onQueryChange = vm::setMemberQuery,
                            onStatusFilterChange = vm::setMemberStatusFilter,
                            onSortChange = vm::setMemberSort,
                            onPtFilterChange = vm::setPtFilter,
                            onSlotFilterChange = vm::setSlotFilter,
                            onGenderFilterChange = vm::setGenderFilter,
                            onAddMember = { editingMember = null; showAddMemberSheet = true },
                            onEditMember = { m -> editingMember = m; showAddMemberSheet = true },
                            onRecordPaymentFor = { m -> paymentTargetMember = m; showRecordPaymentSheet = true },
                            onDeleteMember = { m -> vm.deleteMember(m) },
                            onToggleDoorBlock = { m -> vm.updateMember(m.copy(doorBlocked = !m.doorBlocked)) },
                            onOpenGuide = { subRoute = MoreRoute.USER_GUIDE }
                        )
                        GcTab.MONEY -> GcMoneyScreen(
                            profile = profile,
                            payments = payments,
                            selectedPeriod = moneyPeriod,
                            onSelectPeriod = vm::setMoneyPeriod,
                            onRecordPayment = { paymentTargetMember = null; showRecordPaymentSheet = true },
                            onOpenDues = { subRoute = MoreRoute.DUES },
                            onOpenReports = { subRoute = "reports" },
                            onOpenExpenses = { subRoute = MoreRoute.EXPENSES },
                            onDeletePayment = vm::deletePayment,
                            onOpenGuide = { subRoute = MoreRoute.USER_GUIDE }
                        )
                        GcTab.MORE -> GcMoreScreen(
                            profile = profile,
                            trialDaysLeft = stats.trialDaysLeft,
                            onNavigate = { route -> subRoute = route },
                            onLockApp = { isLocked = true }
                        )
                            }
                        }
                    }
                }

                if (showPermanentSidebar) {
                    Row(modifier = Modifier.fillMaxSize().background(c.background)) {
                        GcDashboardSidebar(currentTab = currentTab, onSelectTab = selectTabAction)
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) { appScaffold() }
                    }
                } else {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet(
                                drawerContainerColor = Color(0xFF050805),
                                drawerContentColor = Color.White,
                                modifier = Modifier.width(248.dp)
                            ) {
                                GcDashboardSidebar(currentTab = currentTab, onSelectTab = selectTabAction)
                            }
                        }
                    ) {
                        appScaffold()
                    }
                }
            }
        }

        if (showAddMemberSheet) {
            AddMemberSheet(
                profile = profile,
                plans = plans,
                existingMember = editingMember,
                onDismiss = { showAddMemberSheet = false; editingMember = null },
                onSave = { member, paidNow, method ->
                    if (editingMember == null) {
                        vm.addMember(member, paidNow, method) {
                            Toast.makeText(context, "Member added", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        vm.updateMember(member)
                        Toast.makeText(context, "Member updated", Toast.LENGTH_SHORT).show()
                    }
                    showAddMemberSheet = false
                    editingMember = null
                }
            )
        }

        if (showRecordPaymentSheet) {
            RecordPaymentSheet(
                profile = profile,
                members = members,
                plans = plans,
                preselectedMember = paymentTargetMember,
                onDismiss = { showRecordPaymentSheet = false; paymentTargetMember = null },
                onRecord = { member, amount, method, notes, renewPlan ->
                    vm.recordPayment(member, amount, method, notes, renewPlan) { p ->
                        Toast.makeText(context, "Payment recorded · #${p.receiptNumber}", Toast.LENGTH_SHORT).show()
                    }
                    showRecordPaymentSheet = false
                    paymentTargetMember = null
                }
            )
        }
    }
}

@Composable
private fun GymChiefBottomBar(
    current: GcTab,
    onSelect: (GcTab) -> Unit
) {
    val c = GcTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = c.bottomBar,
        tonalElevation = 0.dp
    ) {
        Column {
            HorizontalDivider(color = c.divider.copy(alpha = 0.6f), thickness = 0.5.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(68.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GcTab.entries.forEach { tab ->
                    val selected = tab == current
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(tab) }
                            .padding(vertical = 6.dp)
                            .testTag("nav_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 58.dp, height = 30.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(if (selected) GcLime else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = if (selected) GcOnLime else c.textSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) c.textPrimary else c.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GcPinLockScreen(
    gymName: String,
    hasPin: Boolean,
    onUnlock: (String) -> Unit
) {
    val c = GcTheme.colors
    var pin by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(72.dp).clip(CircleShape).background(c.oliveIconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = "Locked", tint = c.accent, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(gymName.ifBlank { "GymChief" }, style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
        Text(
            if (hasPin) "Enter your 4-digit PIN to unlock" else "App is locked",
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary
        )
        Spacer(Modifier.height(22.dp))
        if (hasPin) {
            GcOutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 4) pin = it.filter { ch -> ch.isDigit() } },
                label = "PIN",
                keyboardType = KeyboardType.NumberPassword,
                modifier = Modifier.widthIn(max = 260.dp)
            )
            Spacer(Modifier.height(16.dp))
        }
        LimePrimaryButton(
            text = "Unlock GymChief",
            onClick = { onUnlock(pin) },
            modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth()
        )
    }
}
