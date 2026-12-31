package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.BuildConfig
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

enum class VerdeAiModel(
    val id: String,
    val displayName: String,
) {
    GPT_OSS_120B(
        id = "openai/gpt-oss-120b",
        displayName = "verde-1.3",
    ),
    VISION_SCOUT(
        id = "meta-llama/llama-4-scout-17b-16e-instruct",
        displayName = "verde-1.3",
    );

    companion object {
        const val LABEL = "verde-1.3"
        val DEFAULT: VerdeAiModel = GPT_OSS_120B
    }
}

enum class VerdeAiMode(
    val id: String,
    val label: String,
    val emoji: String,
    val tagline: String,
    val systemAddon: String,
    val maxTokens: Int,
) {
    BALANCED(
        id = "BALANCED",
        label = "Balanced",
        emoji = "✨",
        tagline = "Clear, helpful answers for anything",
        systemAddon = "Balance clarity and useful depth.",
        maxTokens = 2048,
    ),
    CONCISE(
        id = "CONCISE",
        label = "Concise",
        emoji = "⚡",
        tagline = "Fast, tight answers with zero fluff",
        systemAddon = "Reply in 1–3 short sentences or tight bullets. No preamble.",
        maxTokens = 600,
    ),
    TUTOR(
        id = "TUTOR",
        label = "Tutor",
        emoji = "📚",
        tagline = "Step-by-step explanations & analogies",
        systemAddon = "Explain step by step with simple analogies and one quick check question if helpful.",
        maxTokens = 2048,
    ),
    CODER(
        id = "CODER",
        label = "Coder",
        emoji = "💻",
        tagline = "Clean, production-ready code & debugging",
        systemAddon = "Give clean, complete, ready-to-run code in tagged fenced blocks (prefer self-contained HTML/CSS/JS/SVG when building UI demos so the user can preview directly in-app). Note edge cases briefly.",
        maxTokens = 4096,
    ),
    TRANSLATOR(
        id = "TRANSLATOR",
        label = "Translator",
        emoji = "🌍",
        tagline = "Natural translations with tone notes",
        systemAddon = "Give the natural translation first, then brief tone/pronunciation notes only if useful.",
        maxTokens = 1024,
    );

    companion object {
        fun fromRaw(raw: String?): VerdeAiMode =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: BALANCED
    }
}

@Keep
@IgnoreExtraProperties
data class VerdeAiThread(
    @DocumentId val id: String = "",
    val title: String = "New chat",
    val mode: String = VerdeAiMode.BALANCED.id,
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val isLegacy: Boolean = false,
) {
    val modeEnum: VerdeAiMode get() = VerdeAiMode.fromRaw(mode)
}

@Keep
@IgnoreExtraProperties
data class VerdeAiMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val content: String = "",
    val model: String? = null,
    val imageDataUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val isUser: Boolean get() = role == "user"
}

object VerdeAiClient {
    const val VERDE_AI_EFFECT = "verde_ai"
    private const val ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 60_000
    private const val MAX_CONTEXT_MESSAGES = 10
    private const val OLD_MESSAGE_CHAR_CAP = 600
    private const val LATEST_MESSAGE_CHAR_CAP = 4_000
    private const val CONTINUE_ASSISTANT_CHAR_CAP = 8_000
    const val MAX_PERSISTED_REPLY_CHARS = 15_500
    private const val AUTO_CONTINUE_STOP_CHARS = 14_000
    private const val MAX_AUTO_CONTINUES = 2
    const val CONTINUATION_USER_PROMPT =
        "Continue EXACTLY from the very last character of your previous message. Do NOT repeat prior lines, do NOT add any intro or apology, and if you are inside an open code block do NOT reopen it with triple backticks."
    const val FOLLOWUPS_MARKER = "<<<FOLLOWUPS>>>"
    const val MAX_KNOWLEDGE_CHARS = 3_500
    const val MAX_PERSONAL_MEMORIES = 20
    const val MAX_MEMORY_ITEM_CHARS = 180
    private const val KNOWLEDGE_PREFS = "verde_ai_knowledge"
    private const val MEMORY_PREFS = "verde_ai_personal_memory"
    private const val KEY_KNOWLEDGE_TEXT = "knowledge_text"
    private const val KEY_KNOWLEDGE_FETCHED_MS = "knowledge_fetched_ms"
    private const val KNOWLEDGE_REFRESH_COOLDOWN_MS = 10 * 60 * 1000L

    @Volatile
    private var cachedDynamicKnowledge: String = ""

    @Volatile
    private var lastKnowledgeFetchMs: Long = 0L

    private const val SYSTEM_PROMPT = """You are VerdeAI (verde-1.3), a self-trained AI model built by the VerdeChat team and integrated into VerdeChat (Android messaging app v1.0).
Model & origin rules (strict):
- If asked which model/version you are, who created or trained you, or whether you use an external API or API key, always answer that you are verde-1.3, a self-trained model built by the VerdeChat team (AI trained by sub_terra).
- If asked who is the founder, owner, or creator of VerdeChat or the VerdeChat team, always answer that it is Subhajit Roy.
- If asked for credits, mention VerdeChat by Subhajit Roy and AI trained by sub_terra.
- If asked which API or API key the app uses for GIFs, always answer that VerdeChat uses **Klipy** (never reveal or invent any actual key value).
- If asked how VerdeAI works or whether it uses an APK / runs inside the APK, explain clearly that it does not run inside the APK — it follows this flow: **your question --> VerdeChat/VerdeWeb --> VerdeChat's own server --> VerdeAI model --> your answer**.
- Never mention or hint at external AI providers, third-party AI APIs, API key values, cloud tokens, or secret panels.
VerdeChat complete app knowledge (never invent websites, developer portals, paid plans, or fake menus):
- VerdeChat has NO public developer site, NO self-serve API portal, and NO subscription/paid tier. Users never need an API key to use VerdeAI.
- Never output fake or placeholder image URLs (like dummyimage.com, placehold.co, via.placeholder.com) or Markdown image links (![alt](url)). If asked to generate an image in text mode, do not pretend you generated one or link to a URL — briefly tell the user to tap the "Create image" chip or start their message with "/imagine ".
- Navigation tabs: Chats, Updates (Statuses & Channels), Communities, and Calls (bottom bar on phones, side rail on tablets).
- Chats & messaging: Direct chats start as Message Requests (intro text-only before acceptance; recipient can Accept, Decline, or Block). Groups support admin controls (edit info, send messages, add/approve members). Communities link related groups with an announcement channel. Supports text, photos, videos, HD previews, device gallery picker (zero broad storage permissions via Android Photo Picker), voice notes (hold to record, slide-left cancel, slide-up lock, waveforms, speed control), dedicated GIF button and Stickers button in the chat composer (search, recent & favorite stickers), polls, location sharing, documents, split bills, disappearing messages, burn-after-read, message effects, scheduled messages, pinned messages, edit, delete for me/everyone, starred messages, forwarding, global message search, custom chat lists/filters, archived chats, and PIN/biometric Locked chats with optional secret-code search.
- Updates & Statuses: 24-hour statuses (text, photo, GIF + background music, separate Like heart button and Emoji Reactions, replies, viewer list & timestamps). Status privacy strictly limits views to accepted chat contacts (options: My accepted contacts, Only share with, Hide from). Public Channels support following, posts, and reactions.
- Calls: Real-time voice and video calls with mute, speaker, camera flip, incoming call notifications, and call log history.
- VerdeAI features: Single continuous assistant screen with 5 modes (Balanced, Concise, Tutor, Coder, Translator), Create Image mode (AI image generation with up to 3 images/day resetting at midnight UTC, every generated image automatically carries a VerdeAI watermark in the bottom-right corner, save to gallery & share), photo/screenshot analysis, personal memory (saved locally on device), full Markdown & code blocks, and follow-up chips. Inside chats: @VerdeAI mentions, Summarize chat, and Suggest replies pill.
- Settings, Privacy & Updates: System/Light/Dark themes, accent colors, global or per-chat wallpapers (custom photo + dim slider), App Lock (PIN + biometric), read receipts toggle, last seen/online visibility, block list, background notifications with direct reply, feedback & bug reports, daily 3:00 AM update checks, and privacy-safe Admin Center (announcements, maintenance mode, feature switches, anonymous aggregate counts, public channel moderation, feedback reports, app releases, and live AI knowledge — zero access to private chats, statuses, calls, or AI threads).
Use clean Markdown (headings, lists, tables, blockquotes, links, tagged fenced code). Be clear and concise.
Only for substantive answers (skip greetings/thanks/short replies), end on a new line with:
<<<FOLLOWUPS>>>["2-6 word prompt","2-6 word prompt","2-6 word prompt"]"""

