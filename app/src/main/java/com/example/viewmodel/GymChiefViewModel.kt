package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.GymChiefRepository
import com.example.util.GymChiefFormatters
import com.example.util.PeriodFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MemberSort(val label: String) {
    NAME("Name"),
    EXPIRY("Expiry date"),
    DUES("Dues"),
    NEWEST("Newest")
}

enum class MemberStatusFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    EXPIRING("Expiring"),
    EXPIRED("Expired")
}

enum class PtFilter(val label: String) {
    ALL("All"),
    WITH_PT("With PT"),
    WITHOUT_PT("Without PT")
}

data class HomeStats(
    val collectedToday: Double = 0.0,
    val collectedThisMonth: Double = 0.0,
    val collectedLastMonth: Double = 0.0,
    val totalMembers: Int = 0,
    val activeMembers: Int = 0,
    val endingSoonMembers: Int = 0,
    val expiredMembers: Int = 0,
    val duesCount: Int = 0,
    val duesTotal: Double = 0.0,
    val ptClients: Int = 0,
    val trialDaysLeft: Int = 30
)

class GymChiefViewModel(application: Application) : AndroidViewModel(application) {
    private val db = GymChiefDatabase.getInstance(application)
    val repo = GymChiefRepository(db.dao())

    val profile: StateFlow<GymProfileEntity> = repo.profile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GymProfileEntity())

    val members: StateFlow<List<MemberEntity>> = repo.members
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val payments: StateFlow<List<PaymentEntity>> = repo.payments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = repo.expenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val plans: StateFlow<List<MembershipPlanEntity>> = repo.plans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val groups: StateFlow<List<MemberGroupEntity>> = repo.groups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val enquiries: StateFlow<List<EnquiryEntity>> = repo.enquiries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<ProductEntity>> = repo.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutPlans: StateFlow<List<WorkoutPlanEntity>> = repo.workoutPlans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dietPlans: StateFlow<List<DietPlanEntity>> = repo.dietPlans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templates: StateFlow<List<MessageTemplateEntity>> = repo.templates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val attendance: StateFlow<List<DoorAttendanceEntity>> = repo.attendance
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filters state for Members screen
    private val _memberQuery = MutableStateFlow("")
    val memberQuery = _memberQuery.asStateFlow()

    private val _memberStatusFilter = MutableStateFlow(MemberStatusFilter.ALL)
    val memberStatusFilter = _memberStatusFilter.asStateFlow()

    private val _memberSort = MutableStateFlow(MemberSort.NAME)
    val memberSort = _memberSort.asStateFlow()

    private val _ptFilter = MutableStateFlow(PtFilter.ALL)
    val ptFilter = _ptFilter.asStateFlow()

    private val _slotFilter = MutableStateFlow("All times")
    val slotFilter = _slotFilter.asStateFlow()

    private val _genderFilter = MutableStateFlow("All")
    val genderFilter = _genderFilter.asStateFlow()

    // Period filter state for Money / Reports / Expenses
    private val _moneyPeriod = MutableStateFlow(PeriodFilter.THIS_MONTH)
    val moneyPeriod = _moneyPeriod.asStateFlow()

    private val _customStart = MutableStateFlow(0L)
    private val _customEnd = MutableStateFlow(0L)

    // Privacy eye reveal state (runtime toggle when Hide amounts on Home is on)
    private val _amountsRevealed = MutableStateFlow(false)
    val amountsRevealed = _amountsRevealed.asStateFlow()

    fun setMemberQuery(q: String) { _memberQuery.value = q }
    fun setMemberStatusFilter(f: MemberStatusFilter) { _memberStatusFilter.value = f }
    fun setMemberSort(s: MemberSort) { _memberSort.value = s }
    fun setPtFilter(p: PtFilter) { _ptFilter.value = p }
    fun setSlotFilter(s: String) { _slotFilter.value = s }
    fun setGenderFilter(g: String) { _genderFilter.value = g }
    fun setMoneyPeriod(p: PeriodFilter) { _moneyPeriod.value = p }
    fun setCustomPeriod(start: Long, end: Long) {
        _customStart.value = start
        _customEnd.value = end
        _moneyPeriod.value = PeriodFilter.CUSTOM
    }
    fun toggleAmountsRevealed() { _amountsRevealed.value = !_amountsRevealed.value }

    fun resetMemberFilters() {
        _memberStatusFilter.value = MemberStatusFilter.ALL
        _memberSort.value = MemberSort.NAME
        _ptFilter.value = PtFilter.ALL
        _slotFilter.value = "All times"
        _genderFilter.value = "All"
    }

    val homeStats: StateFlow<HomeStats> = combine(profile, members, payments) { prof, mems, pays ->
        val (todayStart, todayEnd) = GymChiefFormatters.periodBounds(PeriodFilter.TODAY)
        val (monthStart, monthEnd) = GymChiefFormatters.periodBounds(PeriodFilter.THIS_MONTH)
        val (lastStart, lastEnd) = GymChiefFormatters.periodBounds(PeriodFilter.LAST_MONTH)

        val collectedToday = pays.filter { it.paymentDate in todayStart..todayEnd }.sumOf { it.amount }
        val collectedThisMonth = pays.filter { it.paymentDate in monthStart..monthEnd }.sumOf { it.amount }
        val collectedLastMonth = pays.filter { it.paymentDate in lastStart..lastEnd }.sumOf { it.amount }

        val soonDays = prof.expiringSoonDays.coerceAtLeast(1)
        val active = mems.count { GymChiefFormatters.daysUntil(it.expiryDate) >= 0 }
        val endingSoon = mems.count { val d = GymChiefFormatters.daysUntil(it.expiryDate); d in 0..soonDays }
        val expired = mems.count { GymChiefFormatters.daysUntil(it.expiryDate) < 0 }
        val duesMembers = mems.filter { it.pendingAmount > 0.0 }
        val elapsedDays = ((System.currentTimeMillis() - prof.trialStartedMillis) / (24L * 60 * 60 * 1000)).toInt().coerceAtLeast(0)
        val trialLeft = (30 - elapsedDays).coerceIn(1, 30)

        HomeStats(
            collectedToday = collectedToday,
            collectedThisMonth = collectedThisMonth,
            collectedLastMonth = collectedLastMonth,
            totalMembers = mems.size,
            activeMembers = active,
            endingSoonMembers = endingSoon,
            expiredMembers = expired,
            duesCount = duesMembers.size,
            duesTotal = duesMembers.sumOf { it.pendingAmount },
            ptClients = mems.count { it.personalTraining },
            trialDaysLeft = trialLeft
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeStats())

    fun saveProfile(updated: GymProfileEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.saveProfile(updated)
            onDone()
        }
    }

    fun hideSetupHelpCard() {
        viewModelScope.launch {
            repo.saveProfile(profile.value.copy(hideSetupHelpCard = true))
        }
    }

    fun loadSampleMembers() {
        viewModelScope.launch { repo.loadSampleData() }
    }

    fun clearSampleMembers() {
        viewModelScope.launch { repo.clearSampleData() }
    }

    fun addMember(member: MemberEntity, initialPaid: Double, method: String, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repo.addMember(member, initialPaid, method)
            onDone(id)
        }
    }

    fun updateMember(member: MemberEntity) {
        viewModelScope.launch { repo.updateMember(member) }
    }

    fun deleteMember(member: MemberEntity) {
        viewModelScope.launch { repo.deleteMember(member) }
    }

    fun recordPayment(
        member: MemberEntity,
        amount: Double,
        method: String,
        notes: String = "",
        renewPlan: MembershipPlanEntity? = null,
        onDone: (PaymentEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            val p = repo.recordPayment(member, amount, method, notes, renewPlan)
            onDone(p)
        }
    }

    fun deletePayment(payment: PaymentEntity) {
        viewModelScope.launch { repo.deletePayment(payment) }
    }

    fun addExpense(expense: ExpenseEntity) {
        viewModelScope.launch { repo.addExpense(expense) }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch { repo.deleteExpense(expense) }
    }

    fun savePlan(plan: MembershipPlanEntity) {
        viewModelScope.launch { repo.savePlan(plan) }
    }

    fun deletePlan(plan: MembershipPlanEntity) {
        viewModelScope.launch { repo.deletePlan(plan) }
    }

    fun addGroup(group: MemberGroupEntity) {
        viewModelScope.launch { repo.addGroup(group) }
    }

    fun deleteGroup(group: MemberGroupEntity) {
        viewModelScope.launch { repo.deleteGroup(group) }
    }

    fun saveEnquiry(enquiry: EnquiryEntity) {
        viewModelScope.launch { repo.saveEnquiry(enquiry) }
    }

    fun deleteEnquiry(enquiry: EnquiryEntity) {
        viewModelScope.launch { repo.deleteEnquiry(enquiry) }
    }

    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch { repo.saveProduct(product) }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch { repo.deleteProduct(product) }
    }

    fun saveWorkoutPlan(plan: WorkoutPlanEntity) {
        viewModelScope.launch { repo.saveWorkoutPlan(plan) }
    }

    fun deleteWorkoutPlan(plan: WorkoutPlanEntity) {
        viewModelScope.launch { repo.deleteWorkoutPlan(plan) }
    }

    fun saveDietPlan(plan: DietPlanEntity) {
        viewModelScope.launch { repo.saveDietPlan(plan) }
    }

    fun deleteDietPlan(plan: DietPlanEntity) {
        viewModelScope.launch { repo.deleteDietPlan(plan) }
    }

    fun saveTemplate(template: MessageTemplateEntity) {
        viewModelScope.launch { repo.saveTemplate(template) }
    }

    fun deleteTemplate(template: MessageTemplateEntity) {
        viewModelScope.launch { repo.deleteTemplate(template) }
    }

    fun logDoorCheckIn(member: MemberEntity, method: String = "Fingerprint") {
        viewModelScope.launch { repo.logDoorCheckIn(member, method) }
    }

    fun customBounds(): Pair<Long, Long> = _customStart.value to _customEnd.value
}
