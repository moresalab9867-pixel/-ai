package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppConfig
import com.example.data.AppLanguages
import com.example.data.BackgroundPreset
import com.example.data.SupportTicket
import com.example.data.ThemePreset
import com.example.data.TicketStatus
import com.example.data.UiState
import com.example.data.VisitorStats
import com.example.ui.theme.GoldAntique

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    languageCode: String,
    appConfig: AppConfig,
    visitorStats: VisitorStats,
    allTicketsState: UiState<List<SupportTicket>>,
    statusBanner: String?,
    onBack: () -> Unit,
    onSaveConfig: (AppConfig) -> Unit,
    onReplyTicket: (ticketId: String, reply: String, status: TicketStatus) -> Unit,
) {
    BackHandler { onBack() }
    val strings = AppLanguages.strings(languageCode)

    var selectedTab by remember { mutableIntStateOf(0) }
    var draftNameEn by remember(appConfig) { mutableStateOf(appConfig.appNameEn) }
    var draftNamePs by remember(appConfig) { mutableStateOf(appConfig.appNamePs) }
    var draftTheme by remember(appConfig) { mutableStateOf(appConfig.themePreset) }
    var draftBg by remember(appConfig) { mutableStateOf(appConfig.backgroundPreset) }
    var draftHeroUrl by remember(appConfig) { mutableStateOf(appConfig.heroImageUrl) }
    var draftAvatarUrl by remember(appConfig) { mutableStateOf(appConfig.assistantAvatarUrl) }
    var draftAnnTitle by remember(appConfig) { mutableStateOf(appConfig.announcementTitle) }
    var draftAnnBody by remember(appConfig) { mutableStateOf(appConfig.announcementBody) }
    var draftAnnActive by remember(appConfig) { mutableStateOf(appConfig.announcementActive) }
    var draftDefaultLang by remember(appConfig) { mutableStateOf(appConfig.defaultLanguage) }
    var draftPromptExtra by remember(appConfig) { mutableStateOf(appConfig.systemPromptExtra) }
    var draftSupportContact by remember(appConfig) { mutableStateOf(appConfig.supportContact) }

    val allTickets = (allTicketsState as? UiState.Success)?.data.orEmpty()
    val openCount = allTickets.count { TicketStatus.fromId(it.status) == TicketStatus.OPEN }

    fun saveAll() {
        onSaveConfig(
            appConfig.copy(
                appNameEn = draftNameEn,
                appNamePs = draftNamePs,
                themePreset = draftTheme,
                backgroundPreset = draftBg,
                heroImageUrl = draftHeroUrl,
                assistantAvatarUrl = draftAvatarUrl,
                announcementTitle = draftAnnTitle,
                announcementBody = draftAnnBody,
                announcementActive = draftAnnActive,
                defaultLanguage = draftDefaultLang,
                systemPromptExtra = draftPromptExtra,
                supportContact = draftSupportContact,
            ),
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = GoldAntique)
                        Text(strings.adminPanel, fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        if (!isAdmin) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text(strings.adminNoAccess, style = MaterialTheme.typography.titleMedium)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Analytics KPI cards
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KpiCard(
                    icon = Icons.Rounded.Group,
                    label = strings.adminVisitors,
                    value = visitorStats.totalVisits.toString(),
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    icon = Icons.Rounded.SupportAgent,
                    label = strings.adminTickets,
                    value = allTickets.size.toString(),
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    icon = Icons.Rounded.MarkEmailUnread,
                    label = strings.adminOpenTickets,
                    value = openCount.toString(),
                    modifier = Modifier.weight(1f),
                )
            }

            if (!statusBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                listOf(
                    strings.adminBrandingTab,
                    strings.adminAnnouncementsTab,
                    strings.adminSupportTab,
                    strings.adminAiTab,
                ).forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("admin_tab_$idx"),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (selectedTab) {
                    0 -> {
                        // Branding, Images, Theme & Backgrounds
                        OutlinedTextField(
                            value = draftNameEn,
                            onValueChange = { draftNameEn = it },
                            label = { Text("App Name (English)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = draftNamePs,
                            onValueChange = { draftNamePs = it },
                            label = { Text("App Name (Pashto / RTL)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(strings.colorPresetLabel, style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemePreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = draftTheme == preset.id,
                                    onClick = { draftTheme = preset.id },
                                    label = { Text(preset.labelEn) },
                                )
                            }
                        }
                        Text(strings.backgroundLabel, style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BackgroundPreset.entries.forEach { bg ->
                                FilterChip(
                                    selected = draftBg == bg.id,
                                    onClick = { draftBg = bg.id },
                                    label = { Text(bg.labelEn) },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = draftAvatarUrl,
                            onValueChange = { draftAvatarUrl = it },
                            label = { Text("Assistant Avatar URL (https://...)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (draftAvatarUrl.startsWith("https://")) {
                            AsyncImage(
                                model = draftAvatarUrl,
                                contentDescription = "Avatar preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
                            )
                        }
                        OutlinedTextField(
                            value = draftHeroUrl,
                            onValueChange = { draftHeroUrl = it },
                            label = { Text("Hero Banner Image URL (https://...)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = ::saveAll,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_button"),
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null)
                            Text("  ${strings.adminSave}")
                        }
                    }

                    1 -> {
                        // Announcements / Notifications Banner
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Show Announcement Banner",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(checked = draftAnnActive, onCheckedChange = { draftAnnActive = it })
                            }
                        }
                        OutlinedTextField(
                            value = draftAnnTitle,
                            onValueChange = { draftAnnTitle = it },
                            label = { Text("Announcement Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = draftAnnBody,
                            onValueChange = { draftAnnBody = it },
                            label = { Text("Announcement Body") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = ::saveAll,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null)
                            Text("  ${strings.adminSave}")
                        }
                    }

                    2 -> {
                        // Support Inbox
                        when (allTicketsState) {
                            is UiState.Loading -> CircularProgressIndicator()
                            is UiState.Error -> Text(allTicketsState.message, color = MaterialTheme.colorScheme.error)
                            is UiState.Success -> {
                                if (allTicketsState.data.isEmpty()) {
                                    Text("No user support tickets received yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    allTicketsState.data.forEach { ticket ->
                                        AdminTicketCard(ticket = ticket, onReply = onReplyTicket)
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        // AI prompt & default language
                        Text("Default App Language", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguages.all.forEach { lang ->
                                FilterChip(
                                    selected = draftDefaultLang == lang.code,
                                    onClick = { draftDefaultLang = lang.code },
                                    label = { Text(lang.nativeName) },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = draftSupportContact,
                            onValueChange = { draftSupportContact = it },
                            label = { Text("Support Contact Email / Handle") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = draftPromptExtra,
                            onValueChange = { draftPromptExtra = it },
                            label = { Text("Extra Al-Maktaba Al-Shamela AI Instruction") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = ::saveAll,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null)
                            Text("  ${strings.adminSave}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun AdminTicketCard(
    ticket: SupportTicket,
    onReply: (String, String, TicketStatus) -> Unit,
) {
    var replyText by remember(ticket.id, ticket.adminReply) { mutableStateOf(ticket.adminReply) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(ticket.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(ticket.status.uppercase(), style = MaterialTheme.typography.labelSmall, color = GoldAntique)
            }
            if (ticket.userEmail.isNotBlank()) {
                Text(ticket.userEmail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(ticket.message, style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = replyText,
                onValueChange = { replyText = it },
                label = { Text("Admin Reply") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onReply(ticket.id, replyText, TicketStatus.REPLIED) },
                    enabled = replyText.isNotBlank(),
                ) {
                    Text("Send Reply")
                }
                Button(
                    onClick = { onReply(ticket.id, replyText, TicketStatus.CLOSED) },
                ) {
                    Text("Close")
                }
            }
        }
    }
}
