package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AssistantMode
import com.example.model.ChatMessageItem
import com.example.model.ChatSender
import com.example.model.MayaReactions
import com.example.model.SavedResume
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await

class MayaFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        private val guestProfileFlow = MutableStateFlow<UserProfile?>(null)
        private val guestMessagesFlow = MutableStateFlow<List<ChatMessageItem>>(emptyList())
        private val guestResumesFlow = MutableStateFlow<List<SavedResume>>(emptyList())
    }

    private fun isGuest(userId: String?): Boolean = userId?.startsWith("guest") == true

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
        }
        return uid
    }

    fun observeProfile(userId: String): Flow<UserProfile?> {
        if (isGuest(userId)) {
            return guestProfileFlow.asStateFlow()
        }
        return flow {
            val uid = requireUserId(userId)
            val path = "users/$uid"
            emitAll(
                db.collection("users").document(uid)
                    .snapshots()
                    .map { snapshot ->
                        if (!snapshot.exists()) null
                        else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        val toLog = fsError ?: (error as? Exception)
                        if (toLog != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(toLog, OperationType.GET, path)
                        }
                        throw error
                    }
            )
        }
    }

    suspend fun ensureProfileInitialized(userId: String, defaultDisplayName: String): Result<Unit> {
        if (isGuest(userId)) {
            if (guestProfileFlow.value == null) {
                guestProfileFlow.value = UserProfile(
                    userId = userId,
                    displayName = defaultDisplayName.trim().ifBlank { "Guest Commander" }.take(60),
                    selectedThemeId = "arc_reactor"
                )
            }
            return Result.success(Unit)
        }
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val initial = UserProfile(
                    userId = uid,
                    displayName = defaultDisplayName.trim().ifBlank { "Commander" }.take(60)
                )
                docRef.set(initial.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(userId: String, fields: Map<String, Any>): Result<Unit> {
        if (isGuest(userId)) {
            val curr = guestProfileFlow.value ?: UserProfile(userId = userId)
            val updated = curr.copy(
                displayName = (fields["displayName"] as? String) ?: curr.displayName,
                bio = (fields["bio"] as? String) ?: curr.bio,
                roleTitle = (fields["roleTitle"] as? String) ?: curr.roleTitle,
                favouriteSong = (fields["favouriteSong"] as? String) ?: curr.favouriteSong,
                favouriteArtist = (fields["favouriteArtist"] as? String) ?: curr.favouriteArtist,
                favouriteSongUrl = (fields["favouriteSongUrl"] as? String) ?: curr.favouriteSongUrl,
                instagramUrl = (fields["instagramUrl"] as? String) ?: curr.instagramUrl,
                youtubeUrl = (fields["youtubeUrl"] as? String) ?: curr.youtubeUrl,
                githubUrl = (fields["githubUrl"] as? String) ?: curr.githubUrl,
                linkedinUrl = (fields["linkedinUrl"] as? String) ?: curr.linkedinUrl,
                twitterUrl = (fields["twitterUrl"] as? String) ?: curr.twitterUrl,
                websiteUrl = (fields["websiteUrl"] as? String) ?: curr.websiteUrl,
                selectedThemeId = (fields["selectedThemeId"] as? String) ?: curr.selectedThemeId,
                customPrimaryHex = (fields["customPrimaryHex"] as? String) ?: curr.customPrimaryHex,
                customSecondaryHex = (fields["customSecondaryHex"] as? String) ?: curr.customSecondaryHex,
                customBackgroundHex = (fields["customBackgroundHex"] as? String) ?: curr.customBackgroundHex,
                emotionMode = (fields["emotionMode"] as? String) ?: curr.emotionMode,
                voiceTone = (fields["voiceTone"] as? String) ?: curr.voiceTone,
                voiceLanguage = (fields["voiceLanguage"] as? String) ?: curr.voiceLanguage,
                appAccessEnabled = (fields["appAccessEnabled"] as? Boolean) ?: curr.appAccessEnabled,
                faceLockEnabled = (fields["faceLockEnabled"] as? Boolean) ?: curr.faceLockEnabled,
                voiceAutoSpeak = (fields["voiceAutoSpeak"] as? Boolean) ?: curr.voiceAutoSpeak,
                touchlessMode = (fields["touchlessMode"] as? Boolean) ?: curr.touchlessMode
            )
            guestProfileFlow.value = updated
            return Result.success(Unit)
        }
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val sanitized = fields.toMutableMap().apply {
                remove("id")
                remove("userId")
                remove("createdAt")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeResumes(userId: String): Flow<List<SavedResume>> {
        if (isGuest(userId)) return guestResumesFlow.asStateFlow()
        return flow {
            val uid = requireUserId(userId)
            val path = "users/$uid/resumes"
            emitAll(
                db.collection("users").document(uid).collection("resumes")
                    .orderBy("updatedAt", Query.Direction.DESCENDING)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(SavedResume::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        val toLog = fsError ?: (error as? Exception)
                        if (toLog != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(toLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    suspend fun saveResume(userId: String, resume: SavedResume): Result<Unit> {
        if (isGuest(userId)) {
            val targetId = if (resume.id.isBlank()) "guest_resume_${System.currentTimeMillis()}" else resume.id
            val updatedResume = resume.copy(id = targetId, userId = userId)
            guestResumesFlow.update { list ->
                val idx = list.indexOfFirst { it.id == targetId }
                if (idx >= 0) list.toMutableList().apply { set(idx, updatedResume) }
                else list + updatedResume
            }
            return Result.success(Unit)
        }
        var docPath = "users/$userId/resumes"
        return try {
            val uid = requireUserId(userId)
            val colRef = db.collection("users").document(uid).collection("resumes")
            if (resume.id.isBlank()) {
                val docRef = colRef.document()
                docPath = docRef.path
                docRef.set(resume.toCreateMap(uid)).await()
            } else {
                val docRef = colRef.document(resume.id)
                docPath = docRef.path
                val updateMap = mapOf(
                    "fullName" to resume.fullName.trim().ifBlank { "Unnamed Profile" }.take(80),
                    "headline" to resume.headline.trim().take(140),
                    "summary" to resume.summary.trim().take(2000),
                    "skills" to resume.skills.map { it.trim() }.filter { it.isNotEmpty() }.take(30),
                    "experience" to resume.experience.trim().take(4000),
                    "education" to resume.education.trim().take(2000),
                    "contactInfo" to resume.contactInfo.trim().take(500),
                    "templateStyle" to resume.templateStyle,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteResume(userId: String, resumeId: String): Result<Unit> {
        if (isGuest(userId)) {
            guestResumesFlow.update { list -> list.filterNot { it.id == resumeId } }
            return Result.success(Unit)
        }
        val docPath = "users/$userId/resumes/$resumeId"
        return try {
            val uid = requireUserId(userId)
            require(resumeId.isNotBlank()) { "Resume ID must not be blank" }
            db.collection("users").document(uid).collection("resumes").document(resumeId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeMessages(userId: String): Flow<List<ChatMessageItem>> {
        if (isGuest(userId)) return guestMessagesFlow.asStateFlow()
        return flow {
            val uid = requireUserId(userId)
            val path = "users/$uid/conversations"
            emitAll(
                db.collection("users").document(uid).collection("conversations")
                    .orderBy("createdAt", Query.Direction.ASCENDING)
                    .limitToLast(60)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(ChatMessageItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        val toLog = fsError ?: (error as? Exception)
                        if (toLog != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(toLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    suspend fun addMessage(
        userId: String,
        sender: ChatSender,
        mode: AssistantMode,
        content: String
    ): Result<Unit> {
        val safeContent = content.trim().take(8000)
        require(safeContent.isNotEmpty()) { "Message content cannot be empty" }
        if (isGuest(userId)) {
            val item = ChatMessageItem(
                id = "guest_msg_${System.currentTimeMillis()}_${(100..999).random()}",
                userId = userId,
                sender = sender.name,
                mode = mode.name,
                content = safeContent,
                createdAt = Timestamp.now()
            )
            guestMessagesFlow.update { it + item }
            return Result.success(Unit)
        }
        var docPath = "users/$userId/conversations"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("conversations").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "sender" to sender.name,
                "mode" to mode.name,
                "content" to safeContent,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleMessageReaction(
        userId: String,
        messageId: String,
        emoji: String
    ): Result<Unit> {
        if (emoji !in MayaReactions.ALL_EMOJIS) {
            return Result.failure(IllegalArgumentException("Unsupported reaction emoji"))
        }
        if (messageId.isBlank()) {
            return Result.failure(IllegalArgumentException("Message ID must not be blank"))
        }
        if (isGuest(userId)) {
            guestMessagesFlow.update { list ->
                list.map { item ->
                    if (item.id == messageId) {
                        val next = if (emoji in item.reactions) {
                            item.reactions - emoji
                        } else {
                            (item.reactions + emoji).distinct().take(MayaReactions.MAX_REACTIONS_PER_MESSAGE)
                        }
                        item.copy(reactions = next)
                    } else {
                        item
                    }
                }
            }
            return Result.success(Unit)
        }
        val docPath = "users/$userId/conversations/$messageId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("conversations").document(messageId)
            db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                if (!snapshot.exists()) {
                    throw IllegalStateException("Message no longer exists.")
                }
                val current = (snapshot.get("reactions") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.filter { it in MayaReactions.ALL_EMOJIS }
                    ?: emptyList()
                val next = if (emoji in current) {
                    current - emoji
                } else {
                    (current + emoji).distinct().take(MayaReactions.MAX_REACTIONS_PER_MESSAGE)
                }
                transaction.update(docRef, "reactions", next)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearConversation(userId: String): Result<Unit> {
        if (isGuest(userId)) {
            guestMessagesFlow.value = emptyList()
            return Result.success(Unit)
        }
        val path = "users/$userId/conversations"
        return try {
            val uid = requireUserId(userId)
            val snap = db.collection("users").document(uid).collection("conversations").get().await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
