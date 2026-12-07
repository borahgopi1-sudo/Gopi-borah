package com.example.model

import java.util.UUID

enum class NavDestination(val route: String) {
    TALK("talk"),
    POLISH("polish"),
    BRIDGE("bridge"),
    PRACTICE("practice")
}

enum class AppLanguage(
    val displayLabel: String,
    val nativeBadge: String,
    val promptInstruction: String,
    val localeTag: String
) {
    HINGLISH(
        displayLabel = "Hinglish",
        nativeBadge = "HI+EN",
        promptInstruction = "natural, warm everyday Hinglish (Hindi written in clean Roman English letters mixed naturally with friendly English words, like modern Indians speak)",
        localeTag = "en-IN"
    ),
    HINDI(
        displayLabel = "हिन्दी (Hindi)",
        nativeBadge = "हिन्दी",
        promptInstruction = "warm, respectful, natural conversational Hindi in Devanagari script",
        localeTag = "hi-IN"
    ),
    ENGLISH(
        displayLabel = "English",
        nativeBadge = "EN",
        promptInstruction = "clear, warm, natural modern English",
        localeTag = "en-IN"
    )
}

enum class BridgeLanguage(
    val label: String,
    val shortCode: String,
    val promptName: String,
    val localeTag: String
) {
    HINGLISH("Hinglish", "HI-EN", "Hinglish (Roman Hindi)", "en-IN"),
    HINDI("हिन्दी (Hindi)", "HI", "Hindi (Devanagari)", "hi-IN"),
    ENGLISH("English", "EN", "English", "en-IN"),
    ASSAMESE("অসমীয়া (Assamese)", "AS", "Assamese", "as-IN"),
    BENGALI("বাংলা (Bengali)", "BN", "Bengali", "bn-IN"),
    MARATHI("मराठी (Marathi)", "MR", "Marathi", "mr-IN"),
    TAMIL("தமிழ் (Tamil)", "TA", "Tamil", "ta-IN"),
    TELUGU("తెలుగు (Telugu)", "TE", "Telugu", "te-IN"),
    GUJARATI("ગુજરાતી (Gujarati)", "GU", "Gujarati", "gu-IN"),
    PUNJABI("ਪੰਜਾਬੀ (Punjabi)", "PA", "Punjabi", "pa-IN"),
    URDU("اردو (Urdu)", "UR", "Urdu", "ur-IN"),
    SPANISH("Español", "ES", "Spanish", "es-ES"),
    ARABIC("العربية", "AR", "Arabic", "ar-SA")
}

enum class ThemeMode(val label: String) {
    DARK("Obsidian Dark"),
    LIGHT("Daylight"),
    SYSTEM("System")
}

enum class TalkStyle(val label: String, val guidance: String) {
    FRIENDLY("Friendly", "warm, approachable, empathetic, like a trusted best friend"),
    RESPECTFUL("Respectful", "polite, humble, using 'aap' / respectful phrasing suited for elders or seniors"),
    PROFESSIONAL("Office Pro", "crisp, composed, diplomatic, executive workplace tone"),
    CALM("De-escalate", "extra calm, soothing, non-defensive, diffusing anger or misunderstanding"),
    ROMANTIC("Warm & Sweet", "affectionate, caring, genuine, respectful romance")
}

enum class PolishMode {
    REWRITE_MY_WORDS,
    REPLY_TO_THEM
}

enum class AudienceType(val label: String) {
    FRIEND("Friend"),
    BOSS("Boss / Office"),
    FAMILY("Family / Elders"),
    PARTNER("Partner"),
    CUSTOMER("Client / Customer"),
    STRANGER("New Person")
}

enum class DesiredTone(val label: String) {
    POLITE("Polite & Warm"),
    CONFIDENT("Confident"),
    APOLOGETIC("Soft / Sorry"),
    PROFESSIONAL("Professional"),
    WITTY("Light & Charming"),
    FIRM_KIND("Firm but Kind")
}

data class UserPreferences(
    val language: AppLanguage = AppLanguage.HINGLISH,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val autoSpeak: Boolean = false,
    val voiceSpeed: Float = 1.0f
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isFromUser: Boolean,
    val isStreaming: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

data class StarterPrompt(
    val id: String,
    val title: String,
    val subtitle: String,
    val prompt: String,
    val style: TalkStyle
)

data class PolishedOption(
    val label: String,
    val message: String,
    val warmthScore: Int,
    val whyItWorks: String
)

data class PolishResult(
    val options: List<PolishedOption>,
    val coachingTip: String
)

sealed interface PolishUiState {
    data object Idle : PolishUiState
    data object Loading : PolishUiState
    data class Success(val result: PolishResult) : PolishUiState
    data class Error(val message: String) : PolishUiState
}

enum class BridgeSpeaker {
    PERSON_A,
    PERSON_B
}

data class BridgeTurn(
    val id: String = UUID.randomUUID().toString(),
    val speaker: BridgeSpeaker,
    val sourceLanguage: BridgeLanguage,
    val targetLanguage: BridgeLanguage,
    val originalText: String,
    val translatedText: String,
    val pronunciation: String,
    val backMeaning: String,
    val softened: Boolean
)

data class RoleplayScenario(
    val id: String,
    val title: String,
    val subtitle: String,
    val personaRole: String,
    val situation: String,
    val difficulty: String,
    val openingLineHinglish: String,
    val openingLineHindi: String,
    val openingLineEnglish: String,
    val accentIndex: Int
) {
    fun openingLine(language: AppLanguage): String = when (language) {
        AppLanguage.HINGLISH -> openingLineHinglish
        AppLanguage.HINDI -> openingLineHindi
        AppLanguage.ENGLISH -> openingLineEnglish
    }
}

data class RoleplayFeedback(
    val mood: String,
    val politenessScore: Int,
    val clarityScore: Int,
    val instantTip: String,
    val betterWayToSay: String
)

data class RoleplayMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isFromUser: Boolean,
    val feedback: RoleplayFeedback? = null
)

data class VoiceStatus(
    val isListening: Boolean = false,
    val activeTarget: VoiceTarget? = null,
    val partialText: String = "",
    val rmsNormalized: Float = 0f,
    val speakingMessageId: String? = null
)

enum class VoiceTarget {
    TALK,
    POLISH,
    BRIDGE_A,
    BRIDGE_B,
    PRACTICE
}
