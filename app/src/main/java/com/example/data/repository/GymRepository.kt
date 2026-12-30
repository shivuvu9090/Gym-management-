package com.example.data.repository

import com.example.data.local.AttendanceEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.GymDao
import com.example.data.local.NotificationEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.TrainerEntity
import com.example.data.local.WhatsappLogEntity
import com.example.data.local.WorkoutPlanEntity
import com.example.data.local.toEntity
import com.example.data.model.AppNotification
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceSource
import com.example.data.model.AuditLog
import com.example.data.model.GymSettings
import com.example.data.model.Member
import com.example.data.model.MembershipPlan
import com.example.data.model.NotificationType
import com.example.data.model.Payment
import com.example.data.model.PaymentMethod
import com.example.data.model.Trainer
import com.example.data.model.WhatsappLog
import com.example.data.model.WhatsappStatus
import com.example.data.model.WorkoutPlan
import com.example.util.Formatters
import com.example.util.WhatsappClient
import com.example.util.WhatsappDispatchResult
import com.example.util.WhatsappTemplate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class GymRepository(private val dao: GymDao) {

    fun observeSettings(): Flow<GymSettings> =
        dao.observeSettings().map { it?.toModel() ?: GymSettings() }

    fun observePlans(): Flow<List<MembershipPlan>> =
        dao.observePlans().map { list -> list.map { it.toModel() } }

    fun observeMembers(): Flow<List<Member>> =
        dao.observeMembers().map { list -> list.map { it.toModel() } }

    fun observePayments(): Flow<List<Payment>> =
        dao.observePayments().map { list -> list.map { it.toModel() } }

    fun observeAttendance(): Flow<List<AttendanceRecord>> =
        dao.observeAttendance().map { list -> list.map { it.toModel() } }

    fun observeTrainers(): Flow<List<Trainer>> =
        dao.observeTrainers().map { list -> list.map { it.toModel() } }

    fun observeWorkoutPlans(): Flow<List<WorkoutPlan>> =
        dao.observeWorkoutPlans().map { list -> list.map { it.toModel() } }

    fun observeNotifications(): Flow<List<AppNotification>> =
        dao.observeNotifications().map { list -> list.map { it.toModel() } }

    fun observeWhatsappLogs(): Flow<List<WhatsappLog>> =
        dao.observeWhatsappLogs().map { list -> list.map { it.toModel() } }

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        dao.observeAuditLogs().map { list -> list.map { it.toModel() } }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "")

    private suspend fun writeAudit(action: String, entityType: String, entityId: String, summary: String) {
        try {
            dao.insertAuditLog(
                AuditLogEntity(
                    id = newId(),
                    action = action.take(60),
                    entityType = entityType.take(60),
                    entityId = entityId.take(128).ifBlank { "system" },
                    summary = summary.take(400),
                    actorUid = "owner",
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        } catch (_: Exception) {
        }
    }

    private suspend fun addNotificationInternal(
        type: NotificationType,
        title: String,
        message: String,
        relatedMemberId: String = ""
    ) {
        val now = System.currentTimeMillis()
        dao.insertNotification(
            NotificationEntity(
                id = newId(),
                type = type.name,
                title = title.take(120),
                message = message.take(500),
                relatedMemberId = relatedMemberId,
                read = false,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun ensureOwnerBootstrap(): Result<Unit> = runCatchingSafe {
        // Initial DB stays completely empty; settings fallback uses defaults until edited.
    }

    suspend fun saveSettings(settings: GymSettings): Result<Unit> = runCatchingSafe {
        require(settings.gymName.trim().isNotEmpty()) { "Gym name is required." }
        require(settings.ownerName.trim().isNotEmpty()) { "Owner name is required." }
        val now = System.currentTimeMillis()
        dao.upsertSettings(
            settings.copy(
                id = "gym",
                gymName = settings.gymName.trim().take(100),
                ownerName = settings.ownerName.trim().take(100),
                upiId = settings.upiId.trim().take(100),
                upiPayeeName = settings.upiPayeeName.trim().ifBlank { settings.gymName.trim() }.take(100),
                currency = "INR",
                createdAtMillis = if (settings.createdAtMillis > 0L) settings.createdAtMillis else now,
                updatedAtMillis = now
            ).toEntity()
        )
        writeAudit("UPDATE_SETTINGS", "SETTINGS", "gym", "Updated settings for ${settings.gymName.trim()}")
    }

    // ---- MEMBERSHIP PLANS ----
    suspend fun savePlan(plan: MembershipPlan): Result<String> = runCatchingSafe {
        require(plan.name.trim().isNotEmpty()) { "Plan name is required." }
        require(plan.durationDays in 1..3650) { "Duration must be 1 to 3650 days." }
        require(plan.price >= 0.0) { "Price cannot be negative." }
        val now = System.currentTimeMillis()
        val isNew = plan.id.isBlank()
        val id = if (isNew) newId() else plan.id
        dao.upsertPlan(
            plan.copy(
                id = id,
                name = plan.name.trim().take(80),
                durationLabel = plan.durationLabel.trim().take(40).ifBlank { "${plan.durationDays} Days" },
                description = plan.description.trim().take(400),
                createdAtMillis = if (isNew) now else plan.createdAtMillis,
                updatedAtMillis = now
            ).toEntity(id)
        )
        writeAudit(if (isNew) "CREATE_PLAN" else "UPDATE_PLAN", "PLAN", id, "${if (isNew) "Created" else "Updated"} plan ${plan.name.trim()}")
        id
    }

    suspend fun deletePlan(planId: String): Result<Unit> = runCatchingSafe {
        dao.deletePlan(planId)
        writeAudit("DELETE_PLAN", "PLAN", planId, "Deleted membership plan")
    }

    // ---- MEMBERS ----
    suspend fun saveMember(
        member: Member,
        initialPaymentMethod: PaymentMethod? = null,
        existingPaymentsCount: Int = 0
    ): Result<String> = runCatchingSafe {
        val name = member.fullName.trim()
        val phone = Formatters.normalizePhone(member.phone)
        require(name.isNotEmpty()) { "Full name is required." }
        require(phone.length in 7..20) { "Enter a valid mobile number (7–20 digits)." }
        require(member.planName.isNotBlank() && member.planId.isNotBlank()) { "Select a membership plan." }
        require(member.totalFee >= 0.0) { "Total fee cannot be negative." }
        require(member.amountPaid in 0.0..member.totalFee) { "Amount paid cannot exceed total fee." }
        require(member.expiryDate >= member.startDate) { "Expiry date cannot be before start date." }

        val now = System.currentTimeMillis()
        val isNew = member.id.isBlank()
        val id = if (isNew) newId() else member.id
        val pending = (member.totalFee - member.amountPaid).coerceAtLeast(0.0)
        val status = Formatters.computeMemberStatus(member.expiryDate).name
        val token = member.qrToken.ifBlank { Formatters.generateQrToken(id) }

        dao.upsertMember(
            member.copy(
                id = id,
                fullName = name.take(120),
                phone = phone.take(20),
                email = member.email.trim().take(160),
                pendingAmount = pending,
                qrToken = token,
                status = status,
                createdAtMillis = if (isNew) now else member.createdAtMillis,
                updatedAtMillis = now
            ).toEntity(id)
        )

        if (isNew) {
            if (member.amountPaid > 0.0 && initialPaymentMethod != null) {
                val receiptNo = Formatters.generateReceiptNumber(existingPaymentsCount + 1)
                dao.insertPayment(
                    PaymentEntity(
                        id = newId(),
                        memberId = id,
                        memberName = name.take(120),
                        amount = member.amountPaid,
                        paymentDate = now,
                        method = initialPaymentMethod.name,
                        receiptNumber = receiptNo,
                        notes = "Initial registration fee (${member.planName})",
                        balanceAfter = pending,
                        createdAtMillis = now
                    )
                )
            }
            addNotificationInternal(
                type = NotificationType.NEW_MEMBER,
                title = "New Member Registered",
                message = "$name joined ${member.planName} (${Formatters.formatInr(member.totalFee)}).",
                relatedMemberId = id
            )
            writeAudit("CREATE_MEMBER", "MEMBER", id, "Registered member $name")
        } else {
            writeAudit("UPDATE_MEMBER", "MEMBER", id, "Updated member $name")
        }
        id
    }

    suspend fun deleteMember(memberId: String, memberName: String): Result<Unit> = runCatchingSafe {
        dao.deleteMember(memberId)
        writeAudit("DELETE_MEMBER", "MEMBER", memberId, "Deleted member $memberName")
    }

    suspend fun renewMember(
        member: Member,
        plan: MembershipPlan,
        paidNow: Double,
        method: PaymentMethod,
        existingPaymentsCount: Int
    ): Result<Unit> = runCatchingSafe {
        require(paidNow in 0.0..plan.price) { "Payment amount must be between ₹0 and plan price." }
        val now = System.currentTimeMillis()
        val baseStart = maxOf(now, member.expiryDate)
        val newExpiry = Formatters.addDaysMillis(baseStart, plan.durationDays.toInt())
        val newTotalFee = member.totalFee + plan.price
        val newAmountPaid = member.amountPaid + paidNow
        val newPending = (newTotalFee - newAmountPaid).coerceAtLeast(0.0)
        val status = Formatters.computeMemberStatus(newExpiry).name

        dao.upsertMember(
            member.copy(
                planId = plan.id,
                planName = plan.name.take(80),
                startDate = baseStart,
                expiryDate = newExpiry,
                totalFee = newTotalFee,
                amountPaid = newAmountPaid,
                pendingAmount = newPending,
                status = status,
                updatedAtMillis = now
            ).toEntity(member.id)
        )

        if (paidNow > 0.0) {
            dao.insertPayment(
                PaymentEntity(
                    id = newId(),
                    memberId = member.id,
                    memberName = member.fullName.take(120),
                    amount = paidNow,
                    paymentDate = now,
                    method = method.name,
                    receiptNumber = Formatters.generateReceiptNumber(existingPaymentsCount + 1),
                    notes = "Renewal: ${plan.name}",
                    balanceAfter = newPending,
                    createdAtMillis = now
                )
            )
        }
        writeAudit("RENEW_MEMBER", "MEMBER", member.id, "Renewed ${member.fullName} on ${plan.name}")
    }

    // ---- PAYMENTS ----
    suspend fun recordPayment(
        member: Member,
        amount: Double,
        method: PaymentMethod,
        notes: String,
        existingPaymentsCount: Int
    ): Result<Payment> = runCatchingSafe {
        require(amount > 0.0) { "Payment amount must be greater than ₹0." }
        require(amount <= member.pendingAmount + 0.01) {
            "Amount exceeds pending balance (${Formatters.formatInr(member.pendingAmount)})."
        }
        val now = System.currentTimeMillis()
        val newPaid = (member.amountPaid + amount).coerceAtMost(member.totalFee)
        val newPending = (member.totalFee - newPaid).coerceAtLeast(0.0)
        val receipt = Formatters.generateReceiptNumber(existingPaymentsCount + 1)
        val payId = newId()
        val cleanNotes = notes.trim().take(400)

        dao.insertPayment(
            PaymentEntity(
                id = payId,
                memberId = member.id,
                memberName = member.fullName.take(120),
                amount = amount,
                paymentDate = now,
                method = method.name,
                receiptNumber = receipt,
                notes = cleanNotes,
                balanceAfter = newPending,
                createdAtMillis = now
            )
        )
        dao.upsertMember(
            member.copy(
                amountPaid = newPaid,
                pendingAmount = newPending,
                updatedAtMillis = now
            ).toEntity(member.id)
        )
        writeAudit("RECORD_PAYMENT", "PAYMENT", payId, "Received ${Formatters.formatInr(amount)} from ${member.fullName} via ${method.label}")

        Payment(
            id = payId,
            memberId = member.id,
            memberName = member.fullName,
            amount = amount,
            paymentDate = now,
            method = method.name,
            receiptNumber = receipt,
            notes = cleanNotes,
            balanceAfter = newPending,
            createdAtMillis = now
        )
    }

    // ---- ATTENDANCE ----
    suspend fun recordQrOrManualAttendance(
        rawQrOrMemberId: String,
        source: AttendanceSource,
        members: List<Member>,
        todayRecords: List<AttendanceRecord>
    ): Result<String> = runCatchingSafe {
        val trimmed = rawQrOrMemberId.trim()
        require(trimmed.isNotEmpty()) { "Empty QR code." }

        val member = when (source) {
            AttendanceSource.QR_SCAN -> members.firstOrNull { it.qrToken == trimmed }
                ?: throw IllegalArgumentException("Invalid QR pass. No matching member found in Golds Gym Sindagi.")
            AttendanceSource.MANUAL -> members.firstOrNull { it.id == trimmed || it.qrToken == trimmed }
                ?: throw IllegalArgumentException("Member not found.")
        }

        val status = Formatters.computeMemberStatus(member.expiryDate)
        if (status.name == "EXPIRED") {
            throw IllegalStateException("${member.fullName}'s membership expired on ${Formatters.formatDate(member.expiryDate)}. Renew first.")
        }

        val todayKey = Formatters.formatDateKey()
        val now = System.currentTimeMillis()
        val existingToday = todayRecords.firstOrNull { it.memberId == member.id && it.dateKey == todayKey }

        if (existingToday == null) {
            val docId = "${member.id}_$todayKey".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            if (dao.getAttendanceById(docId) != null) {
                throw IllegalStateException("${member.fullName} is already checked in today.")
            }
            dao.upsertAttendance(
                AttendanceEntity(
                    id = docId,
                    memberId = member.id,
                    memberName = member.fullName.take(120),
                    dateKey = todayKey,
                    checkInMillis = now,
                    checkOutMillis = 0L,
                    qrTokenHash = Formatters.sha256Hex(member.qrToken).take(32),
                    source = source.name,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            writeAudit("CHECK_IN", "ATTENDANCE", docId, "${member.fullName} checked in (${source.label})")
            "Checked in ${member.fullName} at ${Formatters.formatTime(now)}"
        } else if (existingToday.checkOutMillis == 0L) {
            if (now - existingToday.checkInMillis < 60_000L && source == AttendanceSource.QR_SCAN) {
                throw IllegalStateException("${member.fullName} just checked in. Wait 1 minute to check out.")
            }
            dao.upsertAttendance(
                AttendanceEntity(
                    id = existingToday.id,
                    memberId = existingToday.memberId,
                    memberName = existingToday.memberName,
                    dateKey = existingToday.dateKey,
                    checkInMillis = existingToday.checkInMillis,
                    checkOutMillis = now,
                    qrTokenHash = existingToday.qrTokenHash,
                    source = existingToday.source,
                    createdAtMillis = existingToday.createdAtMillis,
                    updatedAtMillis = now
                )
            )
            writeAudit("CHECK_OUT", "ATTENDANCE", existingToday.id, "${member.fullName} checked out")
            "Checked out ${member.fullName} at ${Formatters.formatTime(now)}"
        } else {
            throw IllegalStateException("${member.fullName} already completed check-in and check-out today.")
        }
    }

    // ---- TRAINERS ----
    suspend fun saveTrainer(trainer: Trainer): Result<Unit> = runCatchingSafe {
        require(trainer.fullName.trim().isNotEmpty()) { "Trainer name is required." }
        val phone = Formatters.normalizePhone(trainer.phone)
        require(phone.length in 7..20) { "Enter a valid phone number." }
        val now = System.currentTimeMillis()
        val isNew = trainer.id.isBlank()
        val id = if (isNew) newId() else trainer.id
        dao.upsertTrainer(
            TrainerEntity(
                id = id,
                fullName = trainer.fullName.trim().take(120),
                phone = phone.take(20),
                specialization = trainer.specialization.trim().take(120),
                availability = trainer.availability.trim().take(160),
                schedule = trainer.schedule.trim().take(300),
                active = trainer.active,
                createdAtMillis = if (isNew) now else trainer.createdAtMillis,
                updatedAtMillis = now
            )
        )
        writeAudit(if (isNew) "CREATE_TRAINER" else "UPDATE_TRAINER", "TRAINER", id, "${if (isNew) "Added" else "Updated"} trainer ${trainer.fullName.trim()}")
    }

    suspend fun deleteTrainer(trainerId: String): Result<Unit> = runCatchingSafe {
        dao.deleteTrainer(trainerId)
        writeAudit("DELETE_TRAINER", "TRAINER", trainerId, "Removed trainer")
    }

    // ---- WORKOUT PLANS ----
    suspend fun saveWorkoutPlan(plan: WorkoutPlan): Result<Unit> = runCatchingSafe {
        require(plan.name.trim().isNotEmpty()) { "Workout plan name is required." }
        val now = System.currentTimeMillis()
        val isNew = plan.id.isBlank()
        val id = if (isNew) newId() else plan.id
        dao.upsertWorkoutPlan(
            WorkoutPlanEntity(
                id = id,
                name = plan.name.trim().take(100),
                description = plan.description.trim().take(400),
                level = plan.level.trim().take(40),
                monday = plan.monday.trim().take(1500),
                tuesday = plan.tuesday.trim().take(1500),
                wednesday = plan.wednesday.trim().take(1500),
                thursday = plan.thursday.trim().take(1500),
                friday = plan.friday.trim().take(1500),
                saturday = plan.saturday.trim().take(1500),
                sunday = plan.sunday.trim().take(1500),
                createdAtMillis = if (isNew) now else plan.createdAtMillis,
                updatedAtMillis = now
            )
        )
        writeAudit(if (isNew) "CREATE_WORKOUT" else "UPDATE_WORKOUT", "WORKOUT", id, "${if (isNew) "Created" else "Updated"} workout ${plan.name.trim()}")
    }

    suspend fun deleteWorkoutPlan(planId: String): Result<Unit> = runCatchingSafe {
        dao.deleteWorkoutPlan(planId)
        writeAudit("DELETE_WORKOUT", "WORKOUT", planId, "Deleted workout plan")
    }

    suspend fun assignWorkoutToMember(memberId: String, workout: WorkoutPlan): Result<Unit> = runCatchingSafe {
        val existing = dao.getMemberById(memberId) ?: throw IllegalArgumentException("Member not found.")
        dao.upsertMember(
            existing.copy(
                workoutPlanId = workout.id,
                workoutSchedule = workout.name.take(300),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        writeAudit("ASSIGN_WORKOUT", "MEMBER", memberId, "Assigned ${workout.name}")
    }

    // ---- NOTIFICATIONS ----
    suspend fun markNotificationRead(id: String): Result<Unit> = runCatchingSafe {
        dao.markNotificationRead(id, System.currentTimeMillis())
    }

    suspend fun markAllNotificationsRead(ids: List<String>): Result<Unit> = runCatchingSafe {
        dao.markAllNotificationsRead(System.currentTimeMillis())
    }

    suspend fun runReminderSweep(
        members: List<Member>,
        existingNotifications: List<AppNotification>
    ): Result<Int> = runCatchingSafe {
        var added = 0
        members.forEach { m ->
            val daysLeft = Formatters.daysUntil(m.expiryDate)
            when {
                daysLeft < 0 -> {
                    val alreadyExists = existingNotifications.any {
                        it.relatedMemberId == m.id && it.type == NotificationType.EXPIRED.name && !it.read
                    }
                    if (!alreadyExists) {
                        addNotificationInternal(
                            NotificationType.EXPIRED,
                            "Membership Expired",
                            "${m.fullName}'s ${m.planName} plan expired on ${Formatters.formatDate(m.expiryDate)}.",
                            m.id
                        )
                        added++
                    }
                }
                daysLeft in 0..7 -> {
                    val alreadyExists = existingNotifications.any {
                        it.relatedMemberId == m.id && it.type == NotificationType.EXPIRING.name && !it.read
                    }
                    if (!alreadyExists) {
                        addNotificationInternal(
                            NotificationType.EXPIRING,
                            "Expiring in $daysLeft day(s)",
                            "${m.fullName}'s ${m.planName} expires ${Formatters.formatDate(m.expiryDate)}.",
                            m.id
                        )
                        added++
                    }
                }
            }
            if (m.pendingAmount > 0.0) {
                val alreadyPending = existingNotifications.any {
                    it.relatedMemberId == m.id && it.type == NotificationType.PENDING_PAYMENT.name && !it.read
                }
                if (!alreadyPending) {
                    addNotificationInternal(
                        NotificationType.PENDING_PAYMENT,
                        "Pending Fee Due",
                        "${m.fullName} has ${Formatters.formatInr(m.pendingAmount)} pending.",
                        m.id
                    )
                    added++
                }
            }
        }
        added
    }

    // ---- WHATSAPP ----
    suspend fun sendWhatsappMessage(
        settings: GymSettings,
        member: Member,
        template: WhatsappTemplate,
        customMessage: String,
        existingLogs: List<WhatsappLog>
    ): Result<WhatsappStatus> = runCatchingSafe {
        val today = Formatters.formatDateKey()
        val dedupeKey = "${template.category}_${member.id}_$today"
        val alreadySentToday = existingLogs.any {
            it.dedupeKey == dedupeKey && (it.status == WhatsappStatus.SENT.name || it.status == WhatsappStatus.SIMULATED.name)
        }
        if (alreadySentToday && template != WhatsappTemplate.CUSTOM) {
            throw IllegalStateException("Duplicate prevented: ${template.label} was already sent/simulated for ${member.fullName} today.")
        }

        val upiLink = if (member.pendingAmount > 0.0) {
            WhatsappClient.buildUpiPayLink(
                upiId = settings.upiId,
                payeeName = settings.upiPayeeName.ifBlank { settings.gymName },
                amount = member.pendingAmount,
                note = "${settings.gymName} - ${member.fullName}"
            )
        } else ""
        val preview = WhatsappClient.buildPreview(
            template = template,
            gymName = settings.gymName,
            memberName = member.fullName,
            planName = member.planName,
            expiryDate = Formatters.formatDate(member.expiryDate),
            pendingAmount = Formatters.formatInr(member.pendingAmount),
            paidAmount = Formatters.formatInr(member.amountPaid),
            customText = customMessage.trim(),
            upiPayLink = upiLink,
            upiId = settings.upiId
        ).take(1000)

        val (status, errorDetail) = when {
            member.whatsappOptOut -> WhatsappStatus.OPTED_OUT to "Member opted out of WhatsApp messages."
            !member.whatsappConsent -> WhatsappStatus.BLOCKED_NO_CONSENT to "Consent not recorded for ${member.fullName}."
            else -> {
                when (val result = WhatsappClient.dispatch(
                    backendUrl = settings.whatsappBackendUrl,
                    testMode = settings.whatsappTestMode,
                    idToken = null,
                    toPhone = member.phone,
                    template = template,
                    messagePreview = preview,
                    dedupeKey = dedupeKey
                )) {
                    is WhatsappDispatchResult.Sent -> WhatsappStatus.SENT to ""
                    is WhatsappDispatchResult.Simulated -> WhatsappStatus.SIMULATED to "Sandbox test mode — no live WhatsApp message was sent."
                    is WhatsappDispatchResult.PendingConfig -> WhatsappStatus.PENDING_CONFIG to result.reason
                    is WhatsappDispatchResult.Failed -> WhatsappStatus.FAILED to result.error
                }
            }
        }

        val now = System.currentTimeMillis()
        dao.upsertWhatsappLog(
            WhatsappLogEntity(
                id = newId(),
                memberId = member.id,
                memberName = member.fullName.take(120),
                phone = member.phone.take(20),
                category = template.category,
                templateName = template.metaTemplateName,
                messagePreview = preview,
                status = status.name,
                dedupeKey = dedupeKey.take(180),
                errorDetail = errorDetail.take(500),
                retryCount = 0L,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        if (status == WhatsappStatus.FAILED) {
            addNotificationInternal(
                NotificationType.WHATSAPP_FAILED,
                "WhatsApp Delivery Failed",
                "Failed to message ${member.fullName}: $errorDetail",
                member.id
            )
        }
        status
    }

    suspend fun retryWhatsappLog(settings: GymSettings, log: WhatsappLog): Result<WhatsappStatus> = runCatchingSafe {
        val template = WhatsappTemplate.entries.firstOrNull { it.category == log.category } ?: WhatsappTemplate.CUSTOM
        val (status, err) = when (val result = WhatsappClient.dispatch(
            backendUrl = settings.whatsappBackendUrl,
            testMode = settings.whatsappTestMode,
            idToken = null,
            toPhone = log.phone,
            template = template,
            messagePreview = log.messagePreview,
            dedupeKey = "${log.dedupeKey}_retry${log.retryCount + 1}"
        )) {
            is WhatsappDispatchResult.Sent -> WhatsappStatus.SENT to ""
            is WhatsappDispatchResult.Simulated -> WhatsappStatus.SIMULATED to "Sandbox test mode — no live WhatsApp sent."
            is WhatsappDispatchResult.PendingConfig -> WhatsappStatus.PENDING_CONFIG to result.reason
            is WhatsappDispatchResult.Failed -> WhatsappStatus.FAILED to result.error
        }
        dao.upsertWhatsappLog(
            WhatsappLogEntity(
                id = log.id,
                memberId = log.memberId,
                memberName = log.memberName,
                phone = log.phone,
                category = log.category,
                templateName = log.templateName,
                messagePreview = log.messagePreview,
                status = status.name,
                dedupeKey = log.dedupeKey,
                errorDetail = err.take(500),
                retryCount = log.retryCount + 1L,
                createdAtMillis = log.createdAtMillis,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        status
    }

    // ---- BACKUP & RESTORE ----
    fun buildBackupJson(
        settings: GymSettings,
        plans: List<MembershipPlan>,
        members: List<Member>,
        payments: List<Payment>,
        trainers: List<Trainer>,
        workouts: List<WorkoutPlan>
    ): String {
        val root = JSONObject()
        root.put("app", "GYM PRO")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("gymName", settings.gymName)
        root.put("ownerName", settings.ownerName)

        val planArr = JSONArray()
        plans.forEach { p ->
            planArr.put(JSONObject().apply {
                put("id", p.id); put("name", p.name); put("durationDays", p.durationDays)
                put("durationLabel", p.durationLabel); put("price", p.price)
                put("description", p.description); put("active", p.active)
            })
        }
        root.put("membershipPlans", planArr)

        val memArr = JSONArray()
        members.forEach { m ->
            memArr.put(JSONObject().apply {
                put("id", m.id); put("fullName", m.fullName); put("phone", m.phone)
                put("email", m.email); put("joiningDate", m.joiningDate)
                put("planId", m.planId); put("planName", m.planName)
                put("startDate", m.startDate); put("expiryDate", m.expiryDate)
                put("totalFee", m.totalFee); put("amountPaid", m.amountPaid)
                put("trainerId", m.trainerId); put("trainerName", m.trainerName)
                put("workoutSchedule", m.workoutSchedule); put("notes", m.notes)
                put("whatsappConsent", m.whatsappConsent); put("whatsappOptOut", m.whatsappOptOut)
            })
        }
        root.put("members", memArr)

        val trArr = JSONArray()
        trainers.forEach { t ->
            trArr.put(JSONObject().apply {
                put("id", t.id); put("fullName", t.fullName); put("phone", t.phone)
                put("specialization", t.specialization); put("availability", t.availability)
                put("schedule", t.schedule); put("active", t.active)
            })
        }
        root.put("trainers", trArr)

        val wkArr = JSONArray()
        workouts.forEach { w ->
            wkArr.put(JSONObject().apply {
                put("id", w.id); put("name", w.name); put("description", w.description)
                put("level", w.level); put("monday", w.monday); put("tuesday", w.tuesday)
                put("wednesday", w.wednesday); put("thursday", w.thursday)
                put("friday", w.friday); put("saturday", w.saturday); put("sunday", w.sunday)
            })
        }
        root.put("workoutPlans", wkArr)
        root.put("paymentsCount", payments.size)
        return root.toString(2)
    }

    suspend fun restoreFromBackupJson(rawJson: String): Result<String> = runCatchingSafe {
        val root = JSONObject(rawJson)
        require(root.optString("app") == "GYM PRO") { "Invalid backup file format." }
        val now = System.currentTimeMillis()
        var restored = 0

        root.optJSONArray("membershipPlans")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id").ifBlank { newId() }
                dao.upsertPlan(
                    MembershipPlan(
                        id = id,
                        name = o.optString("name", "Plan").take(80),
                        durationDays = o.optLong("durationDays", 30L).coerceIn(1L, 3650L),
                        durationLabel = o.optString("durationLabel", "1 Month").take(40),
                        price = o.optDouble("price", 0.0).coerceAtLeast(0.0),
                        description = o.optString("description"),
                        active = o.optBoolean("active", true),
                        createdAtMillis = now,
                        updatedAtMillis = now
                    ).toEntity(id)
                )
                restored++
            }
        }
        root.optJSONArray("trainers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id").ifBlank { newId() }
                dao.upsertTrainer(
                    TrainerEntity(
                        id = id,
                        fullName = o.optString("fullName", "Trainer").take(120),
                        phone = o.optString("phone", "0000000000").take(20),
                        specialization = o.optString("specialization"),
                        availability = o.optString("availability"),
                        schedule = o.optString("schedule"),
                        active = o.optBoolean("active", true),
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                restored++
            }
        }
        root.optJSONArray("workoutPlans")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id").ifBlank { newId() }
                dao.upsertWorkoutPlan(
                    WorkoutPlanEntity(
                        id = id,
                        name = o.optString("name", "Routine").take(100),
                        description = o.optString("description"),
                        level = o.optString("level", "Beginner").take(40),
                        monday = o.optString("monday"), tuesday = o.optString("tuesday"),
                        wednesday = o.optString("wednesday"), thursday = o.optString("thursday"),
                        friday = o.optString("friday"), saturday = o.optString("saturday"),
                        sunday = o.optString("sunday"),
                        createdAtMillis = now, updatedAtMillis = now
                    )
                )
                restored++
            }
        }
        root.optJSONArray("members")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id").ifBlank { newId() }
                val start = o.optLong("startDate", now).coerceAtLeast(1L)
                val expiry = o.optLong("expiryDate", Formatters.addDaysMillis(start, 30)).coerceAtLeast(start)
                val total = o.optDouble("totalFee", 0.0).coerceAtLeast(0.0)
                val paid = o.optDouble("amountPaid", 0.0).coerceIn(0.0, total)
                dao.upsertMember(
                    Member(
                        id = id,
                        fullName = o.optString("fullName", "Member").take(120),
                        phone = o.optString("phone", "0000000000").take(20),
                        email = o.optString("email"),
                        joiningDate = o.optLong("joiningDate", start).coerceAtLeast(1L),
                        planId = o.optString("planId", "restored"),
                        planName = o.optString("planName", "Standard").take(80),
                        startDate = start,
                        expiryDate = expiry,
                        totalFee = total,
                        amountPaid = paid,
                        pendingAmount = (total - paid).coerceAtLeast(0.0),
                        trainerId = o.optString("trainerId"),
                        trainerName = o.optString("trainerName"),
                        workoutSchedule = o.optString("workoutSchedule"),
                        notes = o.optString("notes"),
                        qrToken = Formatters.generateQrToken(id),
                        whatsappConsent = o.optBoolean("whatsappConsent", false),
                        whatsappOptOut = o.optBoolean("whatsappOptOut", false),
                        status = Formatters.computeMemberStatus(expiry).name,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    ).toEntity(id)
                )
                restored++
            }
        }
        writeAudit("BACKUP_RESTORE", "SYSTEM", "backup", "Restored $restored records from JSON backup")
        "Restored $restored records."
    }

    private suspend inline fun <T> runCatchingSafe(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
