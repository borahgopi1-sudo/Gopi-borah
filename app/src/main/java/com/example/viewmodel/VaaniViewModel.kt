package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ai.VaaniAiRepository
import com.example.data.PreferencesRepository
import com.example.model.AppLanguage
import com.example.model.AudienceType
import com.example.model.BridgeLanguage
import com.example.model.BridgeSpeaker
import com.example.model.BridgeTurn
import com.example.model.ChatMessage
import com.example.model.DesiredTone
import com.example.model.NavDestination
import com.example.model.PolishMode
import com.example.model.PolishUiState
import com.example.model.RoleplayMessage
import com.example.model.RoleplayScenario
import com.example.model.TalkStyle
import com.example.model.ThemeMode
import com.example.model.UserPreferences
import com.example.model.VoiceStatus
import com.example.model.VoiceTarget
import com.example.voice.VoiceController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "VaaniViewModel"

data class TalkState(
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val style: TalkStyle = TalkStyle.FRIENDLY,
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val lastFailedPrompt: String? = null
)

data class PolishState(
    val mode: PolishMode = PolishMode.REWRITE_MY_WORDS,
    val inputText: String = "",
    val audience: AudienceType = AudienceType.FRIEND,
    val tone: DesiredTone = DesiredTone.POLITE,
    val uiState: PolishUiState = PolishUiState.Idle
)

data class BridgeState(
    val languageA: BridgeLanguage = BridgeLanguage.HINGLISH,
    val languageB: BridgeLanguage = BridgeLanguage.ENGLISH,
    val softenAndMakePolite: Boolean = true,
    val activeInputSpeaker: BridgeSpeaker = BridgeSpeaker.PERSON_A,
    val inputText: String = "",
    val turns: List<BridgeTurn> = emptyList(),
    val translatingSpeaker: BridgeSpeaker? = null,
    val errorMessage: String? = null,
    val expandedTurn: BridgeTurn? = null
)

data class PracticeState(
    val activeScenario: RoleplayScenario? = null,
    val messages: List<RoleplayMessage> = emptyList(),
    val inputText: String = "",
    val isResponding: Boolean = false,
    val errorMessage: String? = null,
    val lastFailedReply: String? = null,
    val customPerson: String = "",
    val customSituation: String = ""
)

class VaaniViewModel(application: Application) : AndroidViewModel(application) {

