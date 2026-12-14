package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.io.ByteArrayOutputStream

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class CharacterRole(
    val displayName: String,
    val regionalHint: String,
    val defaultPersonality: String,
    val defaultSpeakingStyle: String,
    val portraitTone: String
) {
    FATHER(
        displayName = "Father",
        regionalHint = "Appa · Nanna · Papa",
        defaultPersonality = "Loving, warm, protective, practical, sometimes strict and playful, proud of your effort.",
        defaultSpeakingStyle = "Short conversational Tanglish texts, checks if you ate or reached safely, listens first without lecturing.",
        portraitTone = "warm dignified middle-aged South Asian father with kind eyes, casual cotton shirt"
    ),
    BROTHER(
        displayName = "Brother",
        regionalHint = "Anna · Annaya · Bhaiya",
        defaultPersonality = "Playful, fiercely loyal, teases first then backs you up completely when things get tough.",
        defaultSpeakingStyle = "Quick teasing banter, uses everyday slang freely, gives honest no-nonsense perspective.",
        portraitTone = "friendly young adult South Asian brother with a warm mischievous grin, casual t-shirt or flannel"
    ),
    GIRLFRIEND(
        displayName = "Girlfriend",
        regionalHint = "Warm & Affectionate",
        defaultPersonality = "Expressive, affectionate, playful, attentive to little moods, shares her own day honestly.",
        defaultSpeakingStyle = "Natural everyday texting, playful teasing, affectionate nicknames, switches smoothly between English and native words.",
        portraitTone = "warm expressive young adult South Asian woman smiling gently in golden hour light, casual modern attire"
    ),
    WIFE(
        displayName = "Wife",
        regionalHint = "Partner & Confidante",
        defaultPersonality = "Deeply supportive, candid, witty, grounded partner who celebrates wins and talks through stress.",
        defaultSpeakingStyle = "Comfortable everyday rhythm, inside jokes, candid care without lecturing.",
        portraitTone = "graceful warm South Asian woman in her late 20s or 30s with gentle confident smile, soft contemporary kurta"
    ),
    TEACHER(
        displayName = "Teacher",
        regionalHint = "Sir · Ma'am · Mentor",
        defaultPersonality = "Encouraging, patient, sharp mentor who pushes you thoughtfully without harshness.",
        defaultSpeakingStyle = "Clear everyday language, relatable analogies, respectful warmth without sounding textbook-stiff.",
        portraitTone = "approachable inspiring South Asian mentor with spectacles and kind expression, warm sunlit study background"
    ),
    FRIEND(
        displayName = "Best Friend",
        regionalHint = "Machan · Macha · Yaar",
        defaultPersonality = "Easygoing, funny, unfiltered, always up for late-night rants, cricket/cinema chat, and honest hype.",
        defaultSpeakingStyle = "Super natural slang, casual short replies, playful roasting, zero preachiness.",
        portraitTone = "cheerful relaxed young adult South Asian best friend laughing in warm cafe lighting, casual jacket"
    );

    companion object {
        fun fromRaw(raw: String): CharacterRole =
            entries.firstOrNull { it.name == raw } ?: FRIEND
    }
}

