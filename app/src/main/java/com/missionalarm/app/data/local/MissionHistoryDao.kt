package com.missionalarm.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MissionHistoryDao {

    @Query("SELECT * FROM mission_history ORDER BY completedAtMillis DESC, id DESC")
    fun observeAll(): Flow<List<MissionHistoryEntity>>

    @Query("SELECT COUNT(*) FROM mission_history WHERE status = 'COMPLETED'")
    fun observeCompletedCount(): Flow<Int>

    @Query("SELECT * FROM mission_history ORDER BY completedAtMillis DESC, id DESC")
    suspend fun getAllSnapshot(): List<MissionHistoryEntity>

    @Query("SELECT * FROM mission_history WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getByDateIso(dateIso: String): MissionHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MissionHistoryEntity): Long
}
