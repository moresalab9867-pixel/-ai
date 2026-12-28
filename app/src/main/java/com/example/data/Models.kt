package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "hajisab9867@gmail.com"

enum class ThemePreset(val id: String, val labelEn: String, val labelPs: String) {
    EMERALD("emerald", "Emerald Gold", "زرغون او طلايي"),
    MIDNIGHT("midnight", "Midnight Slate", "د شپې تیاره"),
    SAPPHIRE("sapphire", "Sapphire", "آسماني نیلي"),
    AMBER("amber", "Warm Amber", "ګرم عنبري"),
    ROSE("rose", "Damask Rose", "ګلابي");

    companion object {
        fun fromId(raw: String?): ThemePreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: EMERALD
    }
}

enum class BackgroundPreset(val id: String, val labelEn: String, val labelPs: String) {
    CLEAN("clean", "Clean", "ساده"),
    PARCHMENT("parchment", "Parchment", "کلاسیک کاغذ"),
    EMERALD_GEO("emerald_geo", "Geometric", "اسلامي نقشه");

    companion object {
        fun fromId(raw: String?): BackgroundPreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: PARCHMENT
    }
}

enum class DarkModePreference(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromId(raw: String?): DarkModePreference =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

enum class TicketStatus(val id: String) {
    OPEN("open"),
    REPLIED("replied"),
    CLOSED("closed");

    companion object {
        fun fromId(raw: String?): TicketStatus =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val preferredLanguage: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("userId", uid)
        put("displayName", displayName.trim().ifBlank { "Guest" }.take(100))
        if (email.isNotBlank()) put("email", email.trim().take(160))
        put("preferredLanguage", AppLanguages.normalize(preferredLanguage))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Chat",
    val languageCode: String = "en",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "user",
    val text: String = "",
    val attachedImage: Boolean = false,
    val references: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val appNameEn: String = "AI Islam",
    val appNamePs: String = "اسلامي AI",
    val announcementTitle: String = "",
    val announcementBody: String = "",
    val announcementActive: Boolean = false,
    val defaultLanguage: String = "en",
    val themePreset: String = ThemePreset.EMERALD.id,
    val backgroundPreset: String = BackgroundPreset.PARCHMENT.id,
    val heroImageUrl: String = "",
    val assistantAvatarUrl: String = "",
    val supportContact: String = BOOTSTRAPPED_ADMIN_EMAIL,
    val systemPromptExtra: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toWriteMap(): Map<String, Any> = buildMap {
        put("appNameEn", appNameEn.trim().ifBlank { "AI Islam" }.take(40))
        put("appNamePs", appNamePs.trim().ifBlank { "اسلامي AI" }.take(60))
        put("announcementTitle", announcementTitle.trim().take(120))
        put("announcementBody", announcementBody.trim().take(600))
        put("announcementActive", announcementActive)
        put("defaultLanguage", AppLanguages.normalize(defaultLanguage))
        put("themePreset", ThemePreset.fromId(themePreset).id)
        put("backgroundPreset", BackgroundPreset.fromId(backgroundPreset).id)
        if (heroImageUrl.isNotBlank()) put("heroImageUrl", heroImageUrl.trim().take(500))
        if (assistantAvatarUrl.isNotBlank()) put("assistantAvatarUrl", assistantAvatarUrl.trim().take(500))
        if (supportContact.isNotBlank()) put("supportContact", supportContact.trim().take(200))
        if (systemPromptExtra.isNotBlank()) put("systemPromptExtra", systemPromptExtra.trim().take(1500))
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class VisitorStats(
    @DocumentId val id: String = "",
    val totalVisits: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = TicketStatus.OPEN.id,
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class UserPreferences(
    val languageCode: String = "en",
    val hasSelectedLanguage: Boolean = false,
    val darkMode: DarkModePreference = DarkModePreference.SYSTEM,
    val themePresetOverride: ThemePreset? = null,
    val backgroundPresetOverride: BackgroundPreset? = null,
    val fontScale: Float = 1.0f,
    val ttsRate: Float = 0.95f,
    val autoSpeakReplies: Boolean = false,
    val strictIslamicScope: Boolean = true,
    val detailedCitations: Boolean = true,
    val conciseAnswers: Boolean = false,
)

enum class AppScreen {
    CHAT,
    VOICE_CALL,
    SETTINGS,
    SUPPORT,
    ADMIN,
}
