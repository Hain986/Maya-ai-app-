package com.example.data.room

import android.content.Context
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.model.AvatarAccessory
import com.example.model.AvatarAnimation
import com.example.model.AvatarArchetype
import com.example.model.AvatarConfig
import com.example.model.AvatarExpression
import com.example.model.AvatarHairStyle
import com.example.model.AvatarOutfitStyle
import com.example.model.RoomEnvironment
import com.example.model.VoiceChangerPreset
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "maya_memories")
data class MayaMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val memoryText: String,
    val importance: Int = 2,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_avatars")
data class SavedAvatarEntity(
    @PrimaryKey val id: String,
    val avatarName: String,
    val archetype: String,
    val hairStyle: String,
    val outfitStyle: String,
    val accessory: String,
    val animation: String,
    val expression: String,
    val roomEnvironment: String,
    val primaryHex: String,
    val secondaryHex: String,
    val skinToneHex: String,
    val hairColorHex: String,
    val roomGlowHex: String,
    val voiceChanger: String,
    val styleNotes: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toConfig(): AvatarConfig = AvatarConfig(
        id = id,
        avatarName = avatarName,
        archetype = AvatarArchetype.entries.firstOrNull { it.name == archetype } ?: AvatarArchetype.CYBER_MAYA,
        hairStyle = AvatarHairStyle.entries.firstOrNull { it.name == hairStyle } ?: AvatarHairStyle.LONG_FLOWING,
        outfitStyle = AvatarOutfitStyle.entries.firstOrNull { it.name == outfitStyle } ?: AvatarOutfitStyle.HOLO_SUIT,
        accessory = AvatarAccessory.entries.firstOrNull { it.name == accessory } ?: AvatarAccessory.CROWN,
        animation = AvatarAnimation.entries.firstOrNull { it.name == animation } ?: AvatarAnimation.IDLE_BREATHING,
        expression = AvatarExpression.entries.firstOrNull { it.name == expression } ?: AvatarExpression.HAPPY,
        roomEnvironment = RoomEnvironment.entries.firstOrNull { it.name == roomEnvironment } ?: RoomEnvironment.COZY_BEDROOM,
        primaryHex = primaryHex,
        secondaryHex = secondaryHex,
        skinToneHex = skinToneHex,
        hairColorHex = hairColorHex,
        roomGlowHex = roomGlowHex,
        voiceChanger = VoiceChangerPreset.fromRaw(voiceChanger),
        styleNotes = styleNotes
    )

    companion object {
        fun fromConfig(config: AvatarConfig, idOverride: String = config.id): SavedAvatarEntity = SavedAvatarEntity(
            id = idOverride.ifBlank { "avatar_${System.currentTimeMillis()}" },
            avatarName = config.avatarName.trim().ifBlank { "Maya Custom" }.take(40),
            archetype = config.archetype.name,
            hairStyle = config.hairStyle.name,
            outfitStyle = config.outfitStyle.name,
            accessory = config.accessory.name,
            animation = config.animation.name,
            expression = config.expression.name,
            roomEnvironment = config.roomEnvironment.name,
            primaryHex = config.primaryHex,
            secondaryHex = config.secondaryHex,
            skinToneHex = config.skinToneHex,
            hairColorHex = config.hairColorHex,
            roomGlowHex = config.roomGlowHex,
            voiceChanger = config.voiceChanger.name,
            styleNotes = config.styleNotes.take(240),
            updatedAtMillis = System.currentTimeMillis()
        )
    }
}

@Dao
interface MayaMemoryDao {
    @Query("SELECT * FROM maya_memories ORDER BY importance DESC, createdAtMillis DESC LIMIT 60")
    fun observeMemories(): Flow<List<MayaMemoryEntity>>

    @Query("SELECT * FROM maya_memories ORDER BY importance DESC, createdAtMillis DESC LIMIT 20")
    suspend fun getTopMemories(): List<MayaMemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MayaMemoryEntity)

    @Query("DELETE FROM maya_memories WHERE id = :id")
    suspend fun deleteMemory(id: Long)

    @Query("DELETE FROM maya_memories")
    suspend fun clearAllMemories()
}

@Dao
interface SavedAvatarDao {
    @Query("SELECT * FROM saved_avatars ORDER BY updatedAtMillis DESC")
    fun observeSavedAvatars(): Flow<List<SavedAvatarEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAvatar(avatar: SavedAvatarEntity)

    @Query("DELETE FROM saved_avatars WHERE id = :id")
    suspend fun deleteAvatar(id: String)
}

class MayaCreatorRepository(context: Context) {
    private val db = MayaRoomDatabase.getInstance(context)
    private val memoryDao = db.mayaMemoryDao()
    private val avatarDao = db.savedAvatarDao()

    val memories: Flow<List<MayaMemoryEntity>> = memoryDao.observeMemories()
    val savedAvatars: Flow<List<SavedAvatarEntity>> = avatarDao.observeSavedAvatars()

    suspend fun getTopMemories(): List<MayaMemoryEntity> = memoryDao.getTopMemories()

    suspend fun addMemory(category: String, text: String, importance: Int = 2) {
        val clean = text.trim().take(280)
        if (clean.isBlank()) return
        val existing = memoryDao.getTopMemories()
        if (existing.any { it.memoryText.equals(clean, ignoreCase = true) }) return
        memoryDao.insertMemory(
            MayaMemoryEntity(
                category = category.trim().ifBlank { "Conversation" }.take(32),
                memoryText = clean,
                importance = importance.coerceIn(1, 3)
            )
        )
    }

    suspend fun deleteMemory(id: Long) = memoryDao.deleteMemory(id)

    suspend fun clearMemories() = memoryDao.clearAllMemories()

    suspend fun autoExtractMemoryIfPresent(userPrompt: String) {
        val trimmed = userPrompt.trim()
        if (trimmed.length < 6) return
        val lower = trimmed.lowercase()
        val matchCategory = when {
            lower.startsWith("remember ") || lower.contains("yaad rakh") || lower.contains("don't forget") -> "Pinned Fact" to 3
            lower.contains("my name is ") || lower.contains("mera naam ") || lower.contains("call me ") -> "Identity" to 3
            lower.contains("i live in ") || lower.contains("i am from ") || lower.contains("main ") && lower.contains(" se hu") -> "Location" to 2
            lower.contains("my favourite") || lower.contains("my favorite") || lower.contains("i love ") || lower.contains("i like ") || lower.contains("mujhe pasand") -> "Preference" to 2
            lower.contains("my goal ") || lower.contains("i am learning ") || lower.contains("i am building ") || lower.contains("my project ") -> "Goal & Project" to 2
            else -> null
        } ?: return

        addMemory(
            category = matchCategory.first,
            text = trimmed,
            importance = matchCategory.second
        )
    }

    suspend fun saveAvatar(config: AvatarConfig): String {
        val id = if (config.id.isBlank() || config.id == "default_maya") {
            "avatar_${System.currentTimeMillis()}"
        } else {
            config.id
        }
        val entity = SavedAvatarEntity.fromConfig(config, idOverride = id)
        avatarDao.upsertAvatar(entity)
        return id
    }

    suspend fun deleteAvatar(id: String) = avatarDao.deleteAvatar(id)
}
