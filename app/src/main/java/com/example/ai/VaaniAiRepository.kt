package com.example.ai

import android.util.Log
import com.example.model.AppLanguage
import com.example.model.AudienceType
import com.example.model.BridgeLanguage
import com.example.model.ChatMessage
import com.example.model.DesiredTone
import com.example.model.PolishMode
import com.example.model.PolishResult
import com.example.model.PolishedOption
import com.example.model.RoleplayFeedback
import com.example.model.RoleplayMessage
import com.example.model.RoleplayScenario
import com.example.model.TalkStyle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "VaaniAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

data class BridgeTranslation(
    val translatedText: String,
    val pronunciation: String,
    val backMeaning: String
)

data class RoleplayTurnOutput(
    val reply: String,
    val feedback: RoleplayFeedback
)

class VaaniAiRepository {

    private val chatSystemInstruction = content {
        text(
            """
            You are Vaani AI, a futuristic, warm, emotionally intelligent Android communication assistant.
            Your core superpower is helping people talk nicely, politely, clearly, and confidently with other people — friends, family, elders, bosses, partners, clients, or strangers.
            Be genuinely supportive, concise, practical, and natural (never stiff, robotic, or preachy).
            When the user asks what to say to someone, give clear ready-to-say sentences in quotes plus a brief, encouraging human tip when helpful.
            Avoid heavy markdown tables or raw HTML. Keep formatting clean and easy to read or listen to aloud.
            """.trimIndent()
        )
    }

