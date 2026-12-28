package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppLanguages
import com.example.data.AppScreen
import com.example.data.DarkModePreference
import com.example.data.FirestoreRepository
import com.example.data.PreferencesRepository
import com.example.data.ShamelaAiService
import com.example.data.ThemePreset
import com.example.data.VoiceAssistantManager
import com.example.data.attemptAutoSignIn
import com.example.data.configureAppCheck
import com.example.data.signOut
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.VoiceCallScreen
import com.example.ui.theme.AiIslamTheme
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            AiIslamRoot()
        }
    }
}

@Composable
private fun AiIslamRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferencesRepository = remember { PreferencesRepository(context.applicationContext) }
    val prefs by preferencesRepository.preferencesFlow.collectAsState(initial = com.example.data.UserPreferences())
    val lang = AppLanguages.byCode(prefs.languageCode)
    val isDark = when (prefs.darkMode) {
        DarkModePreference.DARK -> true
        DarkModePreference.LIGHT -> false
        DarkModePreference.SYSTEM -> isSystemInDarkTheme()
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val credentialManager = remember { CredentialManager.create(context) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    if (currentUser == null) {
        AiIslamTheme(
            themePreset = prefs.themePresetOverride ?: ThemePreset.EMERALD,
            darkTheme = isDark,
            isRtl = lang.isRtl,
            fontScale = prefs.fontScale,
        ) {
            AuthScreen(
                selectedLanguage = prefs.languageCode,
                onLanguageSelected = { code ->
                    scope.launch { preferencesRepository.setLanguage(code) }
                },
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            )
        }
    } else {
        val user = currentUser!!
        val uid = user.uid
        key(uid) {
            val vm: MainViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    addInitializer(MainViewModel::class) {
                        MainViewModel(
                            appContext = context.applicationContext,
                            repository = FirestoreRepository(context.applicationContext),
                            preferencesRepository = preferencesRepository,
                            aiService = ShamelaAiService(),
                            voiceManager = VoiceAssistantManager(context.applicationContext),
                        )
                    }
                },
            )
            AuthenticatedApp(
                viewModel = vm,
                userDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Learner",
                userEmail = user.email.orEmpty(),
                onSignOut = {
                    signOut(credentialManager, scope) {
                        currentUser = null
                    }
                },
            )
        }
    }
}

