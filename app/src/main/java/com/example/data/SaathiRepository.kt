package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SaathiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    // --- USER PROFILE & ONBOARDING (FR-01, FR-02, FR-03, FR-21) ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logFlowErrorIfSignedIn(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String?
    ): Result<UserProfile> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val existing = snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) return Result.success(existing)
            }
            val safeName = displayName.trim().ifBlank { "Friend" }.take(80)
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "displayName" to safeName,
                "email" to email?.trim()?.take(160)?.takeIf { it.isNotEmpty() },
                "ageConfirmed" to false,
                "aiDisclosureAccepted" to false,
                "proactiveCheckInsEnabled" to true,
                "preferredLanguage" to SupportedLanguage.TAMIL.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = safeName,
                    email = email,
                    ageConfirmed = false,
                    aiDisclosureAccepted = false,
                    proactiveCheckInsEnabled = true,
                    preferredLanguage = SupportedLanguage.TAMIL.name
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun completeOnboarding(
        preferredLanguage: SupportedLanguage,
        proactiveCheckInsEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val user = auth.currentUser
                val safeName = (user?.displayName ?: "Friend").trim().ifBlank { "Friend" }.take(80)
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to user?.email?.trim()?.take(160)?.takeIf { it.isNotEmpty() },
                    "ageConfirmed" to true,
                    "aiDisclosureAccepted" to true,
                    "proactiveCheckInsEnabled" to proactiveCheckInsEnabled,
                    "preferredLanguage" to preferredLanguage.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "ageConfirmed" to true,
                        "aiDisclosureAccepted" to true,
                        "proactiveCheckInsEnabled" to proactiveCheckInsEnabled,
                        "preferredLanguage" to preferredLanguage.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateGlobalPreferences(
        proactiveCheckInsEnabled: Boolean,
        preferredLanguage: SupportedLanguage
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "proactiveCheckInsEnabled" to proactiveCheckInsEnabled,
                    "preferredLanguage" to preferredLanguage.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- COMPANION CHARACTERS (FR-04 to FR-10) ---

    fun observeCharacters(userId: String): Flow<List<CompanionCharacter>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/characters"
        emitAll(
            db.collection("users").document(userId).collection("characters")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CompanionCharacter::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending {
                        it.lastMessageAt ?: it.updatedAt ?: it.createdAt ?: Timestamp(0, 0)
                    }
                }
                .catch { error ->
                    logFlowErrorIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeCharacter(userId: String, characterId: String): Flow<CompanionCharacter?> = flow {
        require(userId.isNotBlank() && characterId.isNotBlank())
        val path = "users/$userId/characters/$characterId"
        emitAll(
            db.collection("users").document(userId)
                .collection("characters").document(characterId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CompanionCharacter::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logFlowErrorIfSignedIn(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun createCharacter(
        name: String,
        role: CharacterRole,
        language: SupportedLanguage,
        slangStyle: String,
        personality: String,
        speakingStyle: String,
        relationshipDetails: String,
        avatarBase64: String?,
        portraitGenCount: Int,
        checkInsEnabled: Boolean
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/characters"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(50)
            require(cleanName.isNotEmpty()) { "Character name cannot be empty." }
            val cleanPersonality = personality.trim().ifBlank { role.defaultPersonality }.take(600)
            val cleanSlang = slangStyle.trim().ifBlank { language.slangStyles.first().id }.take(60)
            val docRef = db.collection("users").document(uid).collection("characters").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "name" to cleanName,
                "role" to role.name,
                "language" to language.name,
                "slangStyle" to cleanSlang,
                "personality" to cleanPersonality,
                "speakingStyle" to speakingStyle.trim().take(400),
                "relationshipDetails" to relationshipDetails.trim().take(600),
                "avatarBase64" to avatarBase64?.take(80_000)?.takeIf { it.isNotBlank() },
                "portraitGenCount" to portraitGenCount.coerceIn(0, 3),
                "checkInsEnabled" to checkInsEnabled,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCharacter(
        characterId: String,
        name: String,
        role: CharacterRole,
        language: SupportedLanguage,
        slangStyle: String,
        personality: String,
        speakingStyle: String,
        relationshipDetails: String,
        avatarBase64: String?,
        portraitGenCount: Int,
        checkInsEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/characters/$characterId"
        return try {
            val uid = requireUserId()
            require(characterId.isNotBlank()) { "Character ID required" }
            val cleanName = name.trim().take(50)
            require(cleanName.isNotEmpty()) { "Character name cannot be empty." }
            val cleanPersonality = personality.trim().ifBlank { role.defaultPersonality }.take(600)
            val cleanSlang = slangStyle.trim().ifBlank { language.slangStyles.first().id }.take(60)
            val docRef = db.collection("users").document(uid).collection("characters").document(characterId)
            docPath = docRef.path

            val updates = mutableMapOf<String, Any?>(
                "name" to cleanName,
                "role" to role.name,
                "language" to language.name,
                "slangStyle" to cleanSlang,
                "personality" to cleanPersonality,
                "speakingStyle" to speakingStyle.trim().take(400),
                "relationshipDetails" to relationshipDetails.trim().take(600),
                "portraitGenCount" to portraitGenCount.coerceIn(0, 3),
                "checkInsEnabled" to checkInsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!avatarBase64.isNullOrBlank()) {
                updates["avatarBase64"] = avatarBase64.take(80_000)
            }
            docRef.update(updates.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCharacter(characterId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/characters/$characterId"
        return try {
            val uid = requireUserId()
            require(characterId.isNotBlank())
            val charRef = db.collection("users").document(uid).collection("characters").document(characterId)
            docPath = charRef.path

            // Delete nested messages first
            val messages = charRef.collection("messages").get().await()
            for (chunk in messages.documents.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            charRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- CHAT MESSAGES (FR-15, NFR-05) ---

    fun observeMessages(userId: String, characterId: String): Flow<List<ChatMessage>> = flow {
        require(userId.isNotBlank() && characterId.isNotBlank())
        val path = "users/$userId/characters/$characterId/messages"
        emitAll(
            db.collection("users").document(userId)
                .collection("characters").document(characterId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logFlowErrorIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addMessage(
        characterId: String,
        sender: MessageSender,
        text: String,
        emotionTag: String? = null,
        crisisTriggered: Boolean = false,
        failed: Boolean = false
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/characters/$characterId/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(4000)
            require(cleanText.isNotEmpty()) { "Message text cannot be empty." }
            val charRef = db.collection("users").document(uid).collection("characters").document(characterId)
            val msgRef = charRef.collection("messages").document()
            docPath = msgRef.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "characterId" to characterId,
                "sender" to sender.name,
                "text" to cleanText,
                "emotionTag" to emotionTag?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
                "crisisTriggered" to crisisTriggered,
                "failed" to failed,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            msgRef.set(payload).await()

            // Update character preview summary
            charRef.update(
                mapOf(
                    "lastMessagePreview" to cleanText.take(180),
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMessageStatus(
        characterId: String,
        messageId: String,
        failed: Boolean,
        crisisTriggered: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/characters/$characterId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("characters").document(characterId)
                .collection("messages").document(messageId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "failed" to failed,
                    "crisisTriggered" to crisisTriggered,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- MEMORIES (FR-22 to FR-27) ---

    fun observeMemories(userId: String): Flow<List<UserMemory>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/memories"
        emitAll(
            db.collection("users").document(userId).collection("memories")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserMemory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logFlowErrorIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addMemory(
        characterId: String,
        characterName: String,
        category: MemoryCategory,
        factText: String,
        sensitive: Boolean,
        confidence: MemoryConfidence = MemoryConfidence.OBSERVED,
        evidenceCount: Int = 1
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val cleanFact = factText.trim().take(400)
            require(cleanFact.isNotEmpty()) { "Memory text cannot be empty." }
            val docRef = db.collection("users").document(uid).collection("memories").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "characterId" to characterId.trim().take(128),
                "characterName" to characterName.trim().take(60),
                "category" to category.name,
                "factText" to cleanFact,
                "sensitive" to sensitive,
                "confidence" to confidence.name,
                "evidenceCount" to evidenceCount.coerceIn(1, 1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMemory(
        memoryId: String,
        category: MemoryCategory,
        factText: String,
        sensitive: Boolean,
        confidence: MemoryConfidence? = null,
        evidenceCount: Int? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val cleanFact = factText.trim().take(400)
            require(memoryId.isNotBlank() && cleanFact.isNotEmpty())
            val docRef = db.collection("users").document(uid).collection("memories").document(memoryId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "category" to category.name,
                "factText" to cleanFact,
                "sensitive" to sensitive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (confidence != null) {
                updates["confidence"] = confidence.name
            }
            if (evidenceCount != null) {
                updates["evidenceCount"] = evidenceCount.coerceIn(1, 1000)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            require(memoryId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("memories").document(memoryId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAllMemories(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val snapshot = db.collection("users").document(uid).collection("memories").get().await()
            for (chunk in snapshot.documents.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- SAFETY REPORTS (FR-31) ---

    suspend fun submitReport(
        targetType: String,
        characterId: String,
        messageId: String?,
        reason: String,
        details: String?,
        contentSnippet: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reports"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("reports").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "targetType" to if (targetType == "IMAGE") "IMAGE" else "MESSAGE",
                "characterId" to characterId.trim().take(128).ifBlank { "unknown" },
                "messageId" to messageId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
                "reason" to reason.trim().take(80).ifBlank { "Other safety concern" },
                "details" to details?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                "contentSnippet" to contentSnippet?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- FULL ACCOUNT & DATA DELETION (FR-01, NFR-03) ---

    suspend fun deleteAccountAndAllData(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("No signed-in user to delete.")
            val uid = user.uid
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path

            // 1. Delete all characters and their messages
            val chars = userRef.collection("characters").get().await()
            for (charDoc in chars.documents) {
                val msgs = charDoc.reference.collection("messages").get().await()
                for (chunk in msgs.documents.chunked(400)) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
                charDoc.reference.delete().await()
            }

            // 2. Delete all memories
            val memories = userRef.collection("memories").get().await()
            for (chunk in memories.documents.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }

            // 3. Delete all reports
            val reports = userRef.collection("reports").get().await()
            for (chunk in reports.documents.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }

            // 4. Delete user profile document
            userRef.delete().await()

            // 5. Delete Firebase Auth account
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun logFlowErrorIfSignedIn(
        error: Throwable,
        uid: String,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