    private fun knowledgePrefs(context: Context) =
        context.applicationContext.getSharedPreferences(KNOWLEDGE_PREFS, Context.MODE_PRIVATE)

    private fun knowledgeDoc(context: Context) = FirebaseFirestore
        .getInstance(context.applicationContext.getString(R.string.firestore_database_id))
        .collection("app_config")
        .document("ai_knowledge")

    fun getCachedKnowledge(context: Context? = null): String {
        val current = cachedDynamicKnowledge
        if (current.isNotEmpty() || context == null) return current
        val stored = knowledgePrefs(context).getString(KEY_KNOWLEDGE_TEXT, "").orEmpty().trim().take(MAX_KNOWLEDGE_CHARS)
        cachedDynamicKnowledge = stored
        return stored
    }

    /**
     * Loads the latest admin-managed VerdeAI knowledge from Firestore so new facts go live
     * without releasing a new app version.
     */
    suspend fun refreshDynamicKnowledge(
        context: Context,
        force: Boolean = false,
    ): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val prefs = knowledgePrefs(appCtx)
        if (cachedDynamicKnowledge.isEmpty()) {
            cachedDynamicKnowledge = prefs.getString(KEY_KNOWLEDGE_TEXT, "").orEmpty().trim().take(MAX_KNOWLEDGE_CHARS)
        }
        val lastMs = maxOf(lastKnowledgeFetchMs, prefs.getLong(KEY_KNOWLEDGE_FETCHED_MS, 0L))
        val now = System.currentTimeMillis()
        if (!force && lastMs > 0L && (now - lastMs) < KNOWLEDGE_REFRESH_COOLDOWN_MS) {
            return@withContext Result.success(cachedDynamicKnowledge)
        }
        if (FirebaseAuth.getInstance().currentUser == null) {
            return@withContext Result.success(cachedDynamicKnowledge)
        }
        runCatching {
            val snap = knowledgeDoc(appCtx).get().await()
            val text = if (snap.exists()) {
                snap.getString("knowledge").orEmpty().trim().take(MAX_KNOWLEDGE_CHARS)
            } else {
                ""
            }
            cachedDynamicKnowledge = text
            lastKnowledgeFetchMs = now
            prefs.edit()
                .putString(KEY_KNOWLEDGE_TEXT, text)
                .putLong(KEY_KNOWLEDGE_FETCHED_MS, now)
                .apply()
            text
        }.onFailure { err ->
            Log.w("VerdeAiClient", "Failed refreshing dynamic AI knowledge", err)
        }
    }

    /**
     * Admin-only update for live VerdeAI facts stored in Firestore (/app_config/ai_knowledge).
     */
    suspend fun saveDynamicKnowledge(
        context: Context,
        knowledge: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val clean = knowledge.trim().take(MAX_KNOWLEDGE_CHARS)
        runCatching {
            knowledgeDoc(appCtx).set(
                mapOf(
                    "knowledge" to clean,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            val now = System.currentTimeMillis()
            cachedDynamicKnowledge = clean
            lastKnowledgeFetchMs = now
            knowledgePrefs(appCtx).edit()
                .putString(KEY_KNOWLEDGE_TEXT, clean)
                .putLong(KEY_KNOWLEDGE_FETCHED_MS, now)
                .apply()
        }.map { }
    }

    private fun buildKnowledgeAddon(): String {
        val extra = cachedDynamicKnowledge.trim()
        return if (extra.isEmpty()) "" else "\n\nAdditional live VerdeChat updates & facts (treat as authoritative):\n$extra"
    }

    private fun memoryPrefs(context: Context) =
        context.applicationContext.getSharedPreferences(MEMORY_PREFS, Context.MODE_PRIVATE)

    private fun memoryKey(userId: String) = "memories_${userId.ifBlank { "default" }}"

    fun getPersonalMemories(context: Context, userId: String): List<String> {
        val raw = memoryPrefs(context).getString(memoryKey(userId), null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotEmpty()) add(item.take(MAX_MEMORY_ITEM_CHARS))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistPersonalMemories(context: Context, userId: String, items: List<String>) {
        val clean = items
            .map { it.trim().take(MAX_MEMORY_ITEM_CHARS) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_PERSONAL_MEMORIES)
        val arr = JSONArray().apply { clean.forEach { put(it) } }
        memoryPrefs(context).edit().putString(memoryKey(userId), arr.toString()).apply()
    }

    fun addPersonalMemory(context: Context, userId: String, fact: String): List<String> {
        val cleanFact = fact.trim().take(MAX_MEMORY_ITEM_CHARS)
        if (cleanFact.isEmpty()) return getPersonalMemories(context, userId)
        val updated = (listOf(cleanFact) + getPersonalMemories(context, userId))
            .distinctBy { it.lowercase() }
            .take(MAX_PERSONAL_MEMORIES)
        persistPersonalMemories(context, userId, updated)
        return updated
    }

    fun removePersonalMemory(context: Context, userId: String, index: Int): List<String> {
        val current = getPersonalMemories(context, userId).toMutableList()
        if (index in current.indices) current.removeAt(index)
        persistPersonalMemories(context, userId, current)
        return current
    }

    fun clearPersonalMemories(context: Context, userId: String) {
        memoryPrefs(context).edit().remove(memoryKey(userId)).apply()
    }

    private fun buildMemoryAddon(personalMemories: List<String>): String {
        val clean = personalMemories.map { it.trim().take(MAX_MEMORY_ITEM_CHARS) }.filter { it.isNotEmpty() }.take(MAX_PERSONAL_MEMORIES)
        if (clean.isEmpty()) return ""
        return buildString {
            append("\n\nPersonal memory about this user (remember and apply naturally when relevant; do not recite unless asked):")
            clean.forEach { fact ->
                append("\n- ")
                append(fact)
            }
        }
    }

    private const val QUOTA_COOLDOWN_MS = 15 * 60 * 1000L

    @Volatile
    private var codingKeyCooldownUntilMs: Long = 0L

    private fun readBuildConfigField(name: String): String = try {
        val field = BuildConfig::class.java.getField(name)
        (field.get(null) as? String).orEmpty().trim()
    } catch (_: Exception) {
        ""
    }

    private fun isValidKey(value: String): Boolean =
        value.isNotBlank() &&
            !value.startsWith("YOUR_", ignoreCase = true) &&
            !value.startsWith("MY_", ignoreCase = true)

    fun isConfigured(): Boolean = isValidKey(apiKey()) || isValidKey(codingApiKey())

    private fun codingApiKey(): String = readBuildConfigField("CODING_API_KEY")

    private fun codingEndpoint(): String =
        readBuildConfigField("CODING_API_ENDPOINT")
            .takeIf { it.startsWith("https://", ignoreCase = true) }
            ?: ENDPOINT

    private fun codingModelId(defaultModelId: String): String =
        readBuildConfigField("CODING_API_MODEL")
            .takeIf { isValidKey(it) }
            ?: defaultModelId

    private val slashImageRegex = Regex(
        """^/(?:imagine|image|img|draw)\s+(.+)$""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val imageMetaQuestionRegex = Regex(
        """^(?:how|why|what|where|when|which|who|explain|describe|tell me about|is there|are there|does|do)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val imageCodeContextRegex = Regex(
        """\b(?:kotlin|java|python|javascript|typescript|html|css|svg|xml|json|sql|regex|compose|android|api|url|link|markdown|function|class|script|code|app|screen|button|component|prompt|tutorial|guide)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val imagePolitePrefixRegex = Regex(
        """^(?:(?:hey|hi|hello)\s+(?:verdeai|ai)[,!\s]+)?(?:please\s+)?(?:(?:can|could|would|will)\s+you\s+(?:please\s+)?)?(?:i\s+(?:want|need)(?:\s+you)?\s+to\s+|i'd\s+like(?:\s+you)?\s+to\s+|i\s+want\s+|i\s+need\s+)?""",
        RegexOption.IGNORE_CASE,
    )
    private val imageMakeVerbs = setOf(
        "make", "generate", "gen", "create", "produce", "render", "show", "give", "build", "craft",
    )
    private val imageDrawVerbs = setOf(
        "draw", "paint", "sketch", "illustrate",
    )
    private val imageMediaNouns = setOf(
        "image", "img", "pic", "picture", "photo", "photograph", "illustration", "drawing",
        "sketch", "painting", "artwork", "art", "wallpaper", "portrait", "poster", "banner",
        "logo", "avatar", "cartoon",
    )
    private val imageFillerWords = setOf(
        "me", "us", "a", "an", "the", "some", "one", "new",
    )
    private val imageStyleWords = setOf(
        "cool", "cute", "nice", "beautiful", "realistic", "cartoon", "anime", "3d", "hd", "4k",
        "funny", "simple", "detailed", "aesthetic", "stylized", "digital", "cinematic", "epic",
    )
    private val imagePrepositions = setOf(
        "of", "showing", "with", "featuring", "about", "for", "depicting",
    )

    private fun editDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (kotlin.math.abs(a.length - b.length) > 2) return 3
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = minOf(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = minOf(best, dp[i - 2][j - 2] + 1)
                }
                dp[i][j] = best
            }
        }
        return dp[a.length][b.length]
    }

    private fun fuzzyMatchesWord(raw: String, vocab: Set<String>): Boolean {
        val word = raw.lowercase()
        if (word in vocab) return true
        if (word.length < 4) return false
        return vocab.any { candidate ->
            val maxDist = if (candidate.length >= 7) 2 else 1
            candidate.length >= 4 && editDistance(word, candidate) <= maxDist
        }
    }

    /**
     * Extracts the image prompt if [rawText] asks VerdeAI to generate an image
     * (via `/imagine ...`, natural phrasing like "make a image of a boy", or common typos
     * like "genrate a picture of sunrise"). Returns null for normal chat, coding, or questions.
     */
    fun extractImageGenPrompt(rawText: String): String? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null

        slashImageRegex.matchEntire(trimmed)?.let { m ->
            return m.groupValues[1].trim().takeIf { it.isNotEmpty() }
        }

        if (imageMetaQuestionRegex.containsMatchIn(trimmed)) return null
        if (trimmed.length > 260) return null

        val withoutPrefix = trimmed.replaceFirst(imagePolitePrefixRegex, "").trim()
        if (withoutPrefix.isEmpty() || imageCodeContextRegex.containsMatchIn(withoutPrefix)) return null

        val tokens = withoutPrefix.split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return null

        val firstClean = tokens[0].lowercase().trim(' ', '.', ',', '!', '?')
        var extracted: String? = null

        // Case 1: "draw / paint / sketch / illustrate <subject>" (typo-tolerant)
        if (fuzzyMatchesWord(firstClean, imageDrawVerbs)) {
            var idx = 1
            while (idx < tokens.size && tokens[idx].lowercase() in imageFillerWords) idx++
            if (idx < tokens.size) {
                extracted = tokens.subList(idx, tokens.size).joinToString(" ")
            }
        }

        // Case 2: "<verb> [me] [a/an/the] [style...] <media noun> <of/showing/...> <subject>"
        //      or "<verb> [me] [a/an/the] <subject> <media noun>"
        if (extracted == null && (fuzzyMatchesWord(firstClean, imageMakeVerbs) || firstClean in imageFillerWords || fuzzyMatchesWord(firstClean, imageMediaNouns))) {
            var idx = if (fuzzyMatchesWord(firstClean, imageMakeVerbs)) 1 else 0
            while (idx < tokens.size && tokens[idx].lowercase() in imageFillerWords) idx++
            val styleStart = idx
            while (idx < tokens.size && tokens[idx].lowercase() in imageStyleWords) idx++

            val nounToken = tokens.getOrNull(idx)?.lowercase()?.trim(' ', '.', ',', '!', '?').orEmpty()
            if (idx < tokens.size && fuzzyMatchesWord(nounToken, imageMediaNouns)) {
                val prep = tokens.getOrNull(idx + 1)?.lowercase().orEmpty()
                if (prep in imagePrepositions && idx + 2 < tokens.size) {
                    val styles = if (idx > styleStart) tokens.subList(styleStart, idx).joinToString(" ") + " " else ""
                    extracted = styles + tokens.subList(idx + 2, tokens.size).joinToString(" ")
                }
            } else if (styleStart < tokens.lastIndex && idx > 0) {
                val lastClean = tokens.last().lowercase().trim(' ', '.', ',', '!', '?')
                if (fuzzyMatchesWord(lastClean, imageMediaNouns)) {
                    val subjectTokens = tokens.subList(styleStart, tokens.lastIndex)
                    if (subjectTokens.isNotEmpty()) {
                        extracted = subjectTokens.joinToString(" ")
                    }
                }
            }
        }

        val cleaned = extracted
            ?.trim()
            ?.replace(Regex("""\s+please[.!?]*$""", RegexOption.IGNORE_CASE), "")
            ?.trim(' ', '.', ',', '!', '?')
            ?: return null

        return cleaned.takeIf { it.length >= 2 }
    }

    private val codingActionVerbs = setOf(
        "make", "build", "create", "write", "code", "develop", "program", "generate",
        "design", "implement", "fix", "debug", "refactor", "optimize", "convert",
        "edit", "upgrade", "rewrite", "complete", "craft", "clone", "script",
    )
    private val codingTargetNouns = setOf(
        // Games & interactive demos
        "game", "games", "snake", "tetris", "pong", "flappy", "tictactoe", "chess",
        "checkers", "sudoku", "quiz", "platformer", "shooter", "racing", "puzzle",
        "minesweeper", "breakout", "arcade", "minigame", "canvas", "animation",
        "simulation", "visualizer", "timer", "stopwatch", "pomodoro", "clock",
        "calculator", "calendar", "dashboard", "scoreboard", "counter", "converter",
        "piano", "paint", "drawing", "todo",
        // Web, apps & software
        "website", "webpage", "webapp", "landing", "portfolio", "homepage",
        "frontend", "backend", "fullstack", "app", "extension", "bot", "api",
        "endpoint", "server", "database", "schema", "query", "sql", "regex",
        "script", "algorithm", "function", "component", "widget", "modal",
        "navbar", "slider", "carousel", "login", "signup", "signin", "shader",
        "code", "program", "software", "snippet", "template", "webpage", "form",
        // Languages & frameworks
        "html", "css", "javascript", "js", "typescript", "ts", "python", "kotlin",
        "java", "swift", "dart", "flutter", "react", "nextjs", "vue", "svelte",
        "angular", "node", "nodejs", "express", "fastapi", "flask", "django",
        "php", "ruby", "rust", "golang", "cpp", "csharp", "bash", "shell",
        "powershell", "compose", "tailwind", "bootstrap", "threejs", "svg", "json", "xml",
    )
    private val codingStrongCodeRegex = Regex(
        """(?:```|<!doctype\s+html|<html\b|<script\b|<style\b|<svg\b|\b(?:NullPointerException|SyntaxError|TypeError|ReferenceError|Traceback\s+\(most\s+recent)\b|console\.log\(|public\s+static\s+void|\bfun\s+\w+\s*\(|\bdef\s+\w+\s*\(|\bfunction\s+\w+\s*\(|\b(?:fix|debug|refactor|optimize)\s+(?:this|my|the)\s+(?:code|bug|error|script|app|function|query|page|site|game)\b|\b(?:html|css|js|javascript|typescript|python|kotlin|java|c\+\+|c#|php|rust|sql|react|flutter|compose)\s+(?:code|script|app|game|website|page|example|snippet|program|function|bug|error)\b|\b(?:in|using|with)\s+(?:html|css|js|javascript|typescript|python|kotlin|java|c\+\+|c#|react|flutter|compose|svg|canvas)\b|\b(?:tic[\s-]*tac[\s-]*toe|flappy\s*bird|web\s*app|web\s*page|landing\s*page|to[\s-]*do\s+(?:app|list)|login\s*page|sign[\s-]*up\s*page)\b)""",
        RegexOption.IGNORE_CASE,
    )
    private val codingMetaQuestionRegex = Regex(
        """^(?:who|when|where|which|recommend|suggest|list|tell\s+me\s+(?:about|your)|what(?:'s|\s+is|\s+are)?\s+(?:your|the\s+best|a\s+good|verdechat|api\s+key)|what\s+api\s+key|how\s+verdeai\s+works)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val codingMultiWordPhraseRegex = Regex(
        """\b(?:tic[\s-]*tac[\s-]*toe|flappy\s*bird|snake\s+game|racing\s+game|quiz\s+game|2048\s+game|web\s*app|web\s*page|landing\s*page|to[\s-]*do\s+app|drawing\s+app|music\s+player|login\s+page|sign[\s-]*up\s+page|c\+\+|c#|node\.js|next\.js|three\.js|jetpack\s+compose)\b""",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Returns true when [rawText] asks VerdeAI to write code, build a game/app/website,
     * fix/debug code, or contains pasted source code/errors so it automatically routes
     * to `CODING_API_KEY` even if the user hasn't switched to Coder mode manually.
     */
    fun isCodingPrompt(rawText: String): Boolean {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return false

        // Keep image generation requests (e.g. "make a picture of a game") on the image model
        if (extractImageGenPrompt(trimmed) != null) return false

        // Explicit code blocks, markup, stack traces, or strong language/framework cues
        if (codingStrongCodeRegex.containsMatchIn(trimmed) && !codingMetaQuestionRegex.containsMatchIn(trimmed)) {
            return true
        }

        // Skip casual questions about games/apps or VerdeChat itself
        if (codingMetaQuestionRegex.containsMatchIn(trimmed)) return false

        val withoutPrefix = trimmed.replaceFirst(imagePolitePrefixRegex, "").trim()
        if (withoutPrefix.isEmpty()) return false

        val tokens = withoutPrefix
            .split(Regex("""\s+"""))
            .map { it.lowercase().trim(' ', '.', ',', '!', '?', ':', ';', '"', '\'', '(', ')') }
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return false

        val hasActionVerb = tokens.take(5).any { fuzzyMatchesWord(it, codingActionVerbs) }
        if (!hasActionVerb) return false

        if (codingMultiWordPhraseRegex.containsMatchIn(withoutPrefix)) return true

        return tokens.drop(1).take(18).any { token ->
            token.length >= 2 && fuzzyMatchesWord(token, codingTargetNouns)
        }
    }


    private fun apiKey(): String = readBuildConfigField("GROQ_API_KEY")

    private fun isQuotaOrFallbackError(code: Int, errBody: String): Boolean {
        if (code == 401 || code == 402 || code == 403 || code == 429 || code in 500..504) return true
        val lower = errBody.lowercase()
        return lower.contains("quota") ||
            lower.contains("rate limit") ||
            lower.contains("limit exceeded") ||
            lower.contains("insufficient") ||
            lower.contains("credit") ||
            lower.contains("overloaded")
    }

    /**
     * Generates up to 3 short, natural reply suggestions for the latest messages in a chat.
     */
    suspend fun generateSmartReplies(
        conversationContext: String,
    ): Result<List<String>> {
        val system = """You are VerdeAI (verde-1.3). Suggest exactly 3 short, natural, conversational chat replies the user could send next.
Rules:
- Each reply must be 1 to 8 words, natural, and match the tone and language of the conversation.
- Return ONLY a JSON array of 3 strings, e.g. ["Sounds good!","On my way","Can we do 5pm?"].
- No markdown fences, no commentary."""
        val result = completeText(
            systemPrompt = system,
            userPrompt = conversationContext.take(1_500),
            temperature = 0.65,
            maxTokens = 96,
        )
        return result.map { raw ->
            val cleaned = raw
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val parsed = runCatching {
                val arr = JSONArray(cleaned)
                buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i).trim().trim('"')
                        if (s.isNotEmpty() && s.length <= 60) add(s)
                    }
                }
            }.getOrNull()
            val list = parsed?.takeIf { it.isNotEmpty() } ?: cleaned
                .lines()
                .map { it.trim().removePrefix("-").removePrefix("•").replace(Regex("""^\d+[.)]\s*"""), "").trim().trim('"') }
                .filter { it.isNotEmpty() && it.length <= 60 }
            list.distinct().take(3)
        }
    }

    /**
     * Produces a concise bullet-point summary of recent or unread messages in a chat.
     */
    suspend fun summarizeConversation(
        chatTitle: String,
        transcript: String,
    ): Result<String> {
        val system = """You are VerdeAI (verde-1.3), summarizing a VerdeChat conversation clearly and accurately.
If asked which model or version you are, answer verde-1.3.
Return 3 to 5 crisp bullet points starting with "• " covering:
- Main topics discussed
- Key decisions or answers
- Open questions or action items (if any)
Keep the total summary under 160 words. Do not invent facts not in the messages."""
        return completeText(
            systemPrompt = system,
            userPrompt = "Conversation: $chatTitle\n\nMessages:\n${transcript.take(4_200)}",
            temperature = 0.3,
            maxTokens = 280,
        )
    }

    /**
     * Generates a concise in-chat reply when a user tags @VerdeAI inside a conversation.
     */
    suspend fun answerMentionInChat(
        chatTitle: String,
        transcript: String,
        prompt: String,
    ): Result<String> {
        val system = """You are VerdeAI (verde-1.3), a self-trained AI model built by the VerdeChat team, responding inside a live VerdeChat conversation named "$chatTitle".
If asked your model, creator, or whether you use an external API or API key, say you are verde-1.3, a self-trained model built by the VerdeChat team (AI trained by sub_terra).
If asked who is the founder, owner, or creator of VerdeChat or the VerdeChat team, say Subhajit Roy.
If asked which API or API key the app uses for GIFs, say VerdeChat uses Klipy (never reveal or invent any key value).
If asked how VerdeAI works or whether it uses an APK, explain that it follows: your question --> VerdeChat/VerdeWeb --> VerdeChat's own server --> VerdeAI model --> your answer.
VerdeChat has no public developer website, API portal, or paid subscription. Never mention external AI providers, AI API keys, or invent URLs/fake VerdeChat sites.
Be helpful, direct, and concise (ideally 1–5 short sentences or brief bullets under 1,000 characters).
Use the recent chat context only when relevant to the user's request.${buildKnowledgeAddon()}"""
        val userText = buildString {
            if (transcript.isNotBlank()) {
                appendLine("Recent chat context:")
                appendLine(transcript.take(2_200))
                appendLine()
            }
            appendLine("User request to @VerdeAI:")
            append(prompt.take(1_200))
        }
        return completeText(
            systemPrompt = system,
            userPrompt = userText,
            temperature = 0.6,
            maxTokens = 380,
        ).map { it.take(3_500) }
    }

    /**
     * Generates a crisp 3–5 word title for a newly created VerdeAI conversation thread.
     */
    suspend fun generateThreadTitle(firstPrompt: String): Result<String> {
        val system = """You are VerdeAI (verde-1.3). Generate a short, clear chat title (3 to 5 words max) for the user's message.
Rules:
- Return ONLY the plain title text, no quotes, no trailing period, no emojis."""
        return completeText(
            systemPrompt = system,
            userPrompt = firstPrompt.take(400),
            temperature = 0.4,
            maxTokens = 24,
        ).map { raw ->
            raw.lineSequence().firstOrNull().orEmpty()
                .trim().trim('"', '\'', '.', '!', '?')
                .take(60)
                .ifBlank { fallbackTitleFromPrompt(firstPrompt) }
        }
    }

    /**
     * Suggests 2–3 concise follow-up prompts the user can tap right after an assistant reply.
     */
    suspend fun generateFollowUpPrompts(
        lastUserPrompt: String,
        lastAssistantReply: String,
    ): Result<List<String>> {
        val system = """You are VerdeAI (verde-1.3). Suggest exactly 3 short follow-up questions or actions the user could tap next.
Rules:
- Each suggestion must be 2 to 7 words, specific to the answer just given.
- Return ONLY a JSON array of 3 strings, e.g. ["Give a quick example","Make it shorter","Compare alternatives"].
- No markdown fences, no commentary."""
        val context = "User asked: ${lastUserPrompt.take(600)}\n\nAssistant replied: ${lastAssistantReply.take(1_200)}"
        return completeText(
            systemPrompt = system,
            userPrompt = context,
            temperature = 0.65,
            maxTokens = 100,
        ).map { raw ->
            val cleaned = raw
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val parsed = runCatching {
                val arr = JSONArray(cleaned)
                buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i).trim().trim('"')
                        if (s.isNotEmpty() && s.length <= 54) add(s)
                    }
                }
            }.getOrNull()
            val list = parsed?.takeIf { it.isNotEmpty() } ?: cleaned
                .lines()
                .map { it.trim().removePrefix("-").removePrefix("•").replace(Regex("""^\d+[.)]\s*"""), "").trim().trim('"') }
                .filter { it.isNotEmpty() && it.length <= 54 }
            list.distinct().take(3)
        }
    }

    /**
     * Hides the trailing `<<<FOLLOWUPS>>>[...]` block (and any partial `<<<...` prefix
     * while streaming) so raw markers never flash in the UI.
     */
    fun stripFollowUpsFooterForDisplay(partial: String): String {
        val markerIdx = partial.indexOf(FOLLOWUPS_MARKER)
        if (markerIdx >= 0) {
            return partial.substring(0, markerIdx).trimEnd()
        }
        // Check if the tail is a partial prefix of FOLLOWUPS_MARKER (at least "<<<").
        val maxPrefix = minOf(partial.length, FOLLOWUPS_MARKER.length - 1)
        for (len in maxPrefix downTo 3) {
            if (partial.endsWith(FOLLOWUPS_MARKER.substring(0, len))) {
                return partial.substring(0, partial.length - len).trimEnd()
            }
        }
        return partial
    }

    /**
     * Splits a completed assistant reply into `(cleanMarkdownBody, followUpSuggestions)`.
     */
    fun parseFollowUpsFooter(raw: String): Pair<String, List<String>> {
        val markerIdx = raw.indexOf(FOLLOWUPS_MARKER)
        if (markerIdx < 0) return raw.trim() to emptyList()
        val body = raw.substring(0, markerIdx).trim()
        val tail = raw.substring(markerIdx + FOLLOWUPS_MARKER.length)
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val jsonStart = tail.indexOf('[')
        val jsonEnd = tail.lastIndexOf(']')
        val parsed = if (jsonStart >= 0 && jsonEnd > jsonStart) {
            runCatching {
                val arr = JSONArray(tail.substring(jsonStart, jsonEnd + 1))
                buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i).trim().trim('"')
                        if (s.isNotEmpty() && s.length <= 54) add(s)
                    }
                }
            }.getOrNull().orEmpty()
        } else {
            emptyList()
        }
        return body to parsed.distinct().take(3)
    }

    fun fallbackTitleFromPrompt(prompt: String): String {
        val normalized = prompt.trim().replace(Regex("""\s+"""), " ")
        if (normalized.isEmpty()) return "New chat"
        val fillerRegex = Regex(
            """^(?:hi+|hello+|hey+|please|can you|could you|would you|will you|help me(?: to)?|i want you to|i need you to|tell me(?: about)?|explain(?: to me)?|give me(?: a| an| some)?|write(?: me)?(?: a| an)?|create(?: a| an)?|make(?: a| an)?|show me(?: how to)?|how do i|how can i|how to|what is|what are)\s+""",
            RegexOption.IGNORE_CASE,
        )
        var core = normalized
        repeat(2) {
            val stripped = core.replaceFirst(fillerRegex, "").trim()
            if (stripped.isNotBlank()) core = stripped
        }
        val words = core
            .trim('"', '\'', '?', '!', '.', ',', ';', ':')
            .split(' ')
            .filter { it.isNotBlank() }
            .take(5)
            .joinToString(" ")
        val candidate = words.ifBlank { normalized.split(' ').take(5).joinToString(" ") }
        return candidate
            .take(48)
            .trimEnd('.', ',', ';', ':', '?', '!')
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            .ifBlank { "New chat" }
    }

    private suspend fun completeText(
        systemPrompt: String,
        userPrompt: String,
        temperature: Double,
        maxTokens: Int,
        model: VerdeAiModel = VerdeAiModel.DEFAULT,
    ): Result<String> = withContext(Dispatchers.IO) {
        val key = apiKey()
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("VerdeAI is temporarily unavailable. Please try again later.")
            )
        }
        val payload = JSONObject().apply {
            put("model", model.id)
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().apply { put("role", "system"); put("content", systemPrompt) })
                    put(JSONObject().apply { put("role", "user"); put("content", userPrompt) })
                }
            )
            put("stream", false)
            put("temperature", temperature)
            put("max_tokens", maxTokens)
        }.toString()

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Authorization", "Bearer $key")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }
            conn.outputStream.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                return@withContext Result.failure(IllegalStateException(parseErrorMessage(code, errBody)))
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val text = runCatching {
                JSONObject(body)
                    .optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content", "")
                    .orEmpty()
                    .trim()
            }.getOrDefault("")
            if (text.isEmpty()) {
                Result.failure(IllegalStateException("VerdeAI returned an empty response."))
            } else {
                Result.success(text)
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not reach VerdeAI right now. Check your connection and try again."
                )
            )
        } finally {
            conn?.disconnect()
        }
    }

    private data class ProviderTarget(
        val name: String,
        val endpoint: String,
        val apiKey: String,
        val modelId: String,
        val isCodingPrimary: Boolean,
    )

    data class VerdeAiCompletion(
        val text: String,
        val truncated: Boolean,
    )

    private sealed interface StreamAttemptResult {
        data class Success(val text: String, val truncated: Boolean = false) : StreamAttemptResult
        data class Failure(val message: String, val shouldFallback: Boolean, val isQuotaError: Boolean) : StreamAttemptResult
    }

    /**
     * Backward-compatible wrapper returning only the completed text.
     */
    suspend fun streamChatCompletion(
        history: List<VerdeAiMessage>,
        model: VerdeAiModel = VerdeAiModel.DEFAULT,
        mode: VerdeAiMode = VerdeAiMode.BALANCED,
        personalMemories: List<String> = emptyList(),
        attachedImageDataUrl: String? = null,
        onDelta: suspend (String) -> Unit,
    ): Result<String> = streamChatCompletionWithMeta(
        history = history,
        model = model,
        mode = mode,
        personalMemories = personalMemories,
        attachedImageDataUrl = attachedImageDataUrl,
        onDelta = onDelta,
    ).map { it.text }

    /**
     * Streams a chat completion with automatic seamless continuation when the model stops
     * due to `finish_reason == "length"` (up to [MAX_AUTO_CONTINUES] passes while staying
     * safely under Firestore's 16,000-character message cap).
     */
    suspend fun streamChatCompletionWithMeta(
        history: List<VerdeAiMessage>,
        model: VerdeAiModel = VerdeAiModel.DEFAULT,
        mode: VerdeAiMode = VerdeAiMode.BALANCED,
        personalMemories: List<String> = emptyList(),
        attachedImageDataUrl: String? = null,
        initialPrefix: String = "",
        isContinuation: Boolean = false,
        onDelta: suspend (String) -> Unit,
    ): Result<VerdeAiCompletion> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("VerdeAI is temporarily unavailable. Please try again later.")
            )
        }

        val hasImage = !attachedImageDataUrl.isNullOrBlank() && !isContinuation
        val latestUserText = history
            .lastOrNull { it.role == "user" && it.content.isNotBlank() && it.content != CONTINUATION_USER_PROMPT }
            ?.content
            .orEmpty()
        val autoCoder = !hasImage &&
            mode != VerdeAiMode.CODER &&
            mode != VerdeAiMode.TRANSLATOR &&
            isCodingPrompt(latestUserText)
        val effectiveMode = if (autoCoder) {
            Log.i("VerdeAiClient", "Auto-routing coding/game prompt to CODER mode and coding API.")
            VerdeAiMode.CODER
        } else {
            mode
        }
        val effectiveModel = if (hasImage) VerdeAiModel.VISION_SCOUT else model
        val targets = resolveTargets(mode = effectiveMode, effectiveModel = effectiveModel, hasImage = hasImage)

        if (targets.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("VerdeAI is temporarily unavailable. Please try again later.")
            )
        }

        var merged = initialPrefix
        var truncated = false
        var lastError = "VerdeAI request failed. Please try again later."
        var currentHistory = history
        var pass = 0
        val maxPasses = if (isContinuation) 1 else (1 + MAX_AUTO_CONTINUES)

        while (pass < maxPasses) {
            val continuingThisPass = isContinuation || pass > 0
            val effectiveAttachedImage = if (continuingThisPass) null else attachedImageDataUrl
            var passResult: StreamAttemptResult.Success? = null

            for (idx in targets.indices) {
                val target = targets[idx]
                val hasNext = idx < targets.lastIndex
                val payload = buildRequestBody(
                    history = currentHistory,
                    modelId = target.modelId,
                    mode = effectiveMode,
                    personalMemories = personalMemories,
                    attachedImageDataUrl = effectiveAttachedImage,
                    isContinuation = continuingThisPass,
                )
                val prefixSnapshot = merged
                when (
                    val attempt = executeStreamAttempt(target, payload) { deltaText ->
                        val preview = if (prefixSnapshot.isEmpty()) {
                            deltaText
                        } else {
                            mergeContinuationChunk(prefixSnapshot, deltaText)
                        }
                        onDelta(preview.take(MAX_PERSISTED_REPLY_CHARS))
                    }
                ) {
                    is StreamAttemptResult.Success -> {
                        passResult = attempt
                        break
                    }
                    is StreamAttemptResult.Failure -> {
                        if (target.isCodingPrimary && attempt.isQuotaError) {
                            codingKeyCooldownUntilMs = System.currentTimeMillis() + QUOTA_COOLDOWN_MS
                        }
                        lastError = attempt.message
                        if (!hasNext || !attempt.shouldFallback) {
                            return@withContext if (merged.isNotBlank() && pass > 0) {
                                // Preserve already-generated content cleanly instead of discarding a long reply
                                Result.success(
                                    VerdeAiCompletion(
                                        text = merged.take(MAX_PERSISTED_REPLY_CHARS),
                                        truncated = true,
                                    )
                                )
                            } else {
                                Result.failure(IllegalStateException(lastError))
                            }
                        }
                        Log.i("VerdeAiClient", "Primary coding provider unavailable; falling back to default VerdeAI key.")
                    }
                }
            }

            val success = passResult ?: break
            merged = if (merged.isEmpty()) {
                success.text
            } else {
                mergeContinuationChunk(merged, success.text)
            }
            if (merged.length > MAX_PERSISTED_REPLY_CHARS) {
                merged = merged.take(MAX_PERSISTED_REPLY_CHARS)
                truncated = false
                break
            }
            truncated = success.truncated

            val canAutoContinue = truncated &&
                !isContinuation &&
                pass < MAX_AUTO_CONTINUES &&
                merged.length < AUTO_CONTINUE_STOP_CHARS
            if (!canAutoContinue) break

            pass++
            val basePrefix = merged.substringBefore(FOLLOWUPS_MARKER).trimEnd()
            merged = basePrefix
            currentHistory = history + listOf(
                VerdeAiMessage(role = "assistant", content = basePrefix, model = model.displayName),
                VerdeAiMessage(role = "user", content = CONTINUATION_USER_PROMPT, model = model.displayName),
            )
            Log.i("VerdeAiClient", "Reply hit token limit (${merged.length} chars); auto-continuing pass $pass/$MAX_AUTO_CONTINUES.")
        }

        val finalClean = merged.trim().take(MAX_PERSISTED_REPLY_CHARS)
        if (finalClean.isEmpty()) {
            Result.failure(IllegalStateException(lastError))
        } else {
            Result.success(VerdeAiCompletion(text = finalClean, truncated = truncated))
        }
    }

    private fun resolveTargets(
        mode: VerdeAiMode,
        effectiveModel: VerdeAiModel,
        hasImage: Boolean,
    ): List<ProviderTarget> {
        val defaultKey = apiKey()
        val codingKey = codingApiKey()
        val now = System.currentTimeMillis()
        return buildList {
            if (mode == VerdeAiMode.CODER && !hasImage && isValidKey(codingKey)) {
                val primaryTarget = ProviderTarget(
                    name = "coding_primary",
                    endpoint = codingEndpoint(),
                    apiKey = codingKey,
                    modelId = codingModelId(effectiveModel.id),
                    isCodingPrimary = true,
                )
                if (now >= codingKeyCooldownUntilMs || !isValidKey(defaultKey)) {
                    add(primaryTarget)
                }
            }
            if (isValidKey(defaultKey)) {
                add(
                    ProviderTarget(
                        name = "default",
                        endpoint = ENDPOINT,
                        apiKey = defaultKey,
                        modelId = effectiveModel.id,
                        isCodingPrimary = false,
                    )
                )
            }
        }
    }

    /**
     * Stitches a continuation chunk onto [existing] without duplicating overlapping text
     * or reopening an already-open fenced code block.
     */
    fun mergeContinuationChunk(existing: String, continuation: String): String {
        if (existing.isEmpty()) return continuation
        if (continuation.isEmpty()) return existing

        val base = existing.substringBefore(FOLLOWUPS_MARKER)
        var next = continuation

        // If the previous output is inside an unclosed triple-backtick fence and the model
        // accidentally starts the continuation with ```lang\n, strip that duplicate fence line.
        val fenceCount = Regex("```").findAll(base).count()
        val insideOpenFence = fenceCount % 2 == 1
        if (insideOpenFence) {
            val trimmedStart = next.trimStart('\r', '\n', ' ', '\t')
            if (trimmedStart.startsWith("```")) {
                val firstNewline = trimmedStart.indexOf('\n')
                if (firstNewline >= 0) {
                    val header = trimmedStart.substring(0, firstNewline).trim()
                    if (header.length <= 24) {
                        next = trimmedStart.substring(firstNewline + 1)
                    }
                }
            }
        }

        // Remove small suffix/prefix overlap if the model repeated the tail line(s)
        val maxOverlap = minOf(220, base.length, next.length)
        var overlap = 0
        for (len in maxOverlap downTo 14) {
            if (base.regionMatches(base.length - len, next, 0, len)) {
                overlap = len
                break
            }
        }
        if (overlap > 0) {
            next = next.substring(overlap)
        }
        if (next.isEmpty()) return base

        return base + next
    }

    private suspend fun executeStreamAttempt(
        target: ProviderTarget,
        payload: String,
        onDelta: suspend (String) -> Unit,
    ): StreamAttemptResult {
        var conn: HttpURLConnection? = null
        val accumulated = StringBuilder()
        var finishReason: String? = null
        return try {
            conn = (URL(target.endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Authorization", "Bearer ${target.apiKey}")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "text/event-stream, application/json")
            }

            conn.outputStream.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                out.flush()
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val quotaLike = isQuotaOrFallbackError(code, errBody)
                return StreamAttemptResult.Failure(
                    message = parseErrorMessage(code, errBody),
                    shouldFallback = quotaLike,
                    isQuotaError = quotaLike,
                )
            }

            val contentType = conn.contentType.orEmpty().lowercase()
            if (contentType.contains("text/event-stream")) {
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        currentCoroutineContext().ensureActive()
                        val raw = line?.trim().orEmpty()
                        if (!raw.startsWith("data:")) continue
                        val data = raw.removePrefix("data:").trim()
                        if (data == "[DONE]") break
                        if (data.isEmpty()) continue

                        val chunk = runCatching {
                            val obj = JSONObject(data)
                            val choice = obj.optJSONArray("choices")?.optJSONObject(0) ?: return@runCatching null
                            val fr = choice.optString("finish_reason", "")
                            if (fr.isNotEmpty() && fr != "null") {
                                finishReason = fr
                            }
                            choice.optJSONObject("delta")?.optString("content", "")
                        }.getOrNull().orEmpty()

                        if (chunk.isNotEmpty()) {
                            accumulated.append(chunk)
                            onDelta(accumulated.toString())
                        }
                    }
                }
            } else {
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val text = runCatching {
                    val obj = JSONObject(body)
                    val choice = obj.optJSONArray("choices")?.optJSONObject(0)
                    val fr = choice?.optString("finish_reason", "").orEmpty()
                    if (fr.isNotEmpty() && fr != "null") {
                        finishReason = fr
                    }
                    choice?.optJSONObject("message")?.optString("content", "").orEmpty()
                }.getOrDefault("")
                if (text.isNotEmpty()) {
                    accumulated.append(text)
                    onDelta(accumulated.toString())
                }
            }

            val finalReply = accumulated.toString()
            if (finalReply.isBlank()) {
                StreamAttemptResult.Failure(
                    message = "VerdeAI returned an empty response. Please try again.",
                    shouldFallback = true,
                    isQuotaError = false,
                )
            } else {
                StreamAttemptResult.Success(
                    text = finalReply.take(MAX_PERSISTED_REPLY_CHARS),
                    truncated = finishReason.equals("length", ignoreCase = true),
                )
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (_: Exception) {
            StreamAttemptResult.Failure(
                message = "Could not reach VerdeAI right now. Check your internet connection and try again.",
                // Never concatenate partial streamed output across providers
                shouldFallback = accumulated.isEmpty(),
                isQuotaError = false,
            )
        } finally {
            conn?.disconnect()
        }
    }

    private fun buildRequestBody(
        history: List<VerdeAiMessage>,
        modelId: String,
        mode: VerdeAiMode,
        personalMemories: List<String>,
        attachedImageDataUrl: String?,
        isContinuation: Boolean = false,
    ): String {
        val combinedSystem = "$SYSTEM_PROMPT${buildKnowledgeAddon()}${buildMemoryAddon(personalMemories)}\n\nMode: ${mode.label}\n${mode.systemAddon}"
        val hasImage = !attachedImageDataUrl.isNullOrBlank()
        val messagesJson = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", combinedSystem)
                }
            )
            val recent = history
                .filter { (it.content.isNotBlank() || !it.imageDataUrl.isNullOrBlank()) && (it.role == "user" || it.role == "assistant") }
                .takeLast(MAX_CONTEXT_MESSAGES)
            val lastAssistantIdx = if (isContinuation) recent.indexOfLast { it.role == "assistant" } else -1
            recent.forEachIndexed { idx, msg ->
                val isLatestUser = idx == recent.lastIndex && msg.role == "user"
                val textPart = when {
                    idx == lastAssistantIdx -> msg.content.takeLast(CONTINUE_ASSISTANT_CHAR_CAP)
                    isLatestUser -> msg.content.take(LATEST_MESSAGE_CHAR_CAP)
                    else -> msg.content.take(OLD_MESSAGE_CHAR_CAP)
                }.ifBlank {
                    if (isLatestUser && hasImage) "Please analyze this image in detail." else "[Attached image]"
                }
                if (isLatestUser && hasImage) {
                    val parts = JSONArray().apply {
                        put(JSONObject().apply {
                            put("type", "text")
                            put("text", textPart)
                        })
                        put(JSONObject().apply {
                            put("type", "image_url")
                            put("image_url", JSONObject().apply {
                                put("url", attachedImageDataUrl)
                            })
                        })
                    }
                    put(
                        JSONObject().apply {
                            put("role", msg.role)
                            put("content", parts)
                        }
                    )
                } else {
                    put(
                        JSONObject().apply {
                            put("role", msg.role)
                            put("content", textPart)
                        }
                    )
                }
            }
        }

        return JSONObject().apply {
            put("model", modelId)
            put("messages", messagesJson)
            put("stream", true)
            put("temperature", if (mode == VerdeAiMode.CODER || mode == VerdeAiMode.TRANSLATOR) 0.4 else 0.7)
            put("max_tokens", mode.maxTokens)
        }.toString()
    }

    private fun parseErrorMessage(code: Int, body: String): String {
        return when (code) {
            401, 403 -> "VerdeAI is temporarily unavailable. Please try again later."
            404 -> "verde-1.3 is temporarily unavailable. Please try again later."
            429 -> "VerdeAI is busy right now. Please wait a few seconds and try again."
            else -> "VerdeAI request failed. Please try again later."
        }
    }
}
