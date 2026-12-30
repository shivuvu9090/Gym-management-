package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AppNotification
import com.example.data.model.AttendanceRecord
import com.example.data.model.AuditLog
import com.example.data.model.GymSettings
import com.example.data.model.Member
import com.example.data.model.MembershipPlan
import com.example.data.model.Payment
import com.example.data.model.Trainer
import com.example.data.model.WhatsappLog
import com.example.data.model.WorkoutPlan

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: String = "gym",
    val gymName: String = "Golds Gym Sindagi",
    val ownerName: String = "Sohail",
    val phone: String = "",
    val whatsappNumber: String = "",
    val address: String = "",
    val currency: String = "INR",
    val logoUri: String = "",
    val upiId: String = "",
    val upiPayeeName: String = "Golds Gym Sindagi",
    val reminder7Days: Boolean = true,
    val reminder3Days: Boolean = true,
    val reminderOnExpiry: Boolean = true,
    val whatsappTestMode: Boolean = true,
    val whatsappBackendUrl: String = "",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    fun toModel() = GymSettings(
        id, gymName, ownerName, phone, whatsappNumber, address, currency, logoUri,
        upiId, upiPayeeName,
        reminder7Days, reminder3Days, reminderOnExpiry, whatsappTestMode, whatsappBackendUrl,
        createdAtMillis, updatedAtMillis
    )
}

fun GymSettings.toEntity() = SettingsEntity(
    id.ifBlank { "gym" }, gymName, ownerName, phone, whatsappNumber, address, currency, logoUri,
    upiId, upiPayeeName,
    reminder7Days, reminder3Days, reminderOnExpiry, whatsappTestMode, whatsappBackendUrl,
    createdAtMillis, updatedAtMillis
)

@Entity(tableName = "membership_plans")
data class PlanEntity(
    @PrimaryKey val id: String,
    val name: String,
    val durationDays: Long,
    val durationLabel: String,
    val price: Double,
    val description: String,
    val active: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = MembershipPlan(
        id, name, durationDays, durationLabel, price, description, active, createdAtMillis, updatedAtMillis
    )
}

fun MembershipPlan.toEntity(idOverride: String = id) = PlanEntity(
    idOverride, name, durationDays, durationLabel, price, description, active, createdAtMillis, updatedAtMillis
)

@Entity(tableName = "members")
data class MemberEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val phone: String,
    val email: String,
    val photoUri: String,
    val joiningDate: Long,
    val planId: String,
    val planName: String,
    val startDate: Long,
    val expiryDate: Long,
    val totalFee: Double,
    val amountPaid: Double,
    val pendingAmount: Double,
    val trainerId: String,
    val trainerName: String,
    val workoutPlanId: String,
    val workoutSchedule: String,
    val bodyType: String,
    val emergencyContact: String,
    val dateOfBirth: String,
    val notes: String,
    val qrToken: String,
    val whatsappConsent: Boolean,
    val whatsappOptOut: Boolean,
    val status: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = Member(
        id, fullName, phone, email, photoUri, joiningDate, planId, planName, startDate, expiryDate,
        totalFee, amountPaid, pendingAmount, trainerId, trainerName, workoutPlanId, workoutSchedule,
        bodyType, emergencyContact, dateOfBirth, notes, qrToken, whatsappConsent, whatsappOptOut,
        status, createdAtMillis, updatedAtMillis
    )
}

fun Member.toEntity(idOverride: String = id) = MemberEntity(
    idOverride, fullName, phone, email, photoUri, joiningDate, planId, planName, startDate, expiryDate,
    totalFee, amountPaid, pendingAmount, trainerId, trainerName, workoutPlanId, workoutSchedule,
    bodyType, emergencyContact, dateOfBirth, notes, qrToken, whatsappConsent, whatsappOptOut,
    status, createdAtMillis, updatedAtMillis
)

@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey val id: String,
    val memberId: String,
    val memberName: String,
    val amount: Double,
    val paymentDate: Long,
    val method: String,
    val receiptNumber: String,
    val notes: String,
    val balanceAfter: Double,
    val createdAtMillis: Long
) {
    fun toModel() = Payment(
        id, memberId, memberName, amount, paymentDate, method, receiptNumber, notes, balanceAfter, createdAtMillis
    )
}

@Entity(tableName = "attendance")
data class AttendanceEntity(
    @PrimaryKey val id: String,
    val memberId: String,
    val memberName: String,
    val dateKey: String,
    val checkInMillis: Long,
    val checkOutMillis: Long,
    val qrTokenHash: String,
    val source: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = AttendanceRecord(
        id, memberId, memberName, dateKey, checkInMillis, checkOutMillis, qrTokenHash, source, createdAtMillis, updatedAtMillis
    )
}

@Entity(tableName = "trainers")
data class TrainerEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val phone: String,
    val specialization: String,
    val availability: String,
    val schedule: String,
    val active: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = Trainer(
        id, fullName, phone, specialization, availability, schedule, active, createdAtMillis, updatedAtMillis
    )
}

@Entity(tableName = "workout_plans")
data class WorkoutPlanEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val level: String,
    val monday: String,
    val tuesday: String,
    val wednesday: String,
    val thursday: String,
    val friday: String,
    val saturday: String,
    val sunday: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = WorkoutPlan(
        id, name, description, level, monday, tuesday, wednesday, thursday, friday, saturday, sunday,
        createdAtMillis, updatedAtMillis
    )
}

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val type: String,
    val title: String,
    val message: String,
    val relatedMemberId: String,
    val read: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = AppNotification(
        id, type, title, message, relatedMemberId, read, createdAtMillis, updatedAtMillis
    )
}

@Entity(tableName = "whatsapp_logs")
data class WhatsappLogEntity(
    @PrimaryKey val id: String,
    val memberId: String,
    val memberName: String,
    val phone: String,
    val category: String,
    val templateName: String,
    val messagePreview: String,
    val status: String,
    val dedupeKey: String,
    val errorDetail: String,
    val retryCount: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = WhatsappLog(
        id, memberId, memberName, phone, category, templateName, messagePreview, status, dedupeKey,
        errorDetail, retryCount, createdAtMillis, updatedAtMillis
    )
}

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val summary: String,
    val actorUid: String,
    val createdAtMillis: Long
) {
    fun toModel() = AuditLog(id, action, entityType, entityId, summary, actorUid, createdAtMillis)
}