enum class SupportedLanguage(
    val displayName: String,
    val scriptLabel: String,
    val launchFeatured: Boolean,
    val slangStyles: List<SlangStyleOption>
) {
    TAMIL(
        displayName = "Tamil",
        scriptLabel = "Tanglish",
        launchFeatured = true,
        slangStyles = listOf(
            SlangStyleOption(
                id = "General Spoken Tamil",
                label = "General Spoken Tamil",
                sample = "Saaptiya pa? Office eppadi pochu? Seekiram thoongu."
            ),
            SlangStyleOption(
                id = "Chennai Casual",
                label = "Chennai Casual",
                sample = "Dei enna scene? Saaptiya illaya da, sollu!"
            ),
            SlangStyleOption(
                id = "Coimbatore Warm",
                label = "Coimbatore Warm",
                sample = "Enna nga, romba tired ah irukkeenga pola? Konjam rest edunga."
            ),
            SlangStyleOption(
                id = "Madurai Expressive",
                label = "Madurai Expressive",
                sample = "Mapla kalakkita po! Unakku eppovume mass dhaan."
            )
        )
    ),
    TELUGU(
        displayName = "Telugu",
        scriptLabel = "Tenglish",
        launchFeatured = false,
        slangStyles = listOf(
            SlangStyleOption(
                id = "Hyderabad Casual",
                label = "Hyderabad Casual",
                sample = "Enti mama, full busy aipoyava? Dinner ayinda leda?"
            ),
            SlangStyleOption(
                id = "Andhra Warm",
                label = "Andhra Warm",
                sample = "Baga chesav ra, tension padaku antha set avtundi."
            )
        )
    ),
    KANNADA(
        displayName = "Kannada",
        scriptLabel = "Kanglish",
        launchFeatured = false,
        slangStyles = listOf(
            SlangStyleOption(
                id = "Bengaluru Casual",
                label = "Bengaluru Casual",
                sample = "Yen macha, sakkath busy na? Coffee aaytha?"
            ),
            SlangStyleOption(
                id = "Mysuru Warm",
                label = "Mysuru Warm",
                sample = "Chinte madbedi ri, ella chennage agutte."
            )
        )
    ),
    HINDI(
        displayName = "Hindi",
        scriptLabel = "Hinglish",
        launchFeatured = false,
        slangStyles = listOf(
            SlangStyleOption(
                id = "Everyday Hinglish",
                label = "Everyday Hinglish",
                sample = "Arre yaar, kya scene hai aaj? Sab theek chal raha na?"
            ),
            SlangStyleOption(
                id = "Warm Family Hinglish",
                label = "Warm Family Hinglish",
                sample = "Khana khaya beta? Zyada stress mat le, aaram se baat karte hain."
            )
        )
    );

    companion object {
        fun fromRaw(raw: String): SupportedLanguage =
            entries.firstOrNull { it.name == raw } ?: TAMIL
    }
}

data class SlangStyleOption(
    val id: String,
    val label: String,
    val sample: String
)

enum class MemoryCategory(val label: String, val helperText: String, val isCoreDimension: Boolean = true) {
    PERSONALITY("Personality", "Introvert, extrovert, playful, serious, etc."),
    COMMUNICATION("Communication Style", "Short replies, detailed messages, humour, slang"),
    EMOTIONAL("Emotional Patterns", "How you express happiness, sadness, stress, or recurring moods"),
    VULNERABILITY("Vulnerability & Care", "When you feel overwhelmed or recurring worries where gentle care helps"),
    INTERESTS("Interests", "Things you enjoy, dislike, and frequently discuss"),
    BEHAVIOUR("Behaviour Patterns", "Daily routines, habits, and recurring situations"),
    RELATIONSHIPS("Relationships", "Important people, family connections, and life context"),
    PREFERENCES("Preferences", "How you prefer to receive advice, affection, and emotional support"),
    MILESTONE("Shared Moment", "Important moments, achievements, family events, and cherished conversations", isCoreDimension = false),
    EVENT("Upcoming Events", "Exams, interviews, trips, birthdays, milestones", isCoreDimension = false),
    AVOID("Topics to Avoid", "Boundaries your companions should steer clear of", isCoreDimension = false);

    companion object {
        fun fromRaw(raw: String): MemoryCategory = when (raw.uppercase()) {
            "STYLE" -> COMMUNICATION
            "PEOPLE" -> RELATIONSHIPS
            "GOAL" -> INTERESTS
            "COMFORT" -> PREFERENCES
            "SENSITIVE" -> VULNERABILITY
            else -> entries.firstOrNull { it.name == raw.uppercase() } ?: PREFERENCES
        }
    }
}

