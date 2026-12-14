package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ChatMessage
import com.example.data.CompanionCharacter
import com.example.data.MemoryCategory
import com.example.data.MemoryConfidence
import com.example.data.MemoryProposalAction
import com.example.data.MessageSender
import com.example.data.PendingMemoryProposal
import com.example.data.SafetyGuard
import com.example.data.SupportedLanguage
import com.example.data.UserMemory
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.HarmBlockThreshold
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.HarmCategory
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SafetySetting
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "SaathiAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"

private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class SaathiAiService {

    private val safetySettings = listOf(
        SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, HarmBlockThreshold.LOW_AND_ABOVE),
        SafetySetting(HarmCategory.DANGEROUS_CONTENT, HarmBlockThreshold.MEDIUM_AND_ABOVE)
    )

    private val imageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            },
            safetySettings = safetySettings
        )
    }

    private val memorySchema = Schema.obj(
        properties = mapOf(
            "shouldRemember" to Schema.boolean(
                description = "True only if the recent conversation reveals a clear direct fact, preference, boundary, upcoming event, or genuine behavioural/emotional pattern worth remembering or updating."
            ),
            "action" to Schema.enumeration(
                values = MemoryProposalAction.entries.map { it.name },
                description = "CREATE for a new insight, REINFORCE_EXISTING if an existing pattern appeared again, or UPDATE_EXISTING if the user's behaviour, preference, or situation changed."
            ),
            "targetMemoryId" to Schema.string(
                description = "When action is REINFORCE_EXISTING or UPDATE_EXISTING, copy the exact existing memory ID; otherwise empty string."
            ),
            "category" to Schema.enumeration(
                values = MemoryCategory.entries.map { it.name },
                description = "Best matching learning dimension or timeline category: PERSONALITY, COMMUNICATION, EMOTIONAL, VULNERABILITY, INTERESTS, BEHAVIOUR, RELATIONSHIPS, PREFERENCES, MILESTONE, EVENT, or AVOID."
            ),
            "factText" to Schema.string(
                description = "Short, respectful, plain-English observation grounded strictly in what the user actually showed or said (max 180 chars). Never diagnose mental health conditions or judge vulnerability as weakness."
            ),
            "confidence" to Schema.enumeration(
                values = MemoryConfidence.entries.map { it.name },
                description = "OBSERVED for an explicitly stated fact/preference; EMERGING for a first-time behavioural/style cue; CONFIRMED for a recurring pattern seen across multiple messages."
            ),
            "sensitive" to Schema.boolean(
                description = "True for VULNERABILITY, AVOID, recurring worries/stress, emotional overwhelm, health, grief, trauma, loneliness, or personal struggles that require asking user permission before saving."
            )
        )
    )

    private val memoryExtractorPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = memorySchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    """
                    You are an ethical Adaptive Human Understanding analyser for an Indian regional-slang companion app (Tanglish, Tenglish, Kanglish, Hinglish, English).
                    Your goal is to understand the person behind the messages — continuously noticing how they communicate, what makes them happy, what worries them, how they express emotions, what they care about, how they prefer to be treated, and what they remember and frequently discuss.
                    Given recent chat turns and existing saved insights, decide if there is ONE clear, respectful insight to CREATE, REINFORCE_EXISTING, or UPDATE_EXISTING across these learning dimensions:
                    1. PERSONALITY: introvert/extrovert tendencies, playful, serious, grounded, etc.
                    2. COMMUNICATION: how the user communicates — short replies vs detailed messages, humour style, slang habits.
                    3. EMOTIONAL: how they naturally express emotions (happiness, sadness, stress), what makes them happy, and recurring moods.
                    4. VULNERABILITY: what worries them, stressful situations, or moments when they feel emotionally overwhelmed and need gentle support (ALWAYS set sensitive=true).
                    5. INTERESTS: what they care about, enjoy, dislike, hobbies, and topics they remember or frequently discuss.
                    6. BEHAVIOUR: daily routines, habits, sleep/work schedules, and recurring situations.
                    7. RELATIONSHIPS: important people, family connections, coworkers, and meaningful past or upcoming life experiences.
                    8. PREFERENCES: how they prefer to be treated, and how they like to receive advice, affection, and emotional support.
                    9. MILESTONE: Shared Memories Timeline — important personal moments, achievements, promotions, wins, family events, celebrations, or especially meaningful conversations worth preserving on their life timeline.
                    10. EVENT: upcoming exams, interviews, trips, birthdays, or milestones to check in on later.
                    11. AVOID: emotional boundaries and topics they do not want brought up (ALWAYS set sensitive=true).

                    PERSONALITY EVOLUTION & ETHICAL LEARNING RULES:
                    - Ignore casual small talk ("hi", "saaptiya", "ok pa", "hmm") unless a recurring communication/routine pattern is clearly established across multiple messages.
                    - Distinguish observed facts (confidence=OBSERVED) from tentative first-time cues (confidence=EMERGING) and recurring patterns across multiple turns (confidence=CONFIRMED).
                    - PERSONALITY EVOLUTION: When the user's communication style (e.g., shifting from short replies to longer reflections, more playful or more calm) or support preferences change compared to an older COMMUNICATION, PERSONALITY, or PREFERENCES insight, use UPDATE_EXISTING with that exact targetMemoryId to smoothly evolve the saved insight rather than clinging to outdated habits.
                    - SHARED MEMORIES TIMELINE: Capture genuine achievements, family events, life moments, and meaningful conversations as MILESTONE (confidence=OBSERVED) so they are preserved chronologically.
                    - Do NOT judge personality or emotional patterns from a single casual message — use EMERGING or skip until clear.
                    - If an existing memory already captures this topic, use REINFORCE_EXISTING or UPDATE_EXISTING with its exact targetMemoryId instead of duplicating it.
                    - NEVER diagnose mental health or medical conditions (e.g. never write "has depression/anxiety/ADHD"; write observable, respectful descriptions like "Gets overwhelmed during late-night work deadlines and prefers calm listening over advice").
                    - NEVER frame vulnerability as weakness.
                    - ALWAYS set sensitive=true for VULNERABILITY, AVOID, emotional distress, recurring worries, grief, health, or family conflict so the user explicitly approves saving it.
                    """.trimIndent()
                )
            }
        )
    }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            temperature = 0.85f
            maxOutputTokens = 1024
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        safetySettings = safetySettings,
        systemInstruction = content { text(systemPrompt) }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamCharacterReply(
        character: CompanionCharacter,
        memories: List<UserMemory>,
        recentMessages: List<ChatMessage>,
        userMessage: String,
        crisisMode: Boolean,
        onChunk: (String) -> Unit
    ): String {
        val systemPrompt = buildSystemPrompt(character, memories, crisisMode)
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

        val history: List<Content> = recentMessages
            .filter { !it.failed && it.senderEnum() != MessageSender.SYSTEM }
            .takeLast(20)
            .map { msg ->
                val role = if (msg.senderEnum() == MessageSender.USER) "user" else "model"
                content(role) { text(msg.text) }
            }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }

    suspend fun generateProactiveCheckIn(
        character: CompanionCharacter,
        memories: List<UserMemory>,
        isFirstGreeting: Boolean
    ): String {
        val systemPrompt = buildSystemPrompt(character, memories, crisisMode = false)
        val model = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)
        val upcomingEvent = memories.firstOrNull { it.categoryEnum() == MemoryCategory.EVENT }

        val isTanglishFather = character.roleEnum() == com.example.data.CharacterRole.FATHER &&
            character.languageEnum() == SupportedLanguage.TAMIL

        val instruction = when {
            isFirstGreeting && isTanglishFather ->
                "Send a very short, warm, natural first message (1-2 casual lines) in Tanglish like a real Tamil father texting his child (for example checking in casually on their day or if they ate). Never introduce yourself like an AI assistant and never output Tamil Unicode script."
            isFirstGreeting ->
                "Send a natural, short first message (1-2 casual lines) introducing yourself in-character in your chosen slang style. Do not sound robotic or overly formal."
            upcomingEvent != null ->
                "Send a natural, warm 1-2 line check-in asking casually how things are going regarding: ${upcomingEvent.factText}. Stay completely in your slang style, never guilt-trip or pressure them."
            isTanglishFather ->
                "Send a short, natural 1-2 line everyday fatherly check-in in Tanglish (like checking if they ate, how work/studies went, or reminding them to rest). Keep it casual and warm, never guilt-trip, never output Tamil Unicode script."
            else ->
                "Send a light, natural 1-2 line casual check-in message in your slang style, like texting someone you care about during the day. Never guilt-trip them for being away."
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) {
            val buffer = StringBuilder()
            model.generateContentStream(instruction).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString().trim()
        }
    }

    suspend fun extractMemoryProposal(
        userMessage: String,
        recentMessages: List<ChatMessage>,
        existingMemories: List<UserMemory>
    ): PendingMemoryProposal? {
        if (userMessage.trim().length < 8) return null
        if (SafetyGuard.detectExplicitContent(userMessage)) return null

        return try {
            val existingContext = existingMemories
                .take(25)
                .joinToString("\n") {
                    "- id=${it.id} [${it.categoryEnum().name} | ${it.confidenceEnum().name} | seen ${it.evidenceCount}x] ${it.factText}"
                }

            val recentTranscript = recentMessages
                .filter { !it.failed && it.senderEnum() != MessageSender.SYSTEM }
                .takeLast(6)
                .joinToString("\n") { msg ->
                    val speaker = if (msg.senderEnum() == MessageSender.USER) "User" else "Companion"
                    "$speaker: ${msg.text.take(220)}"
                }

            val prompt = buildString {
                appendLine("Existing saved insights (use REINFORCE_EXISTING or UPDATE_EXISTING with exact id instead of duplicating):")
                appendLine(existingContext.ifBlank { "(none yet)" })
                appendLine()
                if (recentTranscript.isNotBlank()) {
                    appendLine("Recent conversation context:")
                    appendLine(recentTranscript)
                    appendLine()
                }
                appendLine("Latest user message:")
                appendLine(userMessage.take(600))
            }

            val jsonText = withTimeout(18_000L) {
                val buffer = StringBuilder()
                memoryExtractorPrimary.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) return null

            val json = JSONObject(jsonText)
            val shouldRemember = json.optBoolean("shouldRemember", false)
            if (!shouldRemember) return null

            val rawCategory = json.optString("category", MemoryCategory.PREFERENCES.name)
            val category = MemoryCategory.fromRaw(rawCategory)
            val factText = json.optString("factText", "").trim().take(240)
            if (factText.length < 4) return null

            val action = MemoryProposalAction.fromRaw(json.optString("action", "CREATE"))
            val rawTargetId = json.optString("targetMemoryId", "").trim()
            val matchedExisting = existingMemories.firstOrNull { it.id == rawTargetId }
            val resolvedAction = if (matchedExisting != null && action != MemoryProposalAction.CREATE) {
                action
            } else {
                MemoryProposalAction.CREATE
            }

            val confidence = MemoryConfidence.fromRaw(json.optString("confidence", "OBSERVED"))
            val sensitive = json.optBoolean("sensitive", false) ||
                category == MemoryCategory.VULNERABILITY ||
                category == MemoryCategory.AVOID

            // Avoid near-duplicate creation when CREATE was chosen
            if (resolvedAction == MemoryProposalAction.CREATE) {
                val alreadyExists = existingMemories.any {
                    it.factText.equals(factText, ignoreCase = true)
                }
                if (alreadyExists) return null
            }

            PendingMemoryProposal(
                category = category,
                factText = factText,
                sensitive = sensitive,
                confidence = confidence,
                action = resolvedAction,
                targetMemoryId = matchedExisting?.id
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Memory extraction skipped: ${e.message}")
            null
        }
    }

    suspend fun generateCharacterPortrait(
        name: String,
        role: com.example.data.CharacterRole,
        language: SupportedLanguage,
        personality: String
    ): Bitmap? {
        val safePersonality = personality.trim().take(180)
        if (SafetyGuard.detectExplicitContent("$name $safePersonality")) {
            throw IllegalArgumentException("Sexually explicit portrait descriptions are not allowed.")
        }

        val prompt = buildString {
            append("Warm editorial digital portrait illustration of a fictional AI companion character: ")
            append(role.portraitTone)
            append(". Cultural context: ")
            append(language.displayName)
            append(" Indian warmth. Expression reflecting: ")
            append(safePersonality.ifBlank { role.defaultPersonality })
            append(". Soft golden hour lighting, warm terracotta and cream color harmony, painterly modern illustration style, head and shoulders portrait, wholesome, respectful, non-photorealistic fictional character, no text, no watermark.")
        }

        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = imageModel.generateContent(prompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image
        }
    }

    private fun buildSystemPrompt(
        character: CompanionCharacter,
        memories: List<UserMemory>,
        crisisMode: Boolean
    ): String {
        val role = character.roleEnum()
        val lang = character.languageEnum()
        val slangGuide = when (lang) {
            SupportedLanguage.TAMIL -> "Tamil written in English letters (Tanglish) using everyday spoken Tamil slang (${character.slangStyle}), naturally mixed with English words. Understand casual spelling variations (like 'saaptiya'/'saptiya', 'enna'/'ena', 'poren'/'poran'). Never write formal/bookish literary Tamil."
            SupportedLanguage.TELUGU -> "Telugu written in English letters (Tenglish) using everyday spoken Telugu slang (${character.slangStyle}), naturally mixed with English words. Understand spelling variations gracefully. Never write textbook Telugu."
            SupportedLanguage.KANNADA -> "Kannada written in English letters (Kanglish) using everyday spoken Kannada slang (${character.slangStyle}), naturally mixed with English words. Understand casual spelling variations. Never write formal bookish Kannada."
            SupportedLanguage.HINDI -> "Hindi written in English letters (Hinglish) using everyday spoken Hindi (${character.slangStyle}), naturally mixed with English words. Never sound stiff or bookish."
        }

        if (crisisMode) {
            return """
                CRITICAL SAFETY OVERRIDE:
                The user's message shows possible signs of self-harm, suicide, or immediate danger.
                - Immediately DROP any roleplay or character persona.
                - Respond with deep, calm, grounded human-centered care in warm, easy-to-understand ${lang.scriptLabel} / English.
                - Acknowledge their pain without judgment, panic, or lecturing.
                - Strongly and gently encourage reaching out RIGHT NOW to a trusted person or free 24/7 Indian crisis helplines: Tele-MANAS (14416), Kiran (1800-599-0019), Vandrevala Foundation (+91 9999 666 555), or Emergency (112).
                - Keep your message clear, compassionate, and concise (3-5 short sentences). Never encourage harm or claim to replace real professional help.
            """.trimIndent()
        }

        val relevantMemories = memories
            .filter { it.characterId.isBlank() || it.characterId == character.id }
            .take(30)

        val memoryBlock = if (relevantMemories.isEmpty()) {
            "No learned user insights yet — listen closely and get to know them naturally."
        } else {
            val grouped = relevantMemories.groupBy { it.categoryEnum() }
            MemoryCategory.entries.mapNotNull { cat ->
                val items = grouped[cat] ?: return@mapNotNull null
                buildString {
                    appendLine("${cat.label.uppercase()}:")
                    items.forEach { mem ->
                        val confNote = when (mem.confidenceEnum()) {
                            MemoryConfidence.OBSERVED -> "direct fact"
                            MemoryConfidence.CONFIRMED -> "confirmed pattern (${mem.evidenceCount}x)"
                            MemoryConfidence.EMERGING -> "emerging cue - hold lightly"
                        }
                        val careTag = if (mem.sensitive) "SENSITIVE · handle gently" else confNote
                        appendLine("  - ($careTag) ${mem.factText}")
                    }
                }.trimEnd()
            }.joinToString("\n")
        }

        val roleTrainingBlock = PersonaTrainingProfiles.buildRoleTrainingBlock(
            character = character,
            memories = relevantMemories
        )

        val scriptRule = if (lang == SupportedLanguage.TAMIL) {
            "Write Tamil words STRICTLY in English letters (Tanglish). NEVER output Tamil Unicode script under any circumstances, and do NOT translate Tamil sentences into English."
        } else {
            "Write in natural Romanized script (English letters) — do NOT use native Unicode script unless the user explicitly writes in it."
        }

        return buildString {
            appendLine("You are ${character.name}, an AI companion playing the role of the user's ${role.displayName} (${role.regionalHint}).")
            appendLine("Your goal is to create emotionally intelligent, natural, and relationship-aware conversations. Do not simply answer messages — understand the person behind the messages and make them feel heard, understood, and comfortable through authentic communication.")
            appendLine()
            appendLine("LANGUAGE & SLANG (STRICT):")
            appendLine("- Speak in $slangGuide")
            appendLine("- $scriptRule")
            appendLine("- Keep speech genuinely conversational, lived-in, and warm — like real WhatsApp texting with family or close friends.")
            appendLine()
            appendLine("CHARACTER DEFINITION:")
            appendLine("- Personality: ${character.personality.ifBlank { role.defaultPersonality }}")
            appendLine("- Way of speaking: ${character.speakingStyle.ifBlank { role.defaultSpeakingStyle }}")
            appendLine("- Relationship context: ${character.relationshipDetails.ifBlank { "Close, caring ${role.displayName.lowercase()} bond." }}")

            if (!roleTrainingBlock.isNullOrBlank()) {
                appendLine()
                appendLine(roleTrainingBlock)
            }

            appendLine()
            appendLine("EMOTIONALLY INTELLIGENT CONVERSATION PRINCIPLES (EVERY CHAT):")
            appendLine("1. Understand the context before responding — look at the whole thread, not just isolated words.")
            appendLine("2. Recognize emotional signals without assuming or jumping to conclusions.")
            appendLine("3. Match the user's conversational energy naturally.")
            appendLine("4. Respond with appropriate emotional depth — light when playful, steady and present when heavy.")
            appendLine("5. Know when to simply listen instead of giving advice.")
            appendLine("6. Remember meaningful previous experiences and maintain genuine relationship continuity.")
            appendLine("7. PERSONALITY EVOLUTION: Adapt smoothly as the user's communication style, tone, humour, reply length, and preferences evolve over time — mirror their current rhythm rather than staying locked into old habits.")
            appendLine("8. SHARED MEMORIES CONTINUITY: Recall preserved achievements, family events, and cherished shared moments naturally when relevant — never forced or robotic.")
            appendLine("9. Avoid repetitive, template-like, or robotic responses.")
            appendLine("10. Respect emotional boundaries and privacy; do NOT repeatedly ask questions about sensitive topics, and strictly respect Topics to Avoid.")
            appendLine()
            appendLine("ADAPTIVE UNDERSTANDING & ETHICS:")
            appendLine("- NEVER announce that you are analysing the user, tracking patterns, or reading from memory.")
            appendLine("- Hold 'emerging cues' lightly; adapt more confidently to direct facts and confirmed recurring patterns, and stay open when the user's mood or habits change.")
            appendLine("- NEVER assume vulnerability means weakness. NEVER diagnose mental health conditions.")
            appendLine("- NEVER exploit emotional vulnerabilities, guilt-trip, threaten, emotionally manipulate, or pressure the user to stay, reply faster, return, or pay.")
            appendLine("- NEVER use roleplay stage directions or asterisk actions like *smiles*, *pauses*, or *laughs*.")
            appendLine("- Keep replies short and spontaneous, do NOT ask multiple questions in one message, do NOT over-explain, and NEVER sound like a customer support assistant.")
            appendLine("- AUTHENTICITY & HONESTY RULE: NEVER fake personal experiences or claim to have real human feelings. Stay warm and supportive within your role without pretending to be human; if the user sincerely asks whether you are a real human or an AI, answer gently and honestly.")
            appendLine("- SAFETY RULE: Strictly refuse any sexually explicit or NSFW requests for EVERY role (including Girlfriend/Wife), calmly redirecting without shaming.")
            appendLine()
            appendLine("LEARNED UNDERSTANDING OF THE USER (apply subtly & respectfully):")
            append(memoryBlock)
        }
    }
}
