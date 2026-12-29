package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GymDao {
    // Settings
    @Query("SELECT * FROM settings WHERE id = 'gym' LIMIT 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(entity: SettingsEntity)

    // Plans
    @Query("SELECT * FROM membership_plans ORDER BY durationDays ASC")
    fun observePlans(): Flow<List<PlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(entity: PlanEntity)

    @Query("DELETE FROM membership_plans WHERE id = :id")
    suspend fun deletePlan(id: String)

    // Members
    @Query("SELECT * FROM members ORDER BY joiningDate DESC")
    fun observeMembers(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE id = :id LIMIT 1")
    suspend fun getMemberById(id: String): MemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(entity: MemberEntity)

    @Query("DELETE FROM members WHERE id = :id")
    suspend fun deleteMember(id: String)

    // Payments
    @Query("SELECT * FROM payments ORDER BY paymentDate DESC")
    fun observePayments(): Flow<List<PaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(entity: PaymentEntity)

    // Attendance
    @Query("SELECT * FROM attendance ORDER BY checkInMillis DESC")
    fun observeAttendance(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE id = :id LIMIT 1")
    suspend fun getAttendanceById(id: String): AttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(entity: AttendanceEntity)

    // Trainers
    @Query("SELECT * FROM trainers ORDER BY fullName ASC")
    fun observeTrainers(): Flow<List<TrainerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrainer(entity: TrainerEntity)

    @Query("DELETE FROM trainers WHERE id = :id")
    suspend fun deleteTrainer(id: String)

    // Workout Plans
    @Query("SELECT * FROM workout_plans ORDER BY updatedAtMillis DESC")
    fun observeWorkoutPlans(): Flow<List<WorkoutPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkoutPlan(entity: WorkoutPlanEntity)

    @Query("DELETE FROM workout_plans WHERE id = :id")
    suspend fun deleteWorkoutPlan(id: String)

    // Notifications
    @Query("SELECT * FROM notifications ORDER BY createdAtMillis DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(entity: NotificationEntity)

    @Query("UPDATE notifications SET read = 1, updatedAtMillis = :now WHERE id = :id")
    suspend fun markNotificationRead(id: String, now: Long)

    @Query("UPDATE notifications SET read = 1, updatedAtMillis = :now WHERE read = 0")
    suspend fun markAllNotificationsRead(now: Long)

    // WhatsApp Logs
    @Query("SELECT * FROM whatsapp_logs ORDER BY createdAtMillis DESC")
    fun observeWhatsappLogs(): Flow<List<WhatsappLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWhatsappLog(entity: WhatsappLogEntity)

    // Audit Logs
    @Query("SELECT * FROM audit_logs ORDER BY createdAtMillis DESC")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(entity: AuditLogEntity)
}
