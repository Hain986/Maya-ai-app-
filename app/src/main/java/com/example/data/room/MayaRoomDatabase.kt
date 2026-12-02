package com.example.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        VoiceCommandLogEntity::class,
        MayaMemoryEntity::class,
        SavedAvatarEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MayaRoomDatabase : RoomDatabase() {
    abstract fun voiceCommandLogDao(): VoiceCommandLogDao
    abstract fun mayaMemoryDao(): MayaMemoryDao
    abstract fun savedAvatarDao(): SavedAvatarDao

    companion object {
        @Volatile
        private var INSTANCE: MayaRoomDatabase? = null

        fun getInstance(context: Context): MayaRoomDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MayaRoomDatabase::class.java,
                    "maya_room_logs.db"
                ).fallbackToDestructiveMigration(true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
