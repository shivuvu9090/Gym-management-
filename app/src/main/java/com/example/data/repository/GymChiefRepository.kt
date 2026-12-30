package com.example.data.repository

import com.example.data.local.*
import com.example.util.GymChiefFormatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

class GymChiefRepository(private val dao: GymChiefDao) {

    val profile: Flow<GymProfileEntity> = dao.observeProfile().map { it ?: GymProfileEntity() }
    val members: Flow<List<MemberEntity>> = dao.observeMembers()
    val payments: Flow<List<PaymentEntity>> = dao.observePayments()
    val expenses: Flow<List<ExpenseEntity>> = dao.observeExpenses()
    val plans: Flow<List<MembershipPlanEntity>> = dao.observePlans()
    val groups: Flow<List<MemberGroupEntity>> = dao.observeGroups()
    val enquiries: Flow<List<EnquiryEntity>> = dao.observeEnquiries()
    val products: Flow<List<ProductEntity>> = dao.observeProducts()
    val workoutPlans: Flow<List<WorkoutPlanEntity>> = dao.observeWorkoutPlans()
    val dietPlans: Flow<List<DietPlanEntity>> = dao.observeDietPlans()
    val templates: Flow<List<MessageTemplateEntity>> = dao.observeTemplates()
    val attendance: Flow<List<DoorAttendanceEntity>> = dao.observeAttendance()

    suspend fun getProfileOnce(): GymProfileEntity = dao.getProfileOnce() ?: GymProfileEntity()
    suspend fun saveProfile(profile: GymProfileEntity) = dao.upsertProfile(profile)

    suspend fun nextReceiptNumber(): String {
        val profile = getProfileOnce()
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val seq = dao.countPayments() + 1
        return GymChiefFormatters.formatReceiptNumber(profile.receiptPrefix, year, seq)
    }

    suspend fun addMember(
        member: MemberEntity,
        initialPayment: Double,
        paymentMethod: String
    ): Long {
        val profile = getProfileOnce()
        val existingCount = dao.getMembersOnce().size + 1L
        val code = member.memberCode.ifBlank {
            GymChiefFormatters.formatMemberCode(profile.memberIdPrefix, existingCount, profile.memberIdPadding)
        }
        val finalTotal = member.totalFee
        val paid = initialPayment.coerceIn(0.0, finalTotal)
        val id = dao.insertMember(member.copy(memberCode = code, amountPaid = paid))
        if (paid > 0.0) {
            val receipt = nextReceiptNumber()
            dao.insertPayment(
                PaymentEntity(
                    memberId = id,
                    memberName = member.fullName,
                    amount = paid,
                    paymentDate = System.currentTimeMillis(),
                    method = paymentMethod,
                    receiptNumber = receipt,
                    notes = "Joining fee (${member.planName})",
                    balanceAfter = (finalTotal - paid).coerceAtLeast(0.0)
                )
            )
        }
        return id
    }

    suspend fun updateMember(member: MemberEntity) = dao.updateMember(member)
    suspend fun deleteMember(member: MemberEntity) = dao.deleteMember(member)

    suspend fun recordPayment(
        member: MemberEntity,
        amount: Double,
        method: String,
        notes: String = "",
        renewPlan: MembershipPlanEntity? = null
    ): PaymentEntity {
        val profile = getProfileOnce()
        val now = System.currentTimeMillis()
        val updatedTotal: Double
        val updatedPaid: Double
        val updatedStart: Long
        val updatedExpiry: Long
        val updatedPlanName: String
        val updatedPlanId: Long

        if (renewPlan != null) {
            val baseStart = if (profile.renewalFromExpiry && member.expiryDate > now) member.expiryDate else now
            updatedStart = baseStart
            updatedExpiry = baseStart + renewPlan.durationDays * 24L * 60 * 60 * 1000
            updatedTotal = member.pendingAmount + renewPlan.price
            updatedPaid = amount.coerceAtLeast(0.0)
            updatedPlanName = renewPlan.name
            updatedPlanId = renewPlan.id
            dao.updateMember(
                member.copy(
                    planId = updatedPlanId,
                    planName = updatedPlanName,
                    startDate = updatedStart,
                    expiryDate = updatedExpiry,
                    totalFee = updatedTotal,
                    amountPaid = updatedPaid
                )
            )
        } else {
            val newPaid = (member.amountPaid + amount).coerceAtMost(member.totalFee.coerceAtLeast(member.amountPaid + amount))
            dao.updateMember(member.copy(amountPaid = newPaid))
            updatedTotal = member.totalFee.coerceAtLeast(newPaid)
            updatedPaid = newPaid
        }

        val balanceAfter = (updatedTotal - updatedPaid).coerceAtLeast(0.0)
        val receiptNo = nextReceiptNumber()
        val payment = PaymentEntity(
            memberId = member.id,
            memberName = member.fullName,
            amount = amount,
            paymentDate = now,
            method = method,
            receiptNumber = receiptNo,
            notes = notes.ifBlank { if (renewPlan != null) "Renewal · ${renewPlan.name}" else "Fee payment" },
            balanceAfter = balanceAfter
        )
        val pId = dao.insertPayment(payment)
        return payment.copy(id = pId)
    }

