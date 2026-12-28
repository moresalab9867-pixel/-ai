package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppConfig
import com.example.data.AppLanguages
import com.example.data.AppScreen
import com.example.data.BackgroundPreset
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.DarkModePreference
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.ui.theme.GoldAntique
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    userDisplayName: String,
    userEmail: String,
    isAdmin: Boolean,
    appConfig: AppConfig,
    preferences: UserPreferences,
    conversationsState: UiState<List<Conversation>>,
    activeConversationId: String?,
    messagesState: UiState<List<ChatMessage>>,
    streamingReply: String?,
    isGenerating: Boolean,
    isListening: Boolean,
    isSpeaking: Boolean,
    pendingImageUri: Uri?,
    errorMessage: String?,
    onNewChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onAttachImage: (Uri?) -> Unit,
    onStartVoiceInput: ((String) -> Unit) -> Unit,
    onOpenVoiceCall: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onDismissError: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val strings = AppLanguages.strings(preferences.languageCode)
    val appTitle = if (preferences.languageCode == "ps" || preferences.languageCode == "ar" || preferences.languageCode == "ur") {
        appConfig.appNamePs.ifBlank { "اسلامي AI" }
    } else {
        appConfig.appNameEn.ifBlank { "AI Islam" }
    }

    var composerText by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var showAnnouncement by remember(appConfig.announcementTitle, appConfig.announcementBody) { mutableStateOf(true) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onAttachImage(uri)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onStartVoiceInput { transcript ->
                composerText = if (composerText.isBlank()) transcript else "$composerText $transcript"
            }
        } else {
            Toast.makeText(context, strings.micPermissionDenied, Toast.LENGTH_SHORT).show()
        }
    }

    val isDark = when (preferences.darkMode) {
        DarkModePreference.DARK -> true
        DarkModePreference.LIGHT -> false
        DarkModePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val effectiveBg = preferences.backgroundPresetOverride ?: BackgroundPreset.fromId(appConfig.backgroundPreset)
    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size, streamingReply?.length) {
        val total = messages.size + (if (streamingReply != null) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.widthIn(max = 310.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                ) {
                    // Drawer header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val previewIcon = if (LocalInspectionMode.current) painterResource(R.drawable.img_icon_art) else null
                        AsyncImage(
                            model = appConfig.assistantAvatarUrl.takeIf { it.startsWith("https://") } ?: R.drawable.img_icon_art,
                            contentDescription = appTitle,
                            placeholder = previewIcon,
                            error = previewIcon,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, GoldAntique, CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(appTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Al-Maktaba Al-Shamela", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    NavigationDrawerItem(
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        label = { Text(strings.newChat, fontWeight = FontWeight.SemiBold) },
                        selected = activeConversationId == null,
                        onClick = {
                            onNewChat()
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.testTag("drawer_new_chat"),
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchChats, style = MaterialTheme.typography.bodySmall) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                    )

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = strings.chatHistory,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )

                    // History list
                    Box(modifier = Modifier.weight(1f)) {
                        when (conversationsState) {
                            is UiState.Loading -> {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center).size(24.dp))
                            }
                            is UiState.Error -> {
                                Text(
                                    text = conversationsState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                            is UiState.Success -> {
                                val filtered = remember(conversationsState.data, searchQuery) {
                                    if (searchQuery.isBlank()) conversationsState.data
                                    else conversationsState.data.filter {
                                        it.title.contains(searchQuery, ignoreCase = true)
                                    }
                                }
                                if (filtered.isEmpty()) {
                                    Text(
                                        text = strings.noChatsYet,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                } else {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        items(filtered, key = { it.id }) { conv ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (conv.id == activeConversationId) {
                                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                                        } else {
                                                            Color.Transparent
                                                        },
                                                    )
                                                    .clickable {
                                                        onSelectConversation(conv.id)
                                                        scope.launch { drawerState.close() }
                                                    }
                                                    .padding(start = 10.dp, end = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    Icons.Rounded.ChatBubbleOutline,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = conv.title,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = strings.deleteChat,
                                                        modifier = Modifier.size(18.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    NavigationDrawerItem(
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                        label = { Text(strings.settings) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigate(AppScreen.SETTINGS)
                        },
                        modifier = Modifier.testTag("drawer_settings"),
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null) },
                        label = { Text(strings.support) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigate(AppScreen.SUPPORT)
                        },
                        modifier = Modifier.testTag("drawer_support"),
                    )
                    if (isAdmin) {
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = GoldAntique) },
                            label = { Text(strings.adminPanel, fontWeight = FontWeight.SemiBold) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onNavigate(AppScreen.ADMIN)
                            },
                            modifier = Modifier.testTag("drawer_admin"),
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(userDisplayName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (userEmail.isNotBlank()) {
                                Text(userEmail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = strings.signOut)
                        }
                    }
                }
            }
        },
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("menu_button"),
                        ) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Menu")
                        }
                    },
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = appTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = AppLanguages.byCode(preferences.languageCode).code.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onNewChat,
                            modifier = Modifier.testTag("new_chat_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.newChat)
                        }
                        IconButton(
                            onClick = { onNavigate(AppScreen.SETTINGS) },
                            modifier = Modifier.testTag("settings_button"),
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = strings.settings)
                        }
                    },
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
            ) {
                // Background layer based on preset
                if (effectiveBg != BackgroundPreset.CLEAN) {
                    val bgRes = if (isDark || effectiveBg == BackgroundPreset.EMERALD_GEO) {
                        R.drawable.img_bg_emerald
                    } else {
                        R.drawable.img_bg_parchment
                    }
                    val previewBg = if (LocalInspectionMode.current) painterResource(bgRes) else null
                    AsyncImage(
                        model = bgRes,
                        contentDescription = null,
                        placeholder = previewBg,
                        error = previewBg,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (effectiveBg == BackgroundPreset.EMERALD_GEO && !isDark) 0.14f else 0.7f),
                    )
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Admin announcement banner
                    AnimatedVisibility(
                        visible = showAnnouncement && appConfig.announcementActive &&
                            (appConfig.announcementTitle.isNotBlank() || appConfig.announcementBody.isNotBlank()),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GoldAntique.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    if (appConfig.announcementTitle.isNotBlank()) {
                                        Text(
                                            appConfig.announcementTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                    if (appConfig.announcementBody.isNotBlank()) {
                                        Text(
                                            appConfig.announcementBody,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                                IconButton(onClick = { showAnnouncement = false }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Error bar
                    AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = onDismissError) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Main Chat Feed or Empty Welcome
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (messages.isEmpty() && streamingReply == null) {
                            WelcomeEmptyState(
                                appTitle = appTitle,
                                avatarUrl = appConfig.assistantAvatarUrl,
                                strings = strings,
                                onSelectPrompt = { prompt ->
                                    onSendMessage(prompt)
                                },
                            )
                        } else {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(messages, key = { it.id.ifBlank { "${it.role}_${it.text.hashCode()}" } }) { msg ->
                                    ChatBubble(
                                        message = msg,
                                        avatarUrl = appConfig.assistantAvatarUrl,
                                        strings = strings,
                                        isSpeaking = isSpeaking,
                                        onCopy = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText(appTitle, msg.text))
                                            Toast.makeText(context, strings.copied, Toast.LENGTH_SHORT).show()
                                        },
                                        onSpeak = {
                                            if (isSpeaking) onStopSpeaking() else onSpeakMessage(msg.text)
                                        },
                                        onShare = {
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, msg.text)
                                            }
                                            context.startActivity(Intent.createChooser(intent, appTitle))
                                        },
                                    )
                                }

                                if (streamingReply != null) {
                                    item(key = "streaming_bubble") {
                                        ChatBubble(
                                            message = ChatMessage(
                                                role = "assistant",
                                                text = streamingReply.ifBlank { strings.thinking },
                                            ),
                                            avatarUrl = appConfig.assistantAvatarUrl,
                                            strings = strings,
                                            isSpeaking = false,
                                            isStreaming = true,
                                            onCopy = {},
                                            onSpeak = {},
                                            onShare = {},
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom ChatGPT-style Pill Composer
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        shadowElevation = 6.dp,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            // Pending image preview
                            if (pendingImageUri != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .padding(bottom = 8.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    AsyncImage(
                                        model = pendingImageUri,
                                        contentDescription = strings.imageAttached,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = strings.imageAttached,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { onAttachImage(null) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove image", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                // Photo Picker button (zero permission!)
                                IconButton(
                                    onClick = {
                                        imagePicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    modifier = Modifier.testTag("attach_image_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = strings.attachImage,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }

                                // Input field
                                OutlinedTextField(
                                    value = composerText,
                                    onValueChange = { composerText = it },
                                    placeholder = {
                                        Text(
                                            text = if (isListening) strings.voiceListening else strings.askPlaceholder,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    maxLines = 4,
                                    shape = RoundedCornerShape(22.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                        focusedContainerColor = MaterialTheme.colorScheme.background,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                    ),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            if (composerText.isNotBlank() || pendingImageUri != null) {
                                                onSendMessage(composerText)
                                                composerText = ""
                                            }
                                        },
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("chat_input_field"),
                                )

                                // Voice input dictation
                                IconButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.RECORD_AUDIO,
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            onStartVoiceInput { transcript ->
                                                composerText = if (composerText.isBlank()) transcript else "$composerText $transcript"
                                            }
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier.testTag("voice_input_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.Mic,
                                        contentDescription = strings.voiceInput,
                                        tint = if (isListening) GoldAntique else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                // Primary Action: Stop / Send / Live Voice Call
                                if (isGenerating) {
                                    IconButton(
                                        onClick = onStopGeneration,
                                        modifier = Modifier.testTag("stop_button"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.error),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.Stop, contentDescription = strings.stop, tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                } else if (composerText.isNotBlank() || pendingImageUri != null) {
                                    IconButton(
                                        onClick = {
                                            onSendMessage(composerText)
                                            composerText = ""
                                        },
                                        modifier = Modifier.testTag("send_button"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Send",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }
                                } else {
                                    IconButton(
                                        onClick = onOpenVoiceCall,
                                        modifier = Modifier.testTag("voice_call_button"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Rounded.GraphicEq,
                                                contentDescription = strings.liveCall,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(21.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeEmptyState(
    appTitle: String,
    avatarUrl: String,
    strings: com.example.data.AppStrings,
    onSelectPrompt: (String) -> Unit,
) {
    val previewIcon = if (LocalInspectionMode.current) painterResource(R.drawable.img_icon_art) else null
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(72.dp)
                .border(2.dp, GoldAntique, CircleShape),
        ) {
            AsyncImage(
                model = avatarUrl.takeIf { it.startsWith("https://") } ?: R.drawable.img_icon_art,
                contentDescription = appTitle,
                placeholder = previewIcon,
                error = previewIcon,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = strings.welcomeHeading,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = strings.welcomeSubheading,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        )
        Spacer(Modifier.height(24.dp))

        val starters = listOf(
            strings.qQuranTitle to strings.qQuranPrompt,
            strings.qHadithTitle to strings.qHadithPrompt,
            strings.qFiqhTitle to strings.qFiqhPrompt,
            strings.qDuaTitle to strings.qDuaPrompt,
        )

        Column(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StarterCard(starters[0].first, starters[0].second, Modifier.weight(1f)) { onSelectPrompt(starters[0].second) }
                StarterCard(starters[1].first, starters[1].second, Modifier.weight(1f)) { onSelectPrompt(starters[1].second) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StarterCard(starters[2].first, starters[2].second, Modifier.weight(1f)) { onSelectPrompt(starters[2].second) }
                StarterCard(starters[3].first, starters[3].second, Modifier.weight(1f)) { onSelectPrompt(starters[3].second) }
            }
        }
    }
}

@Composable
private fun StarterCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        tonalElevation = 1.dp,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.Rounded.MenuBook,
                    contentDescription = null,
                    tint = GoldAntique,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatBubble(
    message: ChatMessage,
    avatarUrl: String,
    strings: com.example.data.AppStrings,
    isSpeaking: Boolean,
    isStreaming: Boolean = false,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onShare: () -> Unit,
) {
    val isUser = message.role == "user"
    val previewIcon = if (LocalInspectionMode.current) painterResource(R.drawable.img_icon_art) else null

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!isUser) {
            AsyncImage(
                model = avatarUrl.takeIf { it.startsWith("https://") } ?: R.drawable.img_icon_art,
                contentDescription = "AI Islam",
                placeholder = previewIcon,
                error = previewIcon,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .border(1.dp, GoldAntique, CircleShape),
            )
            Spacer(Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = if (isUser) 300.dp else 560.dp),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (isUser) 18.dp else 4.dp,
                    bottomEnd = if (isUser) 4.dp else 18.dp,
                ),
                color = if (isUser) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                },
                border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                tonalElevation = if (isUser) 2.dp else 1.dp,
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if (message.attachedImage) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(bottom = 4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Image,
                                contentDescription = null,
                                tint = if (isUser) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = strings.imageAttached,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUser) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )

                    if (!isUser && message.references.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = strings.references,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAntique,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            message.references.forEach { ref ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                ) {
                                    Text(
                                        text = ref,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!isUser && !isStreaming) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onCopy) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = strings.copy,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onSpeak) {
                        Icon(
                            if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                            contentDescription = if (isSpeaking) strings.stop else strings.listen,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "Share",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
