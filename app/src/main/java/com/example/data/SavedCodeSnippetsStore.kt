package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class SavedCodeSnippet(
    val id: String,
    val title: String,
    val language: String,
    val code: String,
    val savedAtMillis: Long,
)

/**
 * Device-local store for saved VerdeAI code previews & interactive HTML snippets.
 * Stored privately in app SharedPreferences as a capped JSON array.
 */
object SavedCodeSnippetsStore {
    private const val PREFS_NAME = "verde_saved_code_snippets"
    private const val KEY_SNIPPETS = "snippets_json"
    private const val MAX_SNIPPETS = 50
    private const val MAX_CODE_CHARS = 32_000
    private const val EXPORT_DIR_NAME = "verde_code_snippets"

    private val TITLE_REGEX = Regex("(?is)<title[^>]*>(.*?)</title>")
    private val UNSAFE_FILE_CHARS = Regex("[^a-zA-Z0-9_-]+")

    fun getAll(context: Context): List<SavedCodeSnippet> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SNIPPETS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val code = obj.optString("code")
                    if (id.isBlank() || code.isBlank()) continue
                    add(
                        SavedCodeSnippet(
                            id = id,
                            title = obj.optString("title").ifBlank { "Untitled Snippet" },
                            language = obj.optString("language").ifBlank { "html" },
                            code = code,
                            savedAtMillis = obj.optLong("savedAtMillis", 0L),
                        )
                    )
                }
            }.sortedByDescending { it.savedAtMillis }
        }.getOrDefault(emptyList())
    }

    fun save(
        context: Context,
        title: String,
        language: String,
        code: String,
    ): SavedCodeSnippet {
        val cleanTitle = title.trim().ifBlank { suggestTitle(language, code) }.take(60)
        val cleanLang = language.trim().ifBlank { "html" }.lowercase().take(20)
        val cleanCode = code.take(MAX_CODE_CHARS)
        val snippet = SavedCodeSnippet(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            language = cleanLang,
            code = cleanCode,
            savedAtMillis = System.currentTimeMillis(),
        )
        val existing = getAll(context)
            .filterNot { it.language == cleanLang && it.code == cleanCode }
        val updated = (listOf(snippet) + existing).take(MAX_SNIPPETS)
        persist(context, updated)
        return snippet
    }

    fun delete(context: Context, snippetId: String): List<SavedCodeSnippet> {
        val updated = getAll(context).filterNot { it.id == snippetId }
        persist(context, updated)
        return updated
    }

    fun clearAll(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SNIPPETS)
            .apply()
        runCatching {
            File(context.cacheDir, EXPORT_DIR_NAME).deleteRecursively()
        }
    }

    fun suggestTitle(language: String, code: String): String {
        val htmlTitle = TITLE_REGEX.find(code)?.groupValues?.getOrNull(1)
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.take(48)
        if (!htmlTitle.isNullOrBlank()) return htmlTitle
        val lang = language.trim().lowercase().substringBefore(' ')
        return when (lang) {
            "html", "htm", "xhtml" -> "HTML App"
            "svg" -> "SVG Graphic"
            "css" -> "CSS Style"
            "js", "javascript", "mjs" -> "JavaScript Snippet"
            else -> "Code Snippet"
        }
    }

    /**
     * Writes the self-contained preview HTML into the app cache directory and
     * launches the Android share sheet via FileProvider.
     */
    fun shareSnippetAsHtmlFile(
        context: Context,
        title: String,
        wrappedHtml: String,
    ): Result<Unit> = runCatching {
        val exportDir = File(context.cacheDir, EXPORT_DIR_NAME).apply { mkdirs() }
        // Clean old exports to keep cache small
        exportDir.listFiles()?.forEach { old ->
            if (System.currentTimeMillis() - old.lastModified() > 24 * 60 * 60 * 1000L) {
                runCatching { old.delete() }
            }
        }
        val slug = title.trim()
            .lowercase()
            .replace(UNSAFE_FILE_CHARS, "_")
            .trim('_')
            .take(40)
            .ifBlank { "verde_snippet" }
        val file = File(exportDir, "$slug.html")
        file.writeText(wrappedHtml, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "VerdeAI Code Snippet" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share HTML snippet").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun persist(context: Context, items: List<SavedCodeSnippet>) {
        val array = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("language", item.language)
                put("code", item.code)
                put("savedAtMillis", item.savedAtMillis)
            }
            array.put(obj)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SNIPPETS, array.toString())
            .apply()
    }
}