    suspend fun deletePayment(payment: PaymentEntity) = dao.deletePayment(payment)

    suspend fun addExpense(expense: ExpenseEntity) = dao.insertExpense(expense)
    suspend fun deleteExpense(expense: ExpenseEntity) = dao.deleteExpense(expense)

    suspend fun savePlan(plan: MembershipPlanEntity) = dao.insertPlan(plan)
    suspend fun deletePlan(plan: MembershipPlanEntity) = dao.deletePlan(plan)

    suspend fun addGroup(group: MemberGroupEntity) = dao.insertGroup(group)
    suspend fun deleteGroup(group: MemberGroupEntity) = dao.deleteGroup(group)

    suspend fun saveEnquiry(enquiry: EnquiryEntity) = dao.insertEnquiry(enquiry)
    suspend fun deleteEnquiry(enquiry: EnquiryEntity) = dao.deleteEnquiry(enquiry)

    suspend fun saveProduct(product: ProductEntity) = dao.insertProduct(product)
    suspend fun deleteProduct(product: ProductEntity) = dao.deleteProduct(product)

    suspend fun saveWorkoutPlan(plan: WorkoutPlanEntity) = dao.insertWorkoutPlan(plan)
    suspend fun deleteWorkoutPlan(plan: WorkoutPlanEntity) = dao.deleteWorkoutPlan(plan)

    suspend fun saveDietPlan(plan: DietPlanEntity) = dao.insertDietPlan(plan)
    suspend fun deleteDietPlan(plan: DietPlanEntity) = dao.deleteDietPlan(plan)

    suspend fun saveTemplate(template: MessageTemplateEntity) = dao.insertTemplate(template)
    suspend fun deleteTemplate(template: MessageTemplateEntity) = dao.deleteTemplate(template)

    suspend fun logDoorCheckIn(member: MemberEntity, method: String = "Fingerprint") {
        val allowed = !member.doorBlocked && member.expiryDate >= System.currentTimeMillis() - 24L * 60 * 60 * 1000
        dao.insertAttendance(
            DoorAttendanceEntity(
                memberId = member.id,
                memberName = member.fullName,
                checkInMillis = System.currentTimeMillis(),
                allowed = allowed,
                method = method
            )
        )
    }

    suspend fun loadSampleData() {
        val existing = dao.getMembersOnce()
        if (existing.any { it.isSample }) return
        val now = System.currentTimeMillis()
        val day = 24L * 60 * 60 * 1000
        val sampleMembers = listOf(
            MemberEntity(
                memberCode = "1",
                fullName = "Arjun Kulkarni",
                phone = "9845011223",
                gender = "Male",
                joiningDate = now - 25 * day,
                planName = "Quarterly",
                startDate = now - 25 * day,
                expiryDate = now + 65 * day,
                totalFee = 2700.0,
                amountPaid = 2700.0,
                workoutSlot = "Morning",
                personalTraining = true,
                ptFee = 2500.0,
                isSample = true
            ),
            MemberEntity(
                memberCode = "2",
                fullName = "Sneha Patil",
                phone = "9901233445",
                gender = "Female",
                joiningDate = now - 26 * day,
                planName = "Monthly",
                startDate = now - 26 * day,
                expiryDate = now + 4 * day,
                totalFee = 1000.0,
                amountPaid = 1000.0,
                workoutSlot = "Evening",
                isSample = true
            ),
            MemberEntity(
                memberCode = "3",
                fullName = "Rohit Deshmukh",
                phone = "9740055667",
                gender = "Male",
                joiningDate = now - 35 * day,
                planName = "Monthly",
                startDate = now - 35 * day,
                expiryDate = now - 5 * day,
                totalFee = 1000.0,
                amountPaid = 600.0,
                workoutSlot = "Morning",
                isSample = true
            ),
            MemberEntity(
                memberCode = "4",
                fullName = "Kiran Gowda",
                phone = "9611223344",
                gender = "Male",
                joiningDate = now - 10 * day,
                planName = "Half Yearly",
                startDate = now - 10 * day,
                expiryDate = now + 170 * day,
                totalFee = 5000.0,
                amountPaid = 3500.0,
                workoutSlot = "Night",
                personalTraining = true,
                ptFee = 3000.0,
                isSample = true
            ),
            MemberEntity(
                memberCode = "5",
                fullName = "Priya Sharma",
                phone = "9880119988",
                gender = "Female",
                joiningDate = now - 2 * day,
                planName = "Monthly",
                startDate = now - 2 * day,
                expiryDate = now + 28 * day,
                totalFee = 1000.0,
                amountPaid = 1000.0,
                workoutSlot = "Afternoon",
                isSample = true
            )
        )
        val profile = getProfileOnce()
        val year = Calendar.getInstance().get(Calendar.YEAR)
        sampleMembers.forEachIndexed { idx, m ->
            val id = dao.insertMember(m)
            if (m.amountPaid > 0) {
                dao.insertPayment(
                    PaymentEntity(
                        memberId = id,
                        memberName = m.fullName,
                        amount = m.amountPaid,
                        paymentDate = if (idx == 4) now else now - (idx + 2) * day,
                        method = if (idx % 2 == 0) "UPI" else "Cash",
                        receiptNumber = GymChiefFormatters.formatReceiptNumber(profile.receiptPrefix, year, idx + 1),
                        notes = "${m.planName} plan fee",
                        balanceAfter = m.pendingAmount
                    )
                )
            }
        }
        dao.insertExpense(ExpenseEntity(title = "Gym rent", category = "Rent", amount = 12000.0, expenseDate = now - 10 * day))
        dao.insertExpense(ExpenseEntity(title = "Electricity bill", category = "Electricity", amount = 2400.0, expenseDate = now - 3 * day))
    }

