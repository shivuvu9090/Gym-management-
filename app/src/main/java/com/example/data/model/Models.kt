package com.example.data.model

enum class AppRole(val label: String) {
    OWNER("Owner"),
    TRAINER("Trainer"),
    QR_KIOSK("QR Attendance")
}

enum class MemberStatus(val label: String) {
    ACTIVE("Active"),
    EXPIRING_SOON("Expiring Soon"),
    EXPIRED("Expired");

    companion object {
        fun safeValueOf(raw: String?): MemberStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    OTHER("Other");

    companion object {
        fun safeValueOf(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class AttendanceSource(val label: String) {
    QR_SCAN("QR Scan"),
    MANUAL("Manual");

    companion object {
        fun safeValueOf(raw: String?): AttendanceSource =
            entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

enum class NotificationType(val label: String) {
    EXPIRING("Expiring Soon"),
    EXPIRED("Expired"),
    PENDING_PAYMENT("Pending Payment"),
    WHATSAPP_FAILED("WhatsApp Alert"),
    NEW_MEMBER("New Member");

    companion object {
        fun safeValueOf(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: NEW_MEMBER
    }
}

enum class WhatsappStatus(val label: String) {
    SENT("Sent"),
    SIMULATED("Test Mode"),
    FAILED("Failed"),
    BLOCKED_NO_CONSENT("No Consent"),
    OPTED_OUT("Opted Out"),
    PENDING_CONFIG("Setup Needed");

    companion object {
        fun safeValueOf(raw: String?): WhatsappStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_CONFIG
    }
}

data class GymSettings(
    val id: String = "gym",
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
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class MembershipPlan(
    val id: String = "",
    val name: String = "",
    val durationDays: Long = 30L,
    val durationLabel: String = "1 Month",
    val price: Double = 0.0,
    val description: String = "",
    val active: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class Member(
    val id: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val photoUri: String = "",
    val joiningDate: Long = 0L,
    val planId: String = "",
    val planName: String = "",
    val startDate: Long = 0L,
    val expiryDate: Long = 0L,
    val totalFee: Double = 0.0,
    val amountPaid: Double = 0.0,
    val pendingAmount: Double = 0.0,
    val trainerId: String = "",
    val trainerName: String = "",
    val workoutPlanId: String = "",
    val workoutSchedule: String = "",
    val bodyType: String = "",
    val emergencyContact: String = "",
    val dateOfBirth: String = "",
    val notes: String = "",
    val qrToken: String = "",
    val whatsappConsent: Boolean = false,
    val whatsappOptOut: Boolean = false,
    val status: String = MemberStatus.ACTIVE.name,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class Payment(
    val id: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val amount: Double = 0.0,
    val paymentDate: Long = 0L,
    val method: String = PaymentMethod.UPI.name,
    val receiptNumber: String = "",
    val notes: String = "",
    val balanceAfter: Double = 0.0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class AttendanceRecord(
    val id: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val dateKey: String = "",
    val checkInMillis: Long = 0L,
    val checkOutMillis: Long = 0L,
    val qrTokenHash: String = "",
    val source: String = AttendanceSource.QR_SCAN.name,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class Trainer(
    val id: String = "",
    val fullName: String = "",
    val phone: String = "",
    val specialization: String = "",
    val availability: String = "",
    val schedule: String = "",
    val active: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class WorkoutPlan(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val level: String = "Beginner",
    val monday: String = "",
    val tuesday: String = "",
    val wednesday: String = "",
    val thursday: String = "",
    val friday: String = "",
    val saturday: String = "",
    val sunday: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun dayEntries(): List<Pair<String, String>> = listOf(
        "Monday" to monday,
        "Tuesday" to tuesday,
        "Wednesday" to wednesday,
        "Thursday" to thursday,
        "Friday" to friday,
        "Saturday" to saturday,
        "Sunday" to sunday
    )
}

data class AppNotification(
    val id: String = "",
    val type: String = NotificationType.NEW_MEMBER.name,
    val title: String = "",
    val message: String = "",
    val relatedMemberId: String = "",
    val read: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class WhatsappLog(
    val id: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val phone: String = "",
    val category: String = "",
    val templateName: String = "",
    val messagePreview: String = "",
    val status: String = WhatsappStatus.PENDING_CONFIG.name,
    val dedupeKey: String = "",
    val errorDetail: String = "",
    val retryCount: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class AuditLog(
    val id: String = "",
    val action: String = "",
    val entityType: String = "",
    val entityId: String = "",
    val summary: String = "",
    val actorUid: String = "owner",
    val createdAtMillis: Long = System.currentTimeMillis()
)
