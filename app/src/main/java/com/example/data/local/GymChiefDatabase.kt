package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        GymProfileEntity::class,
        MemberEntity::class,
        PaymentEntity::class,
        ExpenseEntity::class,
        MembershipPlanEntity::class,
        MemberGroupEntity::class,
        EnquiryEntity::class,
        ProductEntity::class,
        WorkoutPlanEntity::class,
        DietPlanEntity::class,
        MessageTemplateEntity::class,
        DoorAttendanceEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GymChiefDatabase : RoomDatabase() {
    abstract fun dao(): GymChiefDao

    companion object {
        @Volatile
        private var INSTANCE: GymChiefDatabase? = null
        private val seedMutex = Mutex()

        fun getInstance(context: Context): GymChiefDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): GymChiefDatabase {
            return Room.databaseBuilder(
                context,
                GymChiefDatabase::class.java,
                "gymchief_db"
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        scheduleSeedDefaults()
                    }

                    override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
                        super.onDestructiveMigration(db)
                        scheduleSeedDefaults()
                    }

                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        scheduleSeedDefaults()
                    }
                })
                .build()
        }

        private fun scheduleSeedDefaults() {
            CoroutineScope(Dispatchers.IO).launch {
                INSTANCE?.let { seedDefaults(it.dao()) }
            }
        }

        suspend fun seedDefaults(dao: GymChiefDao) {
            seedMutex.withLock {
                if (dao.getProfileOnce() != null) return
                dao.upsertProfile(GymProfileEntity())
            if (dao.getPlansOnce().isEmpty()) {
                dao.insertPlan(MembershipPlanEntity(name = "Monthly", durationDays = 30, price = 1000.0, description = "Standard 1 month gym access"))
                dao.insertPlan(MembershipPlanEntity(name = "Quarterly", durationDays = 90, price = 2700.0, description = "3 months discounted membership"))
                dao.insertPlan(MembershipPlanEntity(name = "Half Yearly", durationDays = 180, price = 5000.0, description = "6 months membership"))
                dao.insertPlan(MembershipPlanEntity(name = "Yearly", durationDays = 365, price = 9000.0, description = "Best value 12 months access"))
            }
            if (dao.getWorkoutPlansOnce().isEmpty()) {
                dao.insertWorkoutPlan(
                    WorkoutPlanEntity(
                        name = "Beginner Full Body",
                        level = "Beginner",
                        description = "3-day full body foundation routine",
                        monday = "Squats 3x12, Push-ups 3x10, Lat Pulldown 3x12, Plank 3x30s",
                        tuesday = "30 min brisk walk & stretching",
                        wednesday = "Goblet Squat 3x12, Dumbbell Press 3x12, Seated Row 3x12, Crunches 3x15",
                        thursday = "Light cardio & mobility",
                        friday = "Lunges 3x10, Shoulder Press 3x12, Bicep Curl 3x12, Tricep Pushdown 3x12",
                        saturday = "20 min cycling + core circuit",
                        sunday = "Rest & recovery"
                    )
                )
                dao.insertWorkoutPlan(
                    WorkoutPlanEntity(
                        name = "Push Pull Legs",
                        level = "Intermediate",
                        description = "Classic 6-day hypertrophy split",
                        monday = "Chest, Shoulders & Triceps: Bench 4x8, Incline DB 3x10, OHP 3x10, Dips 3x12",
                        tuesday = "Back & Biceps: Deadlift 3x6, Pull-ups 4x8, Barbell Row 3x10, Hammer Curl 3x12",
                        wednesday = "Legs: Squat 4x8, RDL 3x10, Leg Press 3x12, Calf Raise 4x15",
                        thursday = "Push (Volume): Incline Press 4x10, Lateral Raise 4x15, Cable Fly 3x12",
                        friday = "Pull (Volume): Lat Pulldown 4x10, Cable Row 3x12, Face Pull 4x15",
                        saturday = "Legs & Abs: Front Squat 3x10, Leg Curl 3x12, Hanging Leg Raise 3x15",
                        sunday = "Rest"
                    )
                )
            }
            dao.insertDietPlan(
                DietPlanEntity(
                    name = "Fat Loss Veg",
                    goal = "Fat loss",
                    calories = 1750,
                    breakfast = "Oats with skim milk, chia seeds & 1 banana",
                    lunch = "2 multigrain rotis, dal, paneer bhurji (100g) & salad",
                    snacks = "Roasted chana + green tea",
                    dinner = "Moong dal chilla (2) with mint chutney & grilled veggies"
                )
            )
            dao.insertDietPlan(
                DietPlanEntity(
                    name = "Lean Muscle High Protein",
                    goal = "Muscle gain",
                    calories = 2600,
                    breakfast = "4 boiled eggs / paneer toast + peanut butter banana shake",
                    lunch = "Rice, chicken breast / soya chunks, dal & curd",
                    snacks = "Whey protein scoop + almonds",
                    dinner = "3 rotis, egg/paneer curry & mixed vegetables"
                )
            )
            dao.insertTemplate(
                MessageTemplateEntity(
                    title = "Expiry reminder",
                    category = "Expiry reminder",
                    body = "Hi {name}, your {plan} membership at {gym} expires on {expiry}. Renew soon to continue your workouts without break!"
                )
            )
            dao.insertTemplate(
                MessageTemplateEntity(
                    title = "Payment due reminder",
                    category = "Payment due",
                    body = "Hi {name}, a balance of {due} is pending for your {gym} membership. Please pay at the desk or scan our UPI QR."
                )
            )
            dao.insertTemplate(
                MessageTemplateEntity(
                    title = "Welcome message",
                    category = "Welcome",
                    body = "Welcome to {gym}, {name}! Your {plan} plan is active till {expiry}. Let's achieve your fitness goals together!"
                )
            )
            dao.insertTemplate(
                MessageTemplateEntity(
                    title = "Today's workout",
                    category = "Workout",
                    body = "Good morning from {gym}! Don't skip today's session. Warm up well, hydrate, and crush your workout!"
                )
            )
            dao.insertGroup(MemberGroupEntity(name = "Morning Batch", description = "5:30 AM – 9:30 AM"))
            dao.insertGroup(MemberGroupEntity(name = "Evening Batch", description = "5:00 PM – 9:30 PM"))
            }
        }
    }
}
