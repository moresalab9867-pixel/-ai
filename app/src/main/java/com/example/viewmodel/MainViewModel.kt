package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppConfig
import com.example.data.AppLanguages
import com.example.data.AppScreen
import com.example.data.BackgroundPreset
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.DarkModePreference
import com.example.data.FirestoreRepository
import com.example.data.PreferencesRepository
import com.example.data.ShamelaAiService
import com.example.data.SupportTicket
import com.example.data.ThemePreset
import com.example.data.TicketStatus
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.data.VisitorStats
import com.example.data.VoiceAssistantManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream

private const val TAG = "MainViewModel"

class MainViewModel(
    private val appContext: Context,
    private val repository: FirestoreRepository,
    private val preferencesRepository: PreferencesRepository,
    private val aiService: ShamelaAiService,
    val voiceManager: VoiceAssistantManager,
) : ViewModel() {

    val isAdmin: Boolean = repository.isCurrentUserAdmin()

    private val _currentScreen = MutableStateFlow(AppScreen.CHAT)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _pendingImageUri = MutableStateFlow<Uri?>(null)
    val pendingImageUri: StateFlow<Uri?> = _pendingImageUri.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _voiceCallTranscript = MutableStateFlow("")
    val voiceCallTranscript: StateFlow<String> = _voiceCallTranscript.asStateFlow()

    private val _voiceCallResponse = MutableStateFlow("")
    val voiceCallResponse: StateFlow<String> = _voiceCallResponse.asStateFlow()

    private val _voiceCallMuted = MutableStateFlow(false)
    val voiceCallMuted: StateFlow<Boolean> = _voiceCallMuted.asStateFlow()

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
        .catch { error ->
            unwrapAndLog(error, "appConfig")
            emit(AppConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppConfig())

    val visitorStats: StateFlow<VisitorStats> = repository.observeVisitorStats()
        .catch { error ->
            unwrapAndLog(error, "visitorStats")
            emit(VisitorStats())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), VisitorStats())

    val conversationsState: StateFlow<UiState<List<Conversation>>> = repository.observeConversations()
        .map<List<Conversation>, UiState<List<Conversation>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapOrRethrow(error)
            emit(UiState.Error(root.message ?: "Failed to load conversations."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @Suppress("OPT_IN_USAGE")
    val messagesState: StateFlow<UiState<List<ChatMessage>>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(convId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = unwrapOrRethrow(error)
                        emit(UiState.Error(root.message ?: "Failed to load messages."))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val myTicketsState: StateFlow<UiState<List<SupportTicket>>> = repository.observeMySupportTickets()
        .map<List<SupportTicket>, UiState<List<SupportTicket>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapOrRethrow(error)
            emit(UiState.Error(root.message ?: "Failed to load support tickets."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val allTicketsState: StateFlow<UiState<List<SupportTicket>>> = if (isAdmin) {
        repository.observeAllSupportTickets()
            .map<List<SupportTicket>, UiState<List<SupportTicket>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapOrRethrow(error)
                emit(UiState.Error(root.message ?: "Failed to load all tickets."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    } else {
        MutableStateFlow(UiState.Success(emptyList()))
    }

    private var generationJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(defaultLang = preferences.value.languageCode)
            repository.recordVisit()
        }
    }

    private fun unwrapOrRethrow(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    private fun unwrapAndLog(error: Throwable, tag: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Stream error in $tag: ${(firestoreError ?: error).message}")
    }

    fun navigateTo(screen: AppScreen) {
        if (screen != AppScreen.VOICE_CALL) {
            voiceManager.stopListening()
        }
        _currentScreen.value = screen
    }

    fun startNewChat() {
        stopGeneration()
        _activeConversationId.value = null
        _pendingImageUri.value = null
        _errorMessage.value = null
        _currentScreen.value = AppScreen.CHAT
    }

    fun selectConversation(conversationId: String) {
        stopGeneration()
        _activeConversationId.value = conversationId
        _errorMessage.value = null
        _currentScreen.value = AppScreen.CHAT
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            val result = repository.deleteConversation(conversationId)
            result.onSuccess {
                if (_activeConversationId.value == conversationId) {
                    _activeConversationId.value = null
                }
            }.onFailure {
                _errorMessage.value = it.localizedMessage ?: "Failed to delete conversation."
            }
        }
    }

    fun attachImage(uri: Uri?) {
        _pendingImageUri.value = uri
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
        _isGenerating.value = false
        _streamingReply.value = null
        voiceManager.stopSpeaking()
    }

    fun sendMessage(rawText: String, fromVoiceCall: Boolean = false) {
        val text = rawText.trim()
        val imageUri = _pendingImageUri.value
        if (text.isBlank() && imageUri == null) return
        if (_isGenerating.value) return

        val currentPrefs = preferences.value
        val currentConfig = appConfig.value
        val historySnapshot = (messagesState.value as? UiState.Success)?.data.orEmpty()

        _pendingImageUri.value = null
        _errorMessage.value = null
        _isGenerating.value = true
        _streamingReply.value = ""

        generationJob = viewModelScope.launch {
            try {
                // Ensure conversation exists
                val convId = _activeConversationId.value ?: run {
                    val title = text.ifBlank { "Image question" }.take(60)
                    val created = repository.createConversation(title, currentPrefs.languageCode)
                    val newId = created.getOrElse { throw it }
                    _activeConversationId.value = newId
                    newId
                }

                // Load bitmap safely scaled below 1024px to stay far under 20MB inline limit
                val bitmap = if (imageUri != null && !fromVoiceCall) {
                    withContext(Dispatchers.IO) { decodeSampledBitmap(appContext, imageUri, 1024) }
                } else {
                    null
                }

                val displayUserText = text.ifBlank { "Please analyze this Islamic image or text." }
                repository.addMessage(
                    conversationId = convId,
                    role = "user",
                    text = displayUserText,
                    attachedImage = bitmap != null,
                )

                val replyText = aiService.streamReply(
                    promptText = displayUserText,
                    imageBitmap = bitmap,
                    history = historySnapshot,
                    prefs = currentPrefs,
                    extraAdminPrompt = currentConfig.systemPromptExtra,
                    isVoiceCall = fromVoiceCall,
                    onChunk = { accumulated ->
                        _streamingReply.value = accumulated
                        if (fromVoiceCall) _voiceCallResponse.value = accumulated
                    },
                )

                if (replyText.isBlank()) {
                    _errorMessage.value = "The assistant returned an empty response. Please try again."
                } else {
                    val refs = aiService.extractReferences(replyText)
                    repository.addMessage(
                        conversationId = convId,
                        role = "assistant",
                        text = replyText,
                        references = refs,
                    )
                    if (fromVoiceCall && !_voiceCallMuted.value) {
                        voiceManager.speak(
                            text = replyText,
                            languageCode = currentPrefs.languageCode,
                            speechRate = currentPrefs.ttsRate,
                        )
                    } else if (!fromVoiceCall && currentPrefs.autoSpeakReplies) {
                        voiceManager.speak(
                            text = replyText,
                            languageCode = currentPrefs.languageCode,
                            speechRate = currentPrefs.ttsRate,
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _errorMessage.value = "Request timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to generate answer."
            } finally {
                _isGenerating.value = false
                _streamingReply.value = null
            }
        }
    }

    // --- Voice Call Controls ---
    fun toggleVoiceCallMute() {
        val next = !_voiceCallMuted.value
        _voiceCallMuted.value = next
        if (next) voiceManager.stopSpeaking()
    }

    fun startVoiceCallTurn() {
        _errorMessage.value = null
        voiceManager.startListening(
            languageCode = preferences.value.languageCode,
            onResult = { transcript ->
                _voiceCallTranscript.value = transcript
                sendMessage(transcript, fromVoiceCall = true)
            },
            onError = { err ->
                _errorMessage.value = err
            },
        )
    }

    fun speakMessage(text: String) {
        voiceManager.speak(
            text = text,
            languageCode = preferences.value.languageCode,
            speechRate = preferences.value.ttsRate,
        )
    }

    // --- Settings ---
    fun setLanguage(code: String) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(code)
            repository.updatePreferredLanguage(code)
        }
    }

    fun setDarkMode(mode: DarkModePreference) {
        viewModelScope.launch { preferencesRepository.setDarkMode(mode) }
    }

    fun setThemePreset(preset: ThemePreset?) {
        viewModelScope.launch { preferencesRepository.setThemePreset(preset) }
    }

    fun setBackgroundPreset(preset: BackgroundPreset?) {
        viewModelScope.launch { preferencesRepository.setBackgroundPreset(preset) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { preferencesRepository.setFontScale(scale) }
    }

    fun setTtsRate(rate: Float) {
        viewModelScope.launch { preferencesRepository.setTtsRate(rate) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoSpeak(enabled) }
    }

    fun setStrictIslamicScope(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setStrictIslamicScope(enabled) }
    }

    fun setDetailedCitations(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDetailedCitations(enabled) }
    }

    fun setConciseAnswers(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setConciseAnswers(enabled) }
    }

    // --- Support ---
    fun submitSupportTicket(subject: String, message: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val result = repository.submitSupportTicket(subject, message)
            result.onSuccess {
                _statusBanner.value = AppLanguages.strings(preferences.value.languageCode).supportSent
                onDone()
            }.onFailure {
                _errorMessage.value = it.localizedMessage ?: "Failed to send support ticket."
            }
        }
    }

    // --- Admin Panel ---
    fun saveAdminConfig(config: AppConfig) {
        viewModelScope.launch {
            val result = repository.saveAppConfig(config)
            result.onSuccess {
                _statusBanner.value = AppLanguages.strings(preferences.value.languageCode).adminSaved
            }.onFailure {
                _errorMessage.value = it.localizedMessage ?: "Failed to save admin config."
            }
        }
    }

    fun replyTicket(ticketId: String, reply: String, status: TicketStatus) {
        viewModelScope.launch {
            val result = repository.replySupportTicket(ticketId, reply, status)
            result.onSuccess {
                _statusBanner.value = AppLanguages.strings(preferences.value.languageCode).adminSaved
            }.onFailure {
                _errorMessage.value = it.localizedMessage ?: "Failed to update ticket."
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream: InputStream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var inSampleSize = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / inSampleSize > maxDim * 2) {
                inSampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode attached image", e)
            null
        }
    }
}
