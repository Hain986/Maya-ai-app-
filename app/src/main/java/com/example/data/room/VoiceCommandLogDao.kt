package com.example.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VoiceCommandLogDao {
    @Query("SELECT * FROM voice_command_logs ORDER BY timestampMillis DESC LIMIT 100")
    fun observeRecentLogs(): Flow<List<VoiceCommandLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: VoiceCommandLogEntity)

    @Query("DELETE FROM voice_command_logs")
    suspend fun clearLogs()
}
