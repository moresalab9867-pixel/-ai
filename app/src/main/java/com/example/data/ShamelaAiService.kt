package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "ShamelaAiService"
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

private val KNOWN_SOURCES = listOf(
    "Sahih al-Bukhari", "صحيح البخاري", "صحیح البخاري",
    "Sahih Muslim", "صحيح مسلم", "صحیح مسلم",
    "Sunan Abu Dawud", "سنن أبي داود", "سنن ابي داود",
    "Jami at-Tirmidhi", "جامع الترمذي", "سنن الترمذي",
    "Sunan an-Nasa'i", "سنن النسائي",
    "Sunan Ibn Majah", "سنن ابن ماجه",
    "Riyad as-Salihin", "رياض الصالحين",
    "Tafsir Ibn Kathir", "تفسير ابن كثير", "تفسیر ابن کثیر",
    "Tafsir al-Tabari", "تفسير الطبري",
    "Tafsir al-Qurtubi", "تفسير القرطبي",
    "Tafsir al-Sa'di", "تفسير السعدي",
    "Fath al-Bari", "فتح الباري",
    "Al-Muwatta", "الموطأ",
    "Al-Hidaya", "الهداية",
    "Fiqh al-Sunnah", "فقه السنة",
    "Al-Mughni", "المغني",
    "Al-Majmu", "المجموع",
    "Al-Adhkar", "الأذكار",
    "Hisn al-Muslim", "حصن المسلم",
    "Al-Maktaba Al-Shamela", "المكتبة الشاملة",
    "Qur'an", "Quran", "القرآن", "قرآن",
    "Surah", "سورة", "سورت",
)

class ShamelaAiService {
    private fun buildSystemPrompt(
        languageCode: String,
        strictIslamicScope: Boolean,
        detailedCitations: Boolean,
        conciseAnswers: Boolean,
        extraAdminPrompt: String,
        isVoiceCall: Boolean,
    ): String {
        val lang = AppLanguages.byCode(languageCode)
        val pashtoGuidance = if (lang.code == "ps") {
            "IMPORTANT FOR PASHTO: Write fluent, grammatically accurate, natural standard Pashto (پښتو) using proper Pashto letters (ښ، ږ، څ، ځ، ډ، ړ، ڼ، ې، ۍ، ه) and clear right-to-left sentence ordering. Avoid mixing unnecessary Urdu or Persian spellings."
        } else {
            ""
        }
        val scopeRule = if (strictIslamicScope) {
            "STRICT SCOPE: You ONLY answer Islamic and religious questions (Quran, Tafsir, Hadith, Fiqh, Aqeedah, Seerah, Islamic history, Arabic manuscript text from photos, Adhkar, ethics, and family guidance in Islam). If the user asks about unrelated secular topics (e.g., coding, politics, sports, entertainment), politely decline in the user's language and invite them to ask an Islamic question."
        } else {
            "Prioritize Islamic scholarship and Al-Maktaba Al-Shamela references for religious questions, while staying respectful and helpful."
        }
        val citationRule = if (detailedCitations) {
            "Cite authentic classical sources from the Al-Maktaba Al-Shamela corpus (e.g., Surah & Ayah, Sahih al-Bukhari, Sahih Muslim, Tafsir Ibn Kathir, Al-Hidaya, Al-Mughni, Riyad as-Salihin, Hisn al-Muslim). End with a compact line starting with 'References:' (or in Arabic/Pashto 'سرچینې:' / 'المصادر:') listing the cited books cleanly separated by ' | '. Never fabricate Hadith numbers."
        } else {
            "Mention primary Quran/Hadith sources briefly when relevant. Never fabricate citations."
        }
        val styleRule = if (isVoiceCall) {
            "VOICE CALL MODE: Keep your answer concise (2–4 natural spoken sentences), warm, clear, without markdown symbols, bullet lists, or asterisks so it sounds completely natural when read aloud."
        } else if (conciseAnswers) {
            "Keep responses clear, fast, direct, and concise (1–2 short paragraphs)."
        } else {
            "Give clear, structured, well-balanced answers like a trusted contemporary Islamic scholar. Acknowledge valid differences among the four Sunni schools of Fiqh neutrally when applicable."
        }
        val extra = if (extraAdminPrompt.isNotBlank()) "\nAdmin guidance: ${extraAdminPrompt.take(1200)}" else ""

        return """
            You are AI Islam (اسلامي AI), an authoritative, calm, fast Islamic scholarly assistant modeled on the classical digital library Al-Maktaba Al-Shamela (المكتبة الشاملة).
            Respond in ${lang.englishName} (${lang.nativeName}) unless the user clearly writes in another language.
            $pashtoGuidance
            $scopeRule
            $citationRule
            $styleRule
            For images (e.g. Arabic book pages, Dua cards, calligraphy, manuscripts), read and explain the religious text clearly and verify any Islamic ruling carefully.
            For sensitive personal fatwas (divorce, inheritance calculations, criminal rulings), remind the user gently to confirm with a qualified local Mufti or scholar.$extra
        """.trimIndent()
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemPrompt) },
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        promptText: String,
        imageBitmap: Bitmap?,
        history: List<ChatMessage>,
        prefs: UserPreferences,
        extraAdminPrompt: String,
        isVoiceCall: Boolean = false,
        onChunk: (String) -> Unit,
    ): String {
        val systemPrompt = buildSystemPrompt(
            languageCode = prefs.languageCode,
            strictIslamicScope = prefs.strictIslamicScope,
            detailedCitations = prefs.detailedCitations,
            conciseAnswers = prefs.conciseAnswers,
            extraAdminPrompt = extraAdminPrompt,
            isVoiceCall = isVoiceCall,
        )
        val primary = createModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)

        val chatHistory: List<Content> = history.takeLast(12).map { msg ->
            content(role = if (msg.role == "assistant") "model" else "user") {
                text(msg.text)
            }
        }

        val userContent = content(role = "user") {
            if (imageBitmap != null) image(imageBitmap)
            text(promptText.ifBlank { "Please explain the Islamic content in this image." })
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    fun extractReferences(text: String): List<String> {
        val refs = LinkedHashSet<String>()
        val markerRegex = Regex("(?:References|Sources|سرچینې|المصادر|حوالے)\\s*:\\s*(.+)", RegexOption.IGNORE_CASE)
        val lineMatch = markerRegex.find(text)
        if (lineMatch != null) {
            lineMatch.groupValues[1]
                .split("|", "،", ",")
                .map { it.trim().trimEnd('.').take(80) }
                .filter { it.length >= 3 }
                .forEach { refs.add(it) }
        }
        for (source in KNOWN_SOURCES) {
            if (refs.size >= 6) break
            if (text.contains(source, ignoreCase = true)) {
                refs.add(source)
            }
        }
        return refs.take(6)
    }
}
