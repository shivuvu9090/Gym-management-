package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
    version = 1,
    exportSchema = false
)
abstract class GymProDatabase : RoomDatabase() {
    abstract fun gymDao(): GymDao

    companion object {
        @Volatile
        private var INSTANCE: GymProDatabase? = null

        fun getInstance(context: Context): GymProDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GymProDatabase::class.java,
                    "gym_pro_local.db"
                ).build().also { INSTANCE = it }
            }
    }
}
