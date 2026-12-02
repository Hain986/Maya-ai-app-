package com.example.data.room

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "voice_command_logs")
data class VoiceCommandLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userCommand: String,
    val mayaResponse: String,
    val mode: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
