package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.AppLanguages
import com.example.data.AppScreen
import com.example.data.BackgroundPreset
import com.example.data.DarkModePreference
import com.example.data.ThemePreset
import com.example.data.UserPreferences
import com.example.ui.theme.GoldAntique

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    isAdmin: Boolean,
    appConfig: AppConfig,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onDarkModeChange: (DarkModePreference) -> Unit,
    onThemePresetChange: (ThemePreset) -> Unit,
    onBackgroundPresetChange: (BackgroundPreset) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onTtsRateChange: (Float) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onStrictScopeChange: (Boolean) -> Unit,
    onDetailedCitationsChange: (Boolean) -> Unit,
    onConciseAnswersChange: (Boolean) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onSignOut: () -> Unit,
) {
    BackHandler { onBack() }
    val strings = AppLanguages.strings(preferences.languageCode)
    val isPs = preferences.languageCode == "ps"
    val activeTheme = preferences.themePresetOverride ?: ThemePreset.fromId(appConfig.themePreset)
    val activeBg = preferences.backgroundPresetOverride ?: BackgroundPreset.fromId(appConfig.backgroundPreset)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(strings.settings, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. Language section
                SettingsCard(icon = Icons.Rounded.Language, title = strings.languageSection) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppLanguages.all.forEach { lang ->
                            val selected = lang.code == preferences.languageCode
                            FilterChip(
                                selected = selected,
                                onClick = { onLanguageChange(lang.code) },
                                label = { Text("${lang.nativeName} (${lang.englishName})") },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.testTag("lang_chip_${lang.code}"),
                            )
                        }
                    }
                }

                // 2. Appearance & Colors
                SettingsCard(icon = Icons.Rounded.Palette, title = strings.appearanceSection) {
                    Text(strings.themeModeLabel, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            DarkModePreference.SYSTEM to strings.themeSystem,
                            DarkModePreference.LIGHT to strings.themeLight,
                            DarkModePreference.DARK to strings.themeDark,
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = preferences.darkMode == mode,
                                onClick = { onDarkModeChange(mode) },
                                label = { Text(label) },
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(strings.colorPresetLabel, style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ThemePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = activeTheme == preset,
                                onClick = { onThemePresetChange(preset) },
                                label = { Text(if (isPs) preset.labelPs else preset.labelEn) },
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(strings.backgroundLabel, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BackgroundPreset.entries.forEach { bg ->
                            FilterChip(
                                selected = activeBg == bg,
                                onClick = { onBackgroundPresetChange(bg) },
                                label = { Text(if (isPs) bg.labelPs else bg.labelEn) },
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${strings.fontSizeLabel}: ${(preferences.fontScale * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = preferences.fontScale,
                        onValueChange = onFontScaleChange,
                        valueRange = 0.85f..1.35f,
                    )
                }

                // 3. Voice & Speech
                SettingsCard(icon = Icons.Rounded.RecordVoiceOver, title = strings.voiceSection) {
                    Text(
                        "${strings.speechSpeedLabel}: ${"%.2f".format(preferences.ttsRate)}x",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = preferences.ttsRate,
                        onValueChange = onTtsRateChange,
                        valueRange = 0.65f..1.4f,
                    )
                    SettingSwitchRow(
                        title = strings.autoSpeakLabel,
                        checked = preferences.autoSpeakReplies,
                        onCheckedChange = onAutoSpeakChange,
                    )
                }

                // 4. Islamic AI Settings
                SettingsCard(icon = Icons.Rounded.AutoAwesome, title = strings.aiSection) {
                    SettingSwitchRow(
                        title = strings.strictIslamicLabel,
                        subtitle = strings.strictIslamicDesc,
                        checked = preferences.strictIslamicScope,
                        onCheckedChange = onStrictScopeChange,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    SettingSwitchRow(
                        title = strings.detailedCitationsLabel,
                        checked = preferences.detailedCitations,
                        onCheckedChange = onDetailedCitationsChange,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    SettingSwitchRow(
                        title = strings.conciseAnswersLabel,
                        checked = preferences.conciseAnswers,
                        onCheckedChange = onConciseAnswersChange,
                    )
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.firebaseNote, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // 5. Support / Admin / Sign Out links
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Rounded.SupportAgent,
                            title = strings.support,
                            onClick = { onNavigate(AppScreen.SUPPORT) },
                        )
                        if (isAdmin) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsActionRow(
                                icon = Icons.Rounded.AdminPanelSettings,
                                title = strings.adminPanel,
                                tintGold = true,
                                onClick = { onNavigate(AppScreen.ADMIN) },
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            title = strings.signOut,
                            onClick = onSignOut,
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    tintGold: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (tintGold) GoldAntique else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}