    private fun buildChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = chatSystemInstruction,
            generationConfig = generationConfig {
                temperature = 0.75f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        buildChatModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        buildChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val polishSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "options" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "label" to Schema.string(description = "Short 2-3 word style label, e.g. Warm & Heartfelt, Balanced & Natural, Short & Crisp"),
                            "message" to Schema.string(description = "Ready-to-send message or spoken line"),
                            "warmthScore" to Schema.integer(description = "Politeness and empathy warmth score from 60 to 100"),
                            "whyItWorks" to Schema.string(description = "One concise sentence explaining why the other person will receive this well")
                        )
                    ),
                    description = "Exactly 3 distinct, natural phrasing options"
                ),
                "coachingTip" to Schema.string(description = "One short actionable voice tone or delivery tip when saying this to the other person")
            )
        )
    }

    private fun buildPolishModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = polishSchema
                maxOutputTokens = 4096
                temperature = 0.7f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryPolishModel by lazy {
        buildPolishModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackPolishModel by lazy {
        buildPolishModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val bridgeSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "translatedText" to Schema.string(description = "Natural, fluent, culturally respectful translation in the target language"),
                "pronunciation" to Schema.string(description = "Simple Romanized phonetic pronunciation guide so someone can read it aloud"),
                "backMeaning" to Schema.string(description = "Brief note confirming the exact polite meaning and tone conveyed")
            )
        )
    }

    private fun buildBridgeModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = bridgeSchema
                maxOutputTokens = 4096
                temperature = 0.4f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryBridgeModel by lazy {
        buildBridgeModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackBridgeModel by lazy {
        buildBridgeModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val roleplaySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "reply" to Schema.string(description = "Realistic, human in-character response from the other person, 1 to 3 sentences"),
                "mood" to Schema.string(description = "Short 1-2 word current mood of the other person, e.g. Warm, Curious, Softening, Pleased, Cautious"),
                "politenessScore" to Schema.integer(description = "How polite and respectful the user's message felt, 0 to 100"),
                "clarityScore" to Schema.integer(description = "How clear and confident the user's message felt, 0 to 100"),
                "instantTip" to Schema.string(description = "One encouraging, specific communication coaching note on what worked or can improve"),
                "betterWayToSay" to Schema.string(description = "An even smoother, warmer, more natural way the user could have phrased their message")
            )
        )
    }

    private fun buildRoleplayModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = roleplaySchema
                maxOutputTokens = 4096
                temperature = 0.7f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryRoleplayModel by lazy {
        buildRoleplayModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackRoleplayModel by lazy {
        buildRoleplayModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient error; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamTalkReply(
        priorMessages: List<ChatMessage>,
        userInput: String,
        language: AppLanguage,
        style: TalkStyle,
        onResetAttempt: () -> Unit,
        onPartialText: (String) -> Unit
    ): String {
        val recentHistory = priorMessages
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .takeLast(14)
            .map { msg ->
                content(if (msg.isFromUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val styledPrompt = """
            [Language preference: Reply in ${language.promptInstruction}. Match the user's vibe if they switch scripts.]
            [Conversation style: ${style.guidance}.]
            User message: $userInput
        """.trimIndent()

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            onResetAttempt()
            val chat = model.startChat(history = recentHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(styledPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }

    suspend fun generatePolishedOptions(
        mode: PolishMode,
        rawText: String,
        audience: AudienceType,
        tone: DesiredTone,
        language: AppLanguage
    ): PolishResult {
        val taskInstruction = when (mode) {
            PolishMode.REWRITE_MY_WORDS ->
                "Rewrite the user's rough thought so they can say or send it nicely and effectively to the other person."
            PolishMode.REPLY_TO_THEM ->
                "Craft smart, thoughtful replies the user can send back in response to what the other person said."
        }

        val prompt = """
            You are an expert human-communication and empathy coach.
            Task: $taskInstruction
            Who the user is talking to: ${audience.label}
            Desired tone: ${tone.label}
            Output language for every message, label, whyItWorks, and coachingTip: ${language.promptInstruction}
            Input text: "$rawText"
            Provide exactly 3 clearly different options:
            1) Warmest / most polite version
            2) Natural & balanced everyday version
            3) Short, crisp, easy-to-send version
            Keep every message sounding authentic, culturally appropriate, and human (never overly dramatic or robotic).
        """.trimIndent()

        val jsonText = runWithFallback(primaryPolishModel, fallbackPolishModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString().trim()
        }

        require(jsonText.isNotBlank()) { "Empty response from model." }

        val root = JSONObject(jsonText)
        val optionsJson = root.getJSONArray("options")
        val options = buildList {
            for (i in 0 until optionsJson.length()) {
                val item = optionsJson.getJSONObject(i)
                add(
                    PolishedOption(
                        label = item.getString("label").trim(),
                        message = item.getString("message").trim(),
                        warmthScore = item.optInt("warmthScore", 88).coerceIn(0, 100),
                        whyItWorks = item.getString("whyItWorks").trim()
                    )
                )
            }
        }
        val tip = root.optString("coachingTip", "").trim()
        require(options.isNotEmpty()) { "No reply options returned." }
        return PolishResult(options = options, coachingTip = tip)
    }

    suspend fun translateForBridge(
        text: String,
        source: BridgeLanguage,
        target: BridgeLanguage,
        softenAndMakePolite: Boolean,
        explanationLanguage: AppLanguage
    ): BridgeTranslation {
        val politenessDirective = if (softenAndMakePolite) {
            "Also gently refine any blunt or harsh wording so it sounds respectful, warm, and considerate in the target culture while preserving the core meaning."
        } else {
            "Translate faithfully and naturally while keeping everyday conversational politeness."
        }

        val prompt = """
            You are a live face-to-face two-person conversation interpreter.
            Source language: ${source.promptName}
            Target language: ${target.promptName}
            $politenessDirective
            Write 'backMeaning' concisely in ${explanationLanguage.promptInstruction}.
            For 'pronunciation', give an easy Roman-letter phonetic guide so the speaker can pronounce 'translatedText' smoothly.
            Original utterance: "$text"
        """.trimIndent()

        val jsonText = runWithFallback(primaryBridgeModel, fallbackBridgeModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString().trim()
        }

        require(jsonText.isNotBlank()) { "Empty translation response." }

        val root = JSONObject(jsonText)
        return BridgeTranslation(
            translatedText = root.getString("translatedText").trim(),
            pronunciation = root.optString("pronunciation", "").trim(),
            backMeaning = root.optString("backMeaning", "").trim()
        )
    }

    suspend fun generateRoleplayTurn(
        scenario: RoleplayScenario,
        transcript: List<RoleplayMessage>,
        userReply: String,
        language: AppLanguage
    ): RoleplayTurnOutput {
        val formattedHistory = transcript.takeLast(10).joinToString("\n") { msg ->
            val who = if (msg.isFromUser) "User" else "OtherPerson"
            "$who: ${msg.text}"
        }

        val prompt = """
            You are simultaneously:
            1) Roleplaying realistically as: ${scenario.personaRole}
               Situation: ${scenario.situation}
            2) Acting as a gentle, encouraging communication coach evaluating ONLY the user's latest reply.

            Language for 'reply', 'instantTip', and 'betterWayToSay': ${language.promptInstruction}.
            Keep 'mood' to 1-2 clear words in English or simple Hinglish (e.g., Warm, Softening, Impressed, Curious, Thoughtful).

            Conversation so far:
            $formattedHistory
            User: $userReply

            Respond realistically in character so the conversation flows forward naturally.
            If the user spoke kindly and clearly, show the other person's mood warming up!
            If the user was blunt, hesitate realistically while giving a supportive, constructive 'instantTip' and 'betterWayToSay'.
        """.trimIndent()

        val jsonText = runWithFallback(primaryRoleplayModel, fallbackRoleplayModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString().trim()
        }

        require(jsonText.isNotBlank()) { "Empty roleplay response." }

        val root = JSONObject(jsonText)
        return RoleplayTurnOutput(
            reply = root.getString("reply").trim(),
            feedback = RoleplayFeedback(
                mood = root.optString("mood", "Listening").trim(),
                politenessScore = root.optInt("politenessScore", 80).coerceIn(0, 100),
                clarityScore = root.optInt("clarityScore", 80).coerceIn(0, 100),
                instantTip = root.optString("instantTip", "").trim(),
                betterWayToSay = root.optString("betterWayToSay", "").trim()
            )
        )
    }
}
