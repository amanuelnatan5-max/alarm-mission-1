package com.missionalarm.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MissionHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MissionAlarmDatabase : RoomDatabase() {
    abstract fun missionHistoryDao(): MissionHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: MissionAlarmDatabase? = null

        fun getInstance(context: Context): MissionAlarmDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MissionAlarmDatabase::class.java,
                    "mission_alarm.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
