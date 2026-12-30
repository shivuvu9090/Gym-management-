package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppNotification
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceSource
import com.example.data.model.AuditLog
import com.example.data.model.GymSettings
import com.example.data.model.Member
import com.example.data.model.MemberStatus
import com.example.data.model.MembershipPlan
import com.example.data.model.Payment
import com.example.data.model.PaymentMethod
import com.example.data.model.Trainer
import com.example.data.model.WhatsappLog
import com.example.data.model.WhatsappStatus
import com.example.data.model.WorkoutPlan
import com.example.data.repository.GymRepository
import com.example.util.Formatters
import com.example.util.WhatsappTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class ChartPoint(val label: String, val value: Float)

data class DashboardMetrics(
    val totalMembers: Int = 0,
    val activeMembers: Int = 0,
    val expiringSoonMembers: Int = 0,
    val expiredMembers: Int = 0,
    val totalFeesCollected: Double = 0.0,
    val pendingPayments: Double = 0.0,
    val todayAttendance: Int = 0,
    val monthlyRevenue: Double = 0.0,
    val unreadNotifications: Int = 0,
    val revenueSeries: List<ChartPoint> = emptyList(),
    val growthSeries: List<ChartPoint> = emptyList(),
    val recentMembers: List<Member> = emptyList(),
    val recentPayments: List<Payment> = emptyList(),
    val renewalReminders: List<Member> = emptyList()
)

