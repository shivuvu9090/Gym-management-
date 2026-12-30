package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SettingsEntity::class,
        PlanEntity::class,
        MemberEntity::class,
        PaymentEntity::class,
        AttendanceEntity::class,
        TrainerEntity::class,
        WorkoutPlanEntity::class,
        NotificationEntity::class,
        WhatsappLogEntity::class,
        AuditLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class GymProDatabase : RoomDatabase() {
    abstract fun gymDao(): GymDao

    companion object {
        @Volatile
        private var INSTANCE: GymProDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE settings ADD COLUMN upiId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE settings ADD COLUMN upiPayeeName TEXT NOT NULL DEFAULT 'Golds Gym Sindagi'")
                db.execSQL("UPDATE settings SET gymName = 'Golds Gym Sindagi' WHERE gymName = 'golds.ymg'")
            }
        }

        fun getInstance(context: Context): GymProDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GymProDatabase::class.java,
                    "gym_pro_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
