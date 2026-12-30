package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "gym_profile")
data class GymProfileEntity(
    @PrimaryKey val id: Int = 1,
    val gymName: String = "Sindagi",
    val ownerName: String = "",
    val phone: String = "",
    val whatsappNumber: String = "",
    val address: String = "",
    val email: String = "",
    val website: String = "",
    val gstNumber: String = "",
    val logoUri: String = "",
    val receiptPrefix: String = "S",
    val receiptFooter: String = "",
    val expiringSoonDays: Int = 7,
    val renewalFromExpiry: Boolean = true,
    val currencySymbol: String = "₹",
    val countryCode: String = "+91",
    val monthlyGoal: Double = 0.0,
    val upiId: String = "",
    val qrImageUri: String = "",
    val putAmountInQr: Boolean = false,
    val sendQrWithReminders: Boolean = false,
    val hideAmountsOnHome: Boolean = false,
    val showHelpButtons: Boolean = true,
    val hideSetupHelpCard: Boolean = false,
    val featureEnquiries: Boolean = true,
    val featurePersonalTraining: Boolean = true,
    val featureExpenses: Boolean = true,
    val featureWorkoutPlans: Boolean = true,
    val featureDietPlans: Boolean = true,
    val featureProducts: Boolean = true,
    val memberIdPrefix: String = "",
    val memberIdPadding: Int = 1,
    val admissionFee: Double = 0.0,
    val chargeMissedMonths: Boolean = true,
    val payWhenJoin: Boolean = true,
    val requireGender: Boolean = false,
    val requireDob: Boolean = false,
    val requireAddress: Boolean = false,
    val requireEmergency: Boolean = false,
    val requirePhoto: Boolean = false,
    val themeMode: String = "system",
    val accentName: String = "Lime",
    val language: String = "en",
    val lastBackupMillis: Long = 0L,
    val trialStartedMillis: Long = System.currentTimeMillis(),
    val receiptAccentHex: String = "#D8F443",
    val receiptPaperSize: String = "A4",
    val receiptIncludeGst: Boolean = false,
    val receiptSignatureName: String = "",
    val reminderDaysBefore: Int = 3,
    val reminderAutoTime: String = "09:00 AM",
    val reminderAfterExpiry: Boolean = true,
    val enabledPaymentMethods: String = "Cash,UPI,Bank transfer,Card",
    val appLockEnabled: Boolean = false,
    val notifyExpiring: Boolean = true,
    val notifyDues: Boolean = true,
    val notifyBirthdays: Boolean = false
)

@Entity(tableName = "members")
data class MemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberCode: String = "",
    val fullName: String,
    val phone: String,
    val email: String = "",
    val photoUri: String = "",
    val gender: String = "",
    val dateOfBirth: String = "",
    val address: String = "",
    val emergencyContact: String = "",
    val joiningDate: Long,
    val planId: Long = 0,
    val planName: String = "Monthly",
    val startDate: Long,
    val expiryDate: Long,
    val totalFee: Double,
    val amountPaid: Double,
    val workoutSlot: String = "",
    val personalTraining: Boolean = false,
    val ptFee: Double = 0.0,
    val groupName: String = "",
    val trainerName: String = "",
    val notes: String = "",
    val isSample: Boolean = false,
    val doorBlocked: Boolean = false
) {
    val pendingAmount: Double
        get() = (totalFee - amountPaid).coerceAtLeast(0.0)
}

@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val memberName: String,
    val amount: Double,
    val paymentDate: Long,
    val method: String = "UPI",
    val receiptNumber: String,
    val notes: String = "",
    val balanceAfter: Double = 0.0
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "Rent",
    val amount: Double,
    val expenseDate: Long,
    val notes: String = ""
)

@Entity(tableName = "membership_plans")
data class MembershipPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val durationDays: Int,
    val price: Double,
    val description: String = "",
    val active: Boolean = true
)

@Entity(tableName = "member_groups")
data class MemberGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = ""
)

@Entity(tableName = "enquiries")
data class EnquiryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phone: String,
    val interest: String = "Monthly plan",
    val status: String = "New",
    val followUpDate: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "Supplement",
    val price: Double,
    val stock: Int = 0,
    val notes: String = ""
)

@Entity(tableName = "workout_plans")
data class WorkoutPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val level: String = "Beginner",
    val description: String = "",
    val monday: String = "",
    val tuesday: String = "",
    val wednesday: String = "",
    val thursday: String = "",
    val friday: String = "",
    val saturday: String = "",
    val sunday: String = "Rest"
)

@Entity(tableName = "diet_plans")
data class DietPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val goal: String = "Fat loss",
    val calories: Int = 1800,
    val breakfast: String = "",
    val lunch: String = "",
    val snacks: String = "",
    val dinner: String = "",
    val notes: String = ""
)

@Entity(tableName = "message_templates")
data class MessageTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "Expiry reminder",
    val body: String
)

@Entity(tableName = "door_attendance")
data class DoorAttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val memberName: String,
    val checkInMillis: Long,
    val allowed: Boolean = true,
    val method: String = "Fingerprint"
)