class GymViewModel(
    private val repository: GymRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _lastReceiptPayment = MutableStateFlow<Payment?>(null)
    val lastReceiptPayment: StateFlow<Payment?> = _lastReceiptPayment.asStateFlow()

    val settingsState: StateFlow<UiState<GymSettings>> =
        repository.observeSettings()
            .asUiStateFlow(viewModelScope, TAG, "Failed to load gym settings")

    val plansState: StateFlow<UiState<List<MembershipPlan>>> =
        repository.observePlans()
            .asUiStateFlow(viewModelScope, TAG, "Failed to load membership plans")

    val membersState: StateFlow<UiState<List<Member>>> =
        repository.observeMembers()
            .asUiStateFlow(viewModelScope, TAG, "Failed to load members")

    val paymentsState: StateFlow<UiState<List<Payment>>> =
        repository.observePayments()
            .asUiStateFlow(viewModelScope, TAG, "Failed to load payments")

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        repository.observeAttendance()
            .asUiStateFlow(viewModelScope, TAG, "Failed to load attendance")

    val trainersState: StateFlow<UiState<List<Trainer>>> =
        repository.observeTrainers()
            .asUiStateFlow(viewModelScope, TAG, "Failed to load trainers")

    val workoutsState: StateFlow<UiState<List<WorkoutPlan>>> =
        repository.observeWorkoutPlans()
            .asUiStateFlow(viewModelScope, TAG, "Failed to load workout plans")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications()
            .asUiStateFlow(viewModelScope, TAG, "Failed to load notifications")

    val whatsappLogsState: StateFlow<UiState<List<WhatsappLog>>> =
        repository.observeWhatsappLogs()
            .asUiStateFlow(viewModelScope, TAG, "Failed to load WhatsApp logs")

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        repository.observeAuditLogs()
            .asUiStateFlow(viewModelScope, TAG, "Failed to load audit logs")

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        membersState,
        paymentsState,
        attendanceState,
        notificationsState
    ) { memState, payState, attState, notifState ->
        val members = (memState as? UiState.Success)?.data.orEmpty()
        val payments = (payState as? UiState.Success)?.data.orEmpty()
        val attendance = (attState as? UiState.Success)?.data.orEmpty()
        val notifications = (notifState as? UiState.Success)?.data.orEmpty()

        val active = members.count { Formatters.computeMemberStatus(it.expiryDate) == MemberStatus.ACTIVE }
        val expiring = members.count { Formatters.computeMemberStatus(it.expiryDate) == MemberStatus.EXPIRING_SOON }
        val expired = members.count { Formatters.computeMemberStatus(it.expiryDate) == MemberStatus.EXPIRED }
        val totalCollected = payments.sumOf { it.amount }
        val totalPending = members.sumOf { it.pendingAmount }

        val todayKey = Formatters.formatDateKey()
        val todayCount = attendance.count { it.dateKey == todayKey }

        val currentMonthKey = Formatters.formatMonthYearKey(System.currentTimeMillis())
        val monthlyRev = payments
            .filter { Formatters.formatMonthYearKey(it.paymentDate) == currentMonthKey }
            .sumOf { it.amount }

        // Last 6 months series (strictly real database aggregates — 0 if empty)
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val monthBuckets = (5 downTo 0).map { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.MONTH, -offset)
            val key = Formatters.formatMonthYearKey(c.timeInMillis)
            val label = Formatters.formatMonthLabel(c.timeInMillis)
            Triple(key, label, c.timeInMillis)
        }
        val revenueSeries = monthBuckets.map { (key, label, _) ->
            val sum = payments.filter { Formatters.formatMonthYearKey(it.paymentDate) == key }.sumOf { it.amount }
            ChartPoint(label, sum.toFloat())
        }
        val growthSeries = monthBuckets.map { (_, label, monthStartMillis) ->
            val monthEnd = Calendar.getInstance().apply {
                timeInMillis = monthStartMillis
                add(Calendar.MONTH, 1)
            }.timeInMillis
            val joinedByEnd = members.count { it.joiningDate in 1L until monthEnd }
            ChartPoint(label, joinedByEnd.toFloat())
        }

        val recentMembers = members.sortedByDescending { it.joiningDate }.take(5)
        val recentPayments = payments.sortedByDescending { it.paymentDate }.take(5)
        val reminders = members
            .filter {
                val st = Formatters.computeMemberStatus(it.expiryDate)
                st == MemberStatus.EXPIRING_SOON || st == MemberStatus.EXPIRED
            }
            .sortedBy { it.expiryDate }
            .take(6)

        DashboardMetrics(
            totalMembers = members.size,
            activeMembers = active,
            expiringSoonMembers = expiring,
            expiredMembers = expired,
            totalFeesCollected = totalCollected,
            pendingPayments = totalPending,
            todayAttendance = todayCount,
            monthlyRevenue = monthlyRev,
            unreadNotifications = notifications.count { !it.read },
            revenueSeries = revenueSeries,
            growthSeries = growthSeries,
            recentMembers = recentMembers,
            recentPayments = recentPayments,
            renewalReminders = reminders
        )
    }.flowOn(Dispatchers.Default)
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DashboardMetrics()
    )

    init {
        viewModelScope.launch {
            repository.ensureOwnerBootstrap()
        }
    }

    fun emitMessage(message: String) {
        _events.tryEmit(message)
    }

    fun clearLastReceipt() {
        _lastReceiptPayment.value = null
    }

    fun saveSettings(settings: GymSettings) = launchAction("Settings saved") {
        repository.saveSettings(settings).map { Unit }
    }

    fun savePlan(plan: MembershipPlan, onSaved: () -> Unit = {}) = launchAction("Plan saved", onSaved) {
        repository.savePlan(plan).map { Unit }
    }

    fun addStandardPlans() {
        viewModelScope.launch {
            _busy.value = true
            val presets = listOf(
                MembershipPlan(name = "Monthly", durationDays = 30, durationLabel = "1 Month", price = 1500.0, description = "Full gym access for 30 days"),
                MembershipPlan(name = "3 Months", durationDays = 90, durationLabel = "3 Months", price = 4000.0, description = "Quarterly strength & cardio plan"),
                MembershipPlan(name = "6 Months", durationDays = 180, durationLabel = "6 Months", price = 7500.0, description = "Half-yearly value membership"),
                MembershipPlan(name = "12 Months", durationDays = 365, durationLabel = "1 Year", price = 14000.0, description = "Annual unlimited membership")
            )
            var ok = 0
            presets.forEach { if (repository.savePlan(it).isSuccess) ok++ }
            _busy.value = false
            _events.tryEmit("Added $ok standard membership plans.")
        }
    }

    fun deletePlan(planId: String) = launchAction("Plan deleted") {
        repository.deletePlan(planId)
    }

    fun saveMember(
        member: Member,
        initialPaymentMethod: PaymentMethod?,
        onSaved: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val existingCount = (paymentsState.value as? UiState.Success)?.data?.size ?: 0
            val res = repository.saveMember(member, initialPaymentMethod, existingCount)
            _busy.value = false
            res.fold(
                onSuccess = { id ->
                    _events.tryEmit(if (member.id.isBlank()) "Member registered." else "Member updated.")
                    onSaved(id)
                },
                onFailure = { _events.tryEmit(it.message ?: "Failed to save member.") }
            )
        }
    }

    fun deleteMember(member: Member, onDeleted: () -> Unit = {}) = launchAction("Member deleted", onDeleted) {
        repository.deleteMember(member.id, member.fullName)
    }

    fun renewMember(
        member: Member,
        plan: MembershipPlan,
        paidNow: Double,
        method: PaymentMethod,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val existingCount = (paymentsState.value as? UiState.Success)?.data?.size ?: 0
            val res = repository.renewMember(member, plan, paidNow, method, existingCount)
            _busy.value = false
            res.fold(
                onSuccess = {
                    _events.tryEmit("${member.fullName} renewed on ${plan.name}.")
                    onDone()
                },
                onFailure = { _events.tryEmit(it.message ?: "Renewal failed.") }
            )
        }
    }

    fun recordPayment(
        member: Member,
        amount: Double,
        method: PaymentMethod,
        notes: String,
        onDone: (Payment) -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val existingCount = (paymentsState.value as? UiState.Success)?.data?.size ?: 0
            val res = repository.recordPayment(member, amount, method, notes, existingCount)
            _busy.value = false
            res.fold(
                onSuccess = { payment ->
                    _lastReceiptPayment.value = payment
                    _events.tryEmit("Payment recorded (${Formatters.formatInr(amount)}).")
                    onDone(payment)
                },
                onFailure = { _events.tryEmit(it.message ?: "Could not record payment.") }
            )
        }
    }

    fun processAttendance(rawCode: String, source: AttendanceSource, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val members = (membersState.value as? UiState.Success)?.data.orEmpty()
            val attendance = (attendanceState.value as? UiState.Success)?.data.orEmpty()
            val res = repository.recordQrOrManualAttendance(rawCode, source, members, attendance)
            res.fold(
                onSuccess = { msg ->
                    _events.tryEmit(msg)
                    onResult(true, msg)
                },
                onFailure = { e ->
                    val err = e.message ?: "Attendance scan failed."
                    _events.tryEmit(err)
                    onResult(false, err)
                }
            )
        }
    }

    fun saveTrainer(trainer: Trainer, onSaved: () -> Unit = {}) = launchAction("Trainer saved", onSaved) {
        repository.saveTrainer(trainer)
    }

    fun deleteTrainer(id: String) = launchAction("Trainer removed") {
        repository.deleteTrainer(id)
    }

    fun saveWorkoutPlan(plan: WorkoutPlan, onSaved: () -> Unit = {}) = launchAction("Workout plan saved", onSaved) {
        repository.saveWorkoutPlan(plan)
    }

    fun deleteWorkoutPlan(id: String) = launchAction("Workout plan deleted") {
        repository.deleteWorkoutPlan(id)
    }

    fun assignWorkoutToMember(memberId: String, workout: WorkoutPlan) = launchAction("Assigned ${workout.name}") {
        repository.assignWorkoutToMember(memberId, workout)
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead() {
        val ids = (notificationsState.value as? UiState.Success)?.data
            ?.filter { !it.read }?.map { it.id }.orEmpty()
        if (ids.isEmpty()) return
        launchAction("Marked all as read") {
            repository.markAllNotificationsRead(ids)
        }
    }

    fun runReminderSweep() {
        viewModelScope.launch {
            _busy.value = true
            val members = (membersState.value as? UiState.Success)?.data.orEmpty()
            val notifs = (notificationsState.value as? UiState.Success)?.data.orEmpty()
            val res = repository.runReminderSweep(members, notifs)
            _busy.value = false
            res.fold(
                onSuccess = { count ->
                    _events.tryEmit(if (count == 0) "All reminders are up to date." else "Created $count new reminder alert(s).")
                },
                onFailure = { _events.tryEmit(it.message ?: "Sweep failed.") }
            )
        }
    }

    fun sendWhatsapp(
        member: Member,
        template: WhatsappTemplate,
        customMessage: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val settings = (settingsState.value as? UiState.Success)?.data ?: GymSettings()
            val logs = (whatsappLogsState.value as? UiState.Success)?.data.orEmpty()
            val res = repository.sendWhatsappMessage(settings, member, template, customMessage, logs)
            _busy.value = false
            res.fold(
                onSuccess = { st ->
                    val msg = when (st) {
                        WhatsappStatus.SENT -> "WhatsApp sent to ${member.fullName}."
                        WhatsappStatus.SIMULATED -> "Logged in Sandbox Test Mode (no real WhatsApp sent)."
                        WhatsappStatus.BLOCKED_NO_CONSENT -> "Blocked: member consent not recorded."
                        WhatsappStatus.OPTED_OUT -> "Blocked: member opted out of WhatsApp."
                        WhatsappStatus.PENDING_CONFIG -> "Saved as Setup Needed (configure backend HTTPS URL)."
                        WhatsappStatus.FAILED -> "Delivery failed. You can retry from logs."
                    }
                    _events.tryEmit(msg)
                    onDone()
                },
                onFailure = { _events.tryEmit(it.message ?: "WhatsApp error.") }
            )
        }
    }

    fun retryWhatsapp(log: WhatsappLog) {
        viewModelScope.launch {
            _busy.value = true
            val settings = (settingsState.value as? UiState.Success)?.data ?: GymSettings()
            val res = repository.retryWhatsappLog(settings, log)
            _busy.value = false
            res.fold(
                onSuccess = { st -> _events.tryEmit("Retry status: ${st.label}") },
                onFailure = { _events.tryEmit(it.message ?: "Retry failed.") }
            )
        }
    }

    fun buildBackupJson(): String {
        val settings = (settingsState.value as? UiState.Success)?.data ?: GymSettings()
        val plans = (plansState.value as? UiState.Success)?.data.orEmpty()
        val members = (membersState.value as? UiState.Success)?.data.orEmpty()
        val payments = (paymentsState.value as? UiState.Success)?.data.orEmpty()
        val trainers = (trainersState.value as? UiState.Success)?.data.orEmpty()
        val workouts = (workoutsState.value as? UiState.Success)?.data.orEmpty()
        return repository.buildBackupJson(settings, plans, members, payments, trainers, workouts)
    }

    fun restoreBackupJson(rawJson: String) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.restoreFromBackupJson(rawJson)
            _busy.value = false
            res.fold(
                onSuccess = { msg -> _events.tryEmit(msg) },
                onFailure = { _events.tryEmit(it.message ?: "Backup restore failed.") }
            )
        }
    }

    private fun launchAction(
        successMsg: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = block()
            _busy.value = false
            res.fold(
                onSuccess = {
                    _events.tryEmit(successMsg)
                    onSuccess()
                },
                onFailure = { e ->
                    _events.tryEmit(e.message ?: "Operation failed.")
                }
            )
        }
    }

    private companion object {
        const val TAG = "GymViewModel"
    }
}