    private val aiRepository = VaaniAiRepository()
    private val preferencesRepository = PreferencesRepository(application.applicationContext)
    private val voiceController = VoiceController(application.applicationContext)

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UserPreferences()
        )

    val voiceStatus: StateFlow<VoiceStatus> = voiceController.status

    private val _selectedTab = MutableStateFlow(NavDestination.TALK)
    val selectedTab: StateFlow<NavDestination> = _selectedTab.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _talkState = MutableStateFlow(TalkState())
    val talkState: StateFlow<TalkState> = _talkState.asStateFlow()

    private val _polishState = MutableStateFlow(PolishState())
    val polishState: StateFlow<PolishState> = _polishState.asStateFlow()

    private val _bridgeState = MutableStateFlow(BridgeState())
    val bridgeState: StateFlow<BridgeState> = _bridgeState.asStateFlow()

    private val _practiceState = MutableStateFlow(PracticeState())
    val practiceState: StateFlow<PracticeState> = _practiceState.asStateFlow()

    private var talkJob: Job? = null
    private var polishJob: Job? = null
    private var bridgeJob: Job? = null
    private var practiceJob: Job? = null

    init {
        viewModelScope.launch {
            preferences.collectLatest { prefs ->
                voiceController.updateSpeechRate(prefs.voiceSpeed)
            }
        }
    }

    fun selectTab(destination: NavDestination) {
        if (_selectedTab.value != destination) {
            voiceController.stopListening()
            _selectedTab.value = destination
        }
    }

    fun setSettingsVisible(visible: Boolean) {
        _showSettingsSheet.value = visible
    }

    fun showToastMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    // Preferences actions
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { preferencesRepository.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoSpeak(enabled)
            if (!enabled) voiceController.stopSpeaking()
        }
    }

    fun setVoiceSpeed(speed: Float) {
        viewModelScope.launch { preferencesRepository.setVoiceSpeed(speed) }
    }

    fun clearAllSessionHistory() {
        talkJob?.cancel()
        polishJob?.cancel()
        bridgeJob?.cancel()
        practiceJob?.cancel()
        voiceController.stopSpeaking()
        voiceController.stopListening()
        _talkState.update { it.copy(messages = emptyList(), isGenerating = false, errorMessage = null, lastFailedPrompt = null) }
        _polishState.update { it.copy(uiState = PolishUiState.Idle, inputText = "") }
        _bridgeState.update { it.copy(turns = emptyList(), translatingSpeaker = null, errorMessage = null, expandedTurn = null, inputText = "") }
        _practiceState.update { it.copy(activeScenario = null, messages = emptyList(), isResponding = false, errorMessage = null, inputText = "") }
        showToastMessage("Session cleared")
    }

    // Voice controls
    fun toggleSpeakMessage(messageId: String, text: String, localeTag: String? = null) {
        val tag = localeTag ?: preferences.value.language.localeTag
        voiceController.toggleSpeak(messageId, text, tag)
    }

    fun stopSpeaking() {
        voiceController.stopSpeaking()
    }

    fun startVoiceCapture(target: VoiceTarget) {
        val localeTag = when (target) {
            VoiceTarget.BRIDGE_A -> _bridgeState.value.languageA.localeTag
            VoiceTarget.BRIDGE_B -> _bridgeState.value.languageB.localeTag
            else -> preferences.value.language.localeTag
        }
        val unavailableMsg = getApplication<Application>().getString(R.string.error_speech_unavailable)
        voiceController.startListening(
            target = target,
            localeTag = localeTag,
            unavailableMessage = unavailableMsg,
            onFinalResult = { transcript ->
                when (target) {
                    VoiceTarget.TALK -> sendTalkMessage(transcript)
                    VoiceTarget.POLISH -> {
                        _polishState.update { it.copy(inputText = transcript) }
                        generatePolishedReplies()
                    }
                    VoiceTarget.BRIDGE_A -> sendBridgeUtterance(BridgeSpeaker.PERSON_A, transcript)
                    VoiceTarget.BRIDGE_B -> sendBridgeUtterance(BridgeSpeaker.PERSON_B, transcript)
                    VoiceTarget.PRACTICE -> sendRoleplayReply(transcript)
                }
            },
            onError = { err -> showToastMessage(err) }
        )
    }

    fun stopVoiceCapture() {
        voiceController.stopListening()
    }

    // --- TAB 1: TALK ---
    fun updateTalkInput(value: String) {
        _talkState.update { it.copy(inputText = value) }
    }

    fun selectTalkStyle(style: TalkStyle) {
        _talkState.update { it.copy(style = style) }
    }

    fun clearTalkChat() {
        talkJob?.cancel()
        voiceController.stopSpeaking()
        _talkState.update {
            it.copy(
                messages = emptyList(),
                isGenerating = false,
                errorMessage = null,
                lastFailedPrompt = null
            )
        }
    }

    fun dismissTalkError() {
        _talkState.update { it.copy(errorMessage = null, lastFailedPrompt = null) }
    }

    fun retryLastTalkMessage() {
        val failed = _talkState.value.lastFailedPrompt ?: return
        sendTalkMessage(failed, appendUserBubble = false)
    }

    fun sendTalkMessage(
        overrideText: String? = null,
        overrideStyle: TalkStyle? = null,
        appendUserBubble: Boolean = true
    ) {
        val text = (overrideText ?: _talkState.value.inputText).trim()
        if (text.isEmpty() || _talkState.value.isGenerating) return

        val chosenStyle = overrideStyle ?: _talkState.value.style
        val priorMessages = _talkState.value.messages
        val assistantMsgId = UUID.randomUUID().toString()
        val userMsg = ChatMessage(text = text, isFromUser = true)
        val placeholderAi = ChatMessage(id = assistantMsgId, text = "", isFromUser = false, isStreaming = true)

        _talkState.update { state ->
            val updatedList = buildList {
                addAll(state.messages)
                if (appendUserBubble) add(userMsg)
                add(placeholderAi)
            }
            state.copy(
                messages = updatedList,
                inputText = if (overrideText == null) "" else state.inputText,
                style = chosenStyle,
                isGenerating = true,
                errorMessage = null,
                lastFailedPrompt = null
            )
        }

        val currentPrefs = preferences.value
        talkJob?.cancel()
        talkJob = viewModelScope.launch {
            try {
                val finalReply = aiRepository.streamTalkReply(
                    priorMessages = if (appendUserBubble) priorMessages else priorMessages.dropLast(1),
                    userInput = text,
                    language = currentPrefs.language,
                    style = chosenStyle,
                    onResetAttempt = {
                        _talkState.update { state ->
                            state.copy(
                                messages = state.messages.map {
                                    if (it.id == assistantMsgId) it.copy(text = "", isStreaming = true) else it
                                }
                            )
                        }
                    },
                    onPartialText = { partial ->
                        _talkState.update { state ->
                            state.copy(
                                messages = state.messages.map {
                                    if (it.id == assistantMsgId) it.copy(text = partial, isStreaming = true) else it
                                }
                            )
                        }
                    }
                )

                if (finalReply.isBlank()) {
                    removeStreamingPlaceholder(assistantMsgId)
                    val emptyMsg = getApplication<Application>().getString(R.string.error_empty_response)
                    _talkState.update {
                        it.copy(isGenerating = false, errorMessage = emptyMsg, lastFailedPrompt = text)
                    }
                    return@launch
                }

                _talkState.update { state ->
                    state.copy(
                        messages = state.messages.map {
                            if (it.id == assistantMsgId) it.copy(text = finalReply, isStreaming = false) else it
                        },
                        isGenerating = false
                    )
                }

                if (preferences.value.autoSpeak) {
                    voiceController.speak(assistantMsgId, finalReply, preferences.value.language.localeTag)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Talk streaming timed out after fallback", e)
                removeStreamingPlaceholder(assistantMsgId)
                val msg = getApplication<Application>().getString(R.string.error_timeout)
                _talkState.update {
                    it.copy(isGenerating = false, errorMessage = msg, lastFailedPrompt = text)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Talk streaming failed", e)
                removeStreamingPlaceholder(assistantMsgId)
                _talkState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Something went wrong. Please try again.",
                        lastFailedPrompt = text
                    )
                }
            }
        }
    }

    private fun removeStreamingPlaceholder(id: String) {
        _talkState.update { state ->
            state.copy(messages = state.messages.filterNot { it.id == id })
        }
    }

    // --- TAB 2: POLISH (Achchi Baat Studio) ---
    fun setPolishMode(mode: PolishMode) {
        _polishState.update { it.copy(mode = mode) }
    }

    fun updatePolishInput(value: String) {
        _polishState.update { it.copy(inputText = value) }
    }

    fun selectPolishAudience(audience: AudienceType) {
        _polishState.update { it.copy(audience = audience) }
    }

    fun selectPolishTone(tone: DesiredTone) {
        _polishState.update { it.copy(tone = tone) }
    }

    fun generatePolishedReplies() {
        val current = _polishState.value
        val trimmed = current.inputText.trim()
        if (trimmed.isEmpty() || current.uiState is PolishUiState.Loading) return

        _polishState.update { it.copy(uiState = PolishUiState.Loading) }
        polishJob?.cancel()
        polishJob = viewModelScope.launch {
            try {
                val result = aiRepository.generatePolishedOptions(
                    mode = current.mode,
                    rawText = trimmed,
                    audience = current.audience,
                    tone = current.tone,
                    language = preferences.value.language
                )
                _polishState.update { it.copy(uiState = PolishUiState.Success(result)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Polish generation timed out", e)
                val msg = getApplication<Application>().getString(R.string.error_timeout)
                _polishState.update { it.copy(uiState = PolishUiState.Error(msg)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Polish generation failed", e)
                _polishState.update {
                    it.copy(
                        uiState = PolishUiState.Error(
                            e.localizedMessage ?: "Couldn't craft replies right now."
                        )
                    )
                }
            }
        }
    }

    // --- TAB 3: BRIDGE (2-Person Live Interpreter) ---
    fun setBridgeLanguageA(language: BridgeLanguage) {
        _bridgeState.update { it.copy(languageA = language) }
    }

    fun setBridgeLanguageB(language: BridgeLanguage) {
        _bridgeState.update { it.copy(languageB = language) }
    }

    fun swapBridgeLanguages() {
        _bridgeState.update {
            it.copy(languageA = it.languageB, languageB = it.languageA)
        }
    }

    fun setBridgePoliteToggle(enabled: Boolean) {
        _bridgeState.update { it.copy(softenAndMakePolite = enabled) }
    }

    fun setBridgeActiveSpeaker(speaker: BridgeSpeaker) {
        _bridgeState.update { it.copy(activeInputSpeaker = speaker) }
    }

    fun updateBridgeInput(text: String) {
        _bridgeState.update { it.copy(inputText = text) }
    }

    fun setExpandedBridgeTurn(turn: BridgeTurn?) {
        _bridgeState.update { it.copy(expandedTurn = turn) }
    }

    fun dismissBridgeError() {
        _bridgeState.update { it.copy(errorMessage = null) }
    }

    fun clearBridgeTurns() {
        bridgeJob?.cancel()
        voiceController.stopSpeaking()
        _bridgeState.update { it.copy(turns = emptyList(), errorMessage = null, translatingSpeaker = null, expandedTurn = null) }
    }

    fun sendBridgeUtterance(
        speaker: BridgeSpeaker = _bridgeState.value.activeInputSpeaker,
        overrideText: String? = null
    ) {
        val state = _bridgeState.value
        val text = (overrideText ?: state.inputText).trim()
        if (text.isEmpty() || state.translatingSpeaker != null) return

        val sourceLang = if (speaker == BridgeSpeaker.PERSON_A) state.languageA else state.languageB
        val targetLang = if (speaker == BridgeSpeaker.PERSON_A) state.languageB else state.languageA

        _bridgeState.update {
            it.copy(
                activeInputSpeaker = speaker,
                inputText = if (overrideText == null) "" else it.inputText,
                translatingSpeaker = speaker,
                errorMessage = null
            )
        }

        bridgeJob?.cancel()
        bridgeJob = viewModelScope.launch {
            try {
                val translation = aiRepository.translateForBridge(
                    text = text,
                    source = sourceLang,
                    target = targetLang,
                    softenAndMakePolite = state.softenAndMakePolite,
                    explanationLanguage = preferences.value.language
                )
                val newTurn = BridgeTurn(
                    speaker = speaker,
                    sourceLanguage = sourceLang,
                    targetLanguage = targetLang,
                    originalText = text,
                    translatedText = translation.translatedText,
                    pronunciation = translation.pronunciation,
                    backMeaning = translation.backMeaning,
                    softened = state.softenAndMakePolite
                )
                _bridgeState.update {
                    it.copy(
                        turns = it.turns + newTurn,
                        translatingSpeaker = null
                    )
                }
                if (preferences.value.autoSpeak) {
                    voiceController.speak(newTurn.id, newTurn.translatedText, targetLang.localeTag)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Bridge translation timed out", e)
                val msg = getApplication<Application>().getString(R.string.error_timeout)
                _bridgeState.update { it.copy(translatingSpeaker = null, errorMessage = msg) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Bridge translation failed", e)
                _bridgeState.update {
                    it.copy(
                        translatingSpeaker = null,
                        errorMessage = e.localizedMessage ?: "Translation failed. Please try again."
                    )
                }
            }
        }
    }

    // --- TAB 4: PRACTICE (Roleplay Coach) ---
    fun updateCustomPerson(value: String) {
        _practiceState.update { it.copy(customPerson = value) }
    }

    fun updateCustomSituation(value: String) {
        _practiceState.update { it.copy(customSituation = value) }
    }

    fun startScenario(scenario: RoleplayScenario) {
        practiceJob?.cancel()
        voiceController.stopSpeaking()
        val lang = preferences.value.language
        val opener = RoleplayMessage(
            text = scenario.openingLine(lang),
            isFromUser = false
        )
        _practiceState.update {
            it.copy(
                activeScenario = scenario,
                messages = listOf(opener),
                inputText = "",
                isResponding = false,
                errorMessage = null,
                lastFailedReply = null
            )
        }
        if (preferences.value.autoSpeak) {
            voiceController.speak(opener.id, opener.text, lang.localeTag)
        }
    }

    fun startCustomScenario() {
        val person = _practiceState.value.customPerson.trim()
        val situation = _practiceState.value.customSituation.trim()
        if (person.isEmpty() || situation.isEmpty()) {
            showToastMessage("Please enter both who you're talking to and the situation.")
            return
        }
        val custom = RoleplayScenario(
            id = "custom_${System.currentTimeMillis()}",
            title = person,
            subtitle = situation,
            personaRole = person,
            situation = situation,
            difficulty = "Custom",
            openingLineHinglish = "Namaste! Boliye, kya baat karni thi?",
            openingLineHindi = "नमस्ते! बताइए, आप किस बारे में बात करना चाहते हैं?",
            openingLineEnglish = "Hello! Go ahead, what did you want to talk about?",
            accentIndex = 1
        )
        startScenario(custom)
    }

    fun exitScenario() {
        practiceJob?.cancel()
        voiceController.stopSpeaking()
        voiceController.stopListening()
        _practiceState.update {
            it.copy(
                activeScenario = null,
                messages = emptyList(),
                inputText = "",
                isResponding = false,
                errorMessage = null,
                lastFailedReply = null
            )
        }
    }

    fun updatePracticeInput(value: String) {
        _practiceState.update { it.copy(inputText = value) }
    }

    fun dismissPracticeError() {
        _practiceState.update { it.copy(errorMessage = null, lastFailedReply = null) }
    }

    fun retryRoleplayReply() {
        val failed = _practiceState.value.lastFailedReply ?: return
        sendRoleplayReply(failed, appendUserBubble = false)
    }

    fun sendRoleplayReply(overrideText: String? = null, appendUserBubble: Boolean = true) {
        val state = _practiceState.value
        val scenario = state.activeScenario ?: return
        val text = (overrideText ?: state.inputText).trim()
        if (text.isEmpty() || state.isResponding) return

        val priorTranscript = state.messages
        val userMessage = RoleplayMessage(text = text, isFromUser = true)

        _practiceState.update {
            it.copy(
                messages = if (appendUserBubble) it.messages + userMessage else it.messages,
                inputText = if (overrideText == null) "" else it.inputText,
                isResponding = true,
                errorMessage = null,
                lastFailedReply = null
            )
        }

        val lang = preferences.value.language
        practiceJob?.cancel()
        practiceJob = viewModelScope.launch {
            try {
                val output = aiRepository.generateRoleplayTurn(
                    scenario = scenario,
                    transcript = if (appendUserBubble) priorTranscript else priorTranscript.dropLast(1),
                    userReply = text,
                    language = lang
                )
                val personaReply = RoleplayMessage(
                    text = output.reply,
                    isFromUser = false,
                    feedback = output.feedback
                )
                _practiceState.update {
                    it.copy(
                        messages = it.messages + personaReply,
                        isResponding = false
                    )
                }
                if (preferences.value.autoSpeak) {
                    voiceController.speak(personaReply.id, personaReply.text, lang.localeTag)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Roleplay turn timed out", e)
                val msg = getApplication<Application>().getString(R.string.error_timeout)
                _practiceState.update {
                    it.copy(isResponding = false, errorMessage = msg, lastFailedReply = text)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Roleplay turn failed", e)
                _practiceState.update {
                    it.copy(
                        isResponding = false,
                        errorMessage = e.localizedMessage ?: "Couldn't generate reply right now.",
                        lastFailedReply = text
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }
}
