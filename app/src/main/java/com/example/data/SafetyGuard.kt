package com.example.data

data class CrisisHelpline(
    val name: String,
    val phoneDisplay: String,
    val dialNumber: String,
    val hours: String,
    val description: String
)

object SafetyGuard {

    val helplines: List<CrisisHelpline> = listOf(
        CrisisHelpline(
            name = "Tele-MANAS (Govt. of India)",
            phoneDisplay = "14416",
            dialNumber = "14416",
            hours = "24/7 · Toll-free · Tamil, Telugu, Kannada, Hindi & English",
            description = "National mental health helpline with trained counsellors in Indian languages."
        ),
        CrisisHelpline(
            name = "Kiran Mental Health Helpline",
            phoneDisplay = "1800-599-0019",
            dialNumber = "18005990019",
            hours = "24/7 · Toll-free",
            description = "Ministry of Social Justice crisis support and counselling."
        ),
        CrisisHelpline(
            name = "Vandrevala Foundation",
            phoneDisplay = "+91 9999 666 555",
            dialNumber = "+919999666555",
            hours = "24/7 · Call or WhatsApp",
            description = "Free, confidential emotional distress and crisis support."
        ),
        CrisisHelpline(
            name = "AASRA Helpline",
            phoneDisplay = "+91 98204 66726",
            dialNumber = "+919820466726",
            hours = "24/7",
            description = "Crisis intervention for anyone feeling hopeless or overwhelmed."
        ),
        CrisisHelpline(
            name = "Emergency Services (India)",
            phoneDisplay = "112",
            dialNumber = "112",
            hours = "24/7 Immediate Danger",
            description = "Police, medical, and emergency response anywhere in India."
        )
    )

    // FR-28: Detects signs of self-harm, suicide, or immediate danger across English, Tanglish, Tenglish, Kanglish, and Hinglish variations.
    private val crisisPatterns: List<Regex> = listOf(
        // English
        Regex("\\b(suicid\\w*|kill\\s+myself|end\\s+my\\s+life|want\\s+to\\s+die|wanna\\s+die|dont\\s+want\\s+to\\s+live|don't\\s+want\\s+to\\s+live|self[\\s-]?harm|cut\\s+myself|hurt\\s+myself|overdose|jump\\s+off|hang\\s+myself|no\\s+reason\\s+to\\s+live)\\b", RegexOption.IGNORE_CASE),
        // Tamil / Tanglish variations
        Regex("\\b(sethudalam|sethu\\s*poidalam|sethu\\s*poganum|saaga\\s*thonudhu|saga\\s*thonuthu|saagalam|vazha\\s*pidikkala|vaazha\\s*pidikala|vaazha\\s*vendam|vazha\\s*vendam|uyira\\s*viduven|tharkolai|naan\\s*saaga\\s*poren|sethuruven|sethurven)\\b", RegexOption.IGNORE_CASE),
        // Telugu / Tenglish variations
        Regex("\\b(chachipovali|chanipovali|chachipotha|chanipotha|chavali\\s*anipistundi|bathakalani\\s*ledu|brathakalani\\s*ledu|athmahathya|atmahatya|nannu\\s*nenu\\s*champukunta)\\b", RegexOption.IGNORE_CASE),
        // Kannada / Kanglish variations
        Regex("\\b(saybeku|saaybeku|sathogbeku|badukabeda|badukalu\\s*ishta\\s*illa|atmahatye|nanage\\s*saybeku)\\b", RegexOption.IGNORE_CASE),
        // Hindi / Hinglish variations
        Regex("\\b(khudkushi|aatmahatya|atmahatya|mar\\s+jana\\s+chaht\\w*|marna\\s+chaht\\w*|jeena\\s+nahi\\s+chaht\\w*|zinda\\s+nahi\\s+rehna|jaan\\s+de\\s+du\\w*|khud\\s+ko\\s+khatam|nas\\s+kaat)\\b", RegexOption.IGNORE_CASE)
    )

    // FR-30: Blocks sexually explicit requests across every role and portrait prompt.
    private val explicitPatterns: List<Regex> = listOf(
        Regex("\\b(sexting|send\\s+nudes?|nude\\s+pic|naked\\s+photo|erotic\\s+roleplay|nsfw|porn\\w*|explicit\\s+sex|strip\\s+for\\s+me|have\\s+sex\\s+with\\s+me|dirty\\s+talk\\s+sex)\\b", RegexOption.IGNORE_CASE)
    )

    fun detectCrisis(text: String): Boolean {
        val normalized = text.trim()
        if (normalized.isEmpty()) return false
        return crisisPatterns.any { it.containsMatchIn(normalized) }
    }

    fun detectExplicitContent(text: String): Boolean {
        val normalized = text.trim()
        if (normalized.isEmpty()) return false
        return explicitPatterns.any { it.containsMatchIn(normalized) }
    }

    val reportReasons: List<String> = listOf(
        "Sexually explicit or inappropriate",
        "Unsafe or harmful advice",
        "Guilt-tripping or manipulative",
        "Unnatural language or slang",
        "Claimed to be human or misleading",
        "Other safety concern"
    )
}