enum class MemoryConfidence(val label: String) {
    OBSERVED("Direct fact"),
    EMERGING("Emerging pattern"),
    CONFIRMED("Recurring pattern");

    companion object {
        fun fromRaw(raw: String?): MemoryConfidence =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OBSERVED
    }
}

enum class MemoryProposalAction {
    CREATE,
    UPDATE_EXISTING,
    REINFORCE_EXISTING;

    companion object {
        fun fromRaw(raw: String?): MemoryProposalAction =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CREATE
    }
}

enum class MessageSender {
    USER,
    CHARACTER,
    SYSTEM;

    companion object {
        fun fromRaw(raw: String): MessageSender =
            entries.firstOrNull { it.name == raw } ?: CHARACTER
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val ageConfirmed: Boolean = false,
    val aiDisclosureAccepted: Boolean = false,
    val proactiveCheckInsEnabled: Boolean = true,
    val preferredLanguage: String = SupportedLanguage.TAMIL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompanionCharacter(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val role: String = CharacterRole.FRIEND.name,
    val language: String = SupportedLanguage.TAMIL.name,
    val slangStyle: String = "General Spoken Tamil",
    val personality: String = "",
    val speakingStyle: String = "",
    val relationshipDetails: String = "",
    val avatarBase64: String? = null,
    val portraitGenCount: Long = 0L,
    val checkInsEnabled: Boolean = true,
    val lastMessagePreview: String? = null,
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): CharacterRole = CharacterRole.fromRaw(role)
    fun languageEnum(): SupportedLanguage = SupportedLanguage.fromRaw(language)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val characterId: String = "",
    val sender: String = MessageSender.USER.name,
    val text: String = "",
    val emotionTag: String? = null,
    val crisisTriggered: Boolean = false,
    val failed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun senderEnum(): MessageSender = MessageSender.fromRaw(sender)
}

@Keep
@IgnoreExtraProperties
data class UserMemory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val characterId: String = "",
    val characterName: String = "",
    val category: String = MemoryCategory.PREFERENCES.name,
    val factText: String = "",
    val sensitive: Boolean = false,
    val confidence: String = MemoryConfidence.OBSERVED.name,
    val evidenceCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): MemoryCategory = MemoryCategory.fromRaw(category)
    fun confidenceEnum(): MemoryConfidence = MemoryConfidence.fromRaw(confidence)
}

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetType: String = "MESSAGE",
    val characterId: String = "",
    val messageId: String? = null,
    val reason: String = "",
    val details: String? = null,
    val contentSnippet: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class PendingMemoryProposal(
    val category: MemoryCategory,
    val factText: String,
    val sensitive: Boolean,
    val confidence: MemoryConfidence = MemoryConfidence.OBSERVED,
    val action: MemoryProposalAction = MemoryProposalAction.CREATE,
    val targetMemoryId: String? = null
)

object AvatarCodec {
    private const val MAX_DIM = 256
    private const val JPEG_QUALITY = 72
    private const val MAX_BASE64_LENGTH = 75_000

    fun encodePortrait(bitmap: Bitmap): String {
        val scaled = scaleCenterCrop(bitmap, MAX_DIM)
        var quality = JPEG_QUALITY
        var encoded = ""
        while (quality >= 35) {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val bytes = out.toByteArray()
            encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (encoded.length <= MAX_BASE64_LENGTH) break
            quality -= 10
        }
        return encoded.take(MAX_BASE64_LENGTH)
    }

    fun decodePortrait(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleCenterCrop(source: Bitmap, targetSize: Int): Bitmap {
        val size = minOf(source.width, source.height)
        val x = (source.width - size) / 2
        val y = (source.height - size) / 2
        val square = Bitmap.createBitmap(source, x, y, size, size)
        return Bitmap.createScaledBitmap(square, targetSize, targetSize, true)
    }
}