    suspend fun clearSampleData() {
        dao.deleteSampleMembers()
    }

    suspend fun exportBackupJson(): String {
        val profile = getProfileOnce()
        val membersList = dao.getMembersOnce()
        val paymentsList = dao.getPaymentsOnce()
        val plansList = dao.getPlansOnce()
        val root = JSONObject().apply {
            put("app", "GymChief")
            put("exportedAt", System.currentTimeMillis())
            put("gymName", profile.gymName)
            put("ownerName", profile.ownerName)
            put("phone", profile.phone)
            put("upiId", profile.upiId)
            put("receiptPrefix", profile.receiptPrefix)
            put("members", JSONArray().apply {
                membersList.forEach { m ->
                    put(JSONObject().apply {
                        put("code", m.memberCode)
                        put("fullName", m.fullName)
                        put("phone", m.phone)
                        put("gender", m.gender)
                        put("planName", m.planName)
                        put("startDate", m.startDate)
                        put("expiryDate", m.expiryDate)
                        put("totalFee", m.totalFee)
                        put("amountPaid", m.amountPaid)
                        put("workoutSlot", m.workoutSlot)
                        put("pt", m.personalTraining)
                    })
                }
            })
            put("payments", JSONArray().apply {
                paymentsList.forEach { p ->
                    put(JSONObject().apply {
                        put("memberName", p.memberName)
                        put("amount", p.amount)
                        put("paymentDate", p.paymentDate)
                        put("method", p.method)
                        put("receiptNumber", p.receiptNumber)
                    })
                }
            })
            put("plans", JSONArray().apply {
                plansList.forEach { pl ->
                    put(JSONObject().apply {
                        put("name", pl.name)
                        put("durationDays", pl.durationDays)
                        put("price", pl.price)
                    })
                }
            })
        }
        dao.upsertProfile(profile.copy(lastBackupMillis = System.currentTimeMillis()))
        return root.toString(2)
    }

    suspend fun importMembersFromLines(rawText: String): Int {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val now = System.currentTimeMillis()
        val defaultPlan = dao.getPlansOnce().firstOrNull()
        val duration = defaultPlan?.durationDays ?: 30
        val defaultFee = defaultPlan?.price ?: 1000.0
        var added = 0
        for (line in lines) {
            val parts = line.split(",").map { it.trim() }
            if (parts.size < 2) continue
            val name = parts[0]
            val phone = parts[1].filter { it.isDigit() }
            if (name.isBlank() || phone.length < 7) continue
            val fee = parts.getOrNull(2)?.toDoubleOrNull() ?: defaultFee
            addMember(
                MemberEntity(
                    fullName = name,
                    phone = phone,
                    joiningDate = now,
                    planId = defaultPlan?.id ?: 0L,
                    planName = defaultPlan?.name ?: "Monthly",
                    startDate = now,
                    expiryDate = now + duration * 24L * 60 * 60 * 1000,
                    totalFee = fee,
                    amountPaid = fee
                ),
                initialPayment = fee,
                paymentMethod = "Cash"
            )
            added++
        }
        return added
    }
}
