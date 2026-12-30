package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GymChiefDao {

    // Profile
    @Query("SELECT * FROM gym_profile WHERE id = 1")
    fun observeProfile(): Flow<GymProfileEntity?>

    @Query("SELECT * FROM gym_profile WHERE id = 1")
    suspend fun getProfileOnce(): GymProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: GymProfileEntity)

    // Members
    @Query("SELECT * FROM members ORDER BY id DESC")
    fun observeMembers(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members ORDER BY id DESC")
    suspend fun getMembersOnce(): List<MemberEntity>

    @Query("SELECT * FROM members WHERE id = :id")
    suspend fun getMemberById(id: Long): MemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: MemberEntity): Long

    @Update
    suspend fun updateMember(member: MemberEntity)

    @Delete
    suspend fun deleteMember(member: MemberEntity)

    @Query("DELETE FROM members WHERE isSample = 1")
    suspend fun deleteSampleMembers()

    @Query("DELETE FROM members")
    suspend fun deleteAllMembers()

    // Payments
    @Query("SELECT * FROM payments ORDER BY paymentDate DESC, id DESC")
    fun observePayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY paymentDate DESC, id DESC")
    suspend fun getPaymentsOnce(): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Delete
    suspend fun deletePayment(payment: PaymentEntity)

    @Query("DELETE FROM payments")
    suspend fun deleteAllPayments()

    @Query("SELECT COUNT(*) FROM payments")
    suspend fun countPayments(): Int

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC, id DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun deleteAllExpenses()

    // Plans
    @Query("SELECT * FROM membership_plans ORDER BY durationDays ASC")
    fun observePlans(): Flow<List<MembershipPlanEntity>>

    @Query("SELECT * FROM membership_plans ORDER BY durationDays ASC")
    suspend fun getPlansOnce(): List<MembershipPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: MembershipPlanEntity): Long

    @Update
    suspend fun updatePlan(plan: MembershipPlanEntity)

    @Delete
    suspend fun deletePlan(plan: MembershipPlanEntity)

    @Query("DELETE FROM membership_plans")
    suspend fun deleteAllPlans()

    // Groups
    @Query("SELECT * FROM member_groups ORDER BY name ASC")
    fun observeGroups(): Flow<List<MemberGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: MemberGroupEntity): Long

    @Delete
    suspend fun deleteGroup(group: MemberGroupEntity)

    // Enquiries
    @Query("SELECT * FROM enquiries ORDER BY id DESC")
    fun observeEnquiries(): Flow<List<EnquiryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEnquiry(enquiry: EnquiryEntity): Long

    @Update
    suspend fun updateEnquiry(enquiry: EnquiryEntity)

    @Delete
    suspend fun deleteEnquiry(enquiry: EnquiryEntity)

    // Products
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    // Workouts
    @Query("SELECT * FROM workout_plans ORDER BY id DESC")
    fun observeWorkoutPlans(): Flow<List<WorkoutPlanEntity>>

    @Query("SELECT * FROM workout_plans ORDER BY id DESC")
    suspend fun getWorkoutPlansOnce(): List<WorkoutPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutPlan(plan: WorkoutPlanEntity): Long

    @Delete
    suspend fun deleteWorkoutPlan(plan: WorkoutPlanEntity)

    @Query("DELETE FROM workout_plans")
    suspend fun deleteAllWorkoutPlans()

    // Diet
    @Query("SELECT * FROM diet_plans ORDER BY id DESC")
    fun observeDietPlans(): Flow<List<DietPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDietPlan(plan: DietPlanEntity): Long

    @Delete
    suspend fun deleteDietPlan(plan: DietPlanEntity)

    // Templates
    @Query("SELECT * FROM message_templates ORDER BY id ASC")
    fun observeTemplates(): Flow<List<MessageTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: MessageTemplateEntity): Long

    @Update
    suspend fun updateTemplate(template: MessageTemplateEntity)

    @Delete
    suspend fun deleteTemplate(template: MessageTemplateEntity)

    // Door attendance
    @Query("SELECT * FROM door_attendance ORDER BY checkInMillis DESC LIMIT 100")
    fun observeAttendance(): Flow<List<DoorAttendanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(entry: DoorAttendanceEntity): Long
}