@Composable
private fun AuthenticatedApp(
    viewModel: MainViewModel,
    userDisplayName: String,
    userEmail: String,
    onSignOut: () -> Unit,
) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val preferences by viewModel.preferences.collectAsState()
    val appConfig by viewModel.appConfig.collectAsState()
    val visitorStats by viewModel.visitorStats.collectAsState()
    val conversationsState by viewModel.conversationsState.collectAsState()
    val activeConversationId by viewModel.activeConversationId.collectAsState()
    val messagesState by viewModel.messagesState.collectAsState()
    val streamingReply by viewModel.streamingReply.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val pendingImageUri by viewModel.pendingImageUri.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()
    val myTicketsState by viewModel.myTicketsState.collectAsState()
    val allTicketsState by viewModel.allTicketsState.collectAsState()

    val isListening by viewModel.voiceManager.isListening.collectAsState()
    val isSpeaking by viewModel.voiceManager.isSpeaking.collectAsState()
    val rmsLevel by viewModel.voiceManager.rmsLevel.collectAsState()
    val partialTranscript by viewModel.voiceManager.partialTranscript.collectAsState()
    val voiceStatusNote by viewModel.voiceManager.voiceStatusNote.collectAsState()
    val voiceCallTranscript by viewModel.voiceCallTranscript.collectAsState()
    val voiceCallResponse by viewModel.voiceCallResponse.collectAsState()
    val voiceCallMuted by viewModel.voiceCallMuted.collectAsState()

    val effectiveTheme = preferences.themePresetOverride ?: ThemePreset.fromId(appConfig.themePreset)
    val lang = AppLanguages.byCode(preferences.languageCode)
    val isDark = when (preferences.darkMode) {
        DarkModePreference.DARK -> true
        DarkModePreference.LIGHT -> false
        DarkModePreference.SYSTEM -> isSystemInDarkTheme()
    }

    AiIslamTheme(
        themePreset = effectiveTheme,
        darkTheme = isDark,
        isRtl = lang.isRtl,
        fontScale = preferences.fontScale,
    ) {
        when (currentScreen) {
            AppScreen.CHAT -> ChatScreen(
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                isAdmin = viewModel.isAdmin,
                appConfig = appConfig,
                preferences = preferences,
                conversationsState = conversationsState,
                activeConversationId = activeConversationId,
                messagesState = messagesState,
                streamingReply = streamingReply,
                isGenerating = isGenerating,
                isListening = isListening,
                isSpeaking = isSpeaking,
                pendingImageUri = pendingImageUri,
                errorMessage = errorMessage,
                onNewChat = viewModel::startNewChat,
                onSelectConversation = viewModel::selectConversation,
                onDeleteConversation = viewModel::deleteConversation,
                onSendMessage = { text -> viewModel.sendMessage(text, fromVoiceCall = false) },
                onStopGeneration = viewModel::stopGeneration,
                onAttachImage = viewModel::attachImage,
                onStartVoiceInput = { onResult ->
                    viewModel.voiceManager.startListening(
                        languageCode = preferences.languageCode,
                        onResult = onResult,
                        onError = { /* non-fatal */ },
                    )
                },
                onOpenVoiceCall = { viewModel.navigateTo(AppScreen.VOICE_CALL) },
                onSpeakMessage = viewModel::speakMessage,
                onStopSpeaking = viewModel.voiceManager::stopSpeaking,
                onNavigate = {
                    viewModel.clearStatusBanner()
                    viewModel.navigateTo(it)
                },
                onDismissError = viewModel::clearError,
                onSignOut = onSignOut,
            )

            AppScreen.VOICE_CALL -> VoiceCallScreen(
                languageCode = preferences.languageCode,
                isListening = isListening,
                isThinking = isGenerating,
                isSpeaking = isSpeaking,
                isMuted = voiceCallMuted,
                rmsLevel = rmsLevel,
                partialTranscript = partialTranscript,
                lastTranscript = voiceCallTranscript,
                lastResponse = voiceCallResponse,
                voiceStatusNote = voiceStatusNote,
                errorMessage = errorMessage,
                onStartTurn = viewModel::startVoiceCallTurn,
                onStopListeningOrSpeaking = {
                    viewModel.voiceManager.stopListening()
                    viewModel.voiceManager.stopSpeaking()
                    viewModel.stopGeneration()
                },
                onToggleMute = viewModel::toggleVoiceCallMute,
                onEndCall = {
                    viewModel.voiceManager.stopListening()
                    viewModel.voiceManager.stopSpeaking()
                    viewModel.navigateTo(AppScreen.CHAT)
                },
            )

            AppScreen.SETTINGS -> SettingsScreen(
                isAdmin = viewModel.isAdmin,
                appConfig = appConfig,
                preferences = preferences,
                onBack = { viewModel.navigateTo(AppScreen.CHAT) },
                onLanguageChange = viewModel::setLanguage,
                onDarkModeChange = viewModel::setDarkMode,
                onThemePresetChange = viewModel::setThemePreset,
                onBackgroundPresetChange = viewModel::setBackgroundPreset,
                onFontScaleChange = viewModel::setFontScale,
                onTtsRateChange = viewModel::setTtsRate,
                onAutoSpeakChange = viewModel::setAutoSpeak,
                onStrictScopeChange = viewModel::setStrictIslamicScope,
                onDetailedCitationsChange = viewModel::setDetailedCitations,
                onConciseAnswersChange = viewModel::setConciseAnswers,
                onNavigate = {
                    viewModel.clearStatusBanner()
                    viewModel.navigateTo(it)
                },
                onSignOut = onSignOut,
            )

            AppScreen.SUPPORT -> SupportScreen(
                languageCode = preferences.languageCode,
                appConfig = appConfig,
                myTicketsState = myTicketsState,
                statusBanner = statusBanner,
                onBack = { viewModel.navigateTo(AppScreen.CHAT) },
                onSubmitTicket = viewModel::submitSupportTicket,
            )

            AppScreen.ADMIN -> AdminPanelScreen(
                isAdmin = viewModel.isAdmin,
                languageCode = preferences.languageCode,
                appConfig = appConfig,
                visitorStats = visitorStats,
                allTicketsState = allTicketsState,
                statusBanner = statusBanner,
                onBack = { viewModel.navigateTo(AppScreen.CHAT) },
                onSaveConfig = viewModel::saveAdminConfig,
                onReplyTicket = viewModel::replyTicket,
            )
        }
    }
}
