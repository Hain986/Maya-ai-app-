package com.example.data.room

import android.content.Context
import kotlinx.coroutines.flow.Flow

class VoiceCommandLogRepository(context: Context) {
    private val dao = MayaRoomDatabase.getInstance(context).voiceCommandLogDao()

    val recentLogs: Flow<List<VoiceCommandLogEntity>> = dao.observeRecentLogs()

    suspend fun logCommand(userCommand: String, mayaResponse: String, mode: String) {
        dao.insertLog(
            VoiceCommandLogEntity(
                userCommand = userCommand,
                mayaResponse = mayaResponse,
                mode = mode
            )
        )
    }

    suspend fun clearAll() {
        dao.clearLogs()
    }
}
