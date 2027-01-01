package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.verdeDataStore by preferencesDataStore(name = "verdechat_prefs")

class PreferencesManager(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val wallpaperKey = stringPreferencesKey("wallpaper_id")
    private val accentColorKey = stringPreferencesKey("accent_color_id")
    private val layoutStyleKey = stringPreferencesKey("layout_style_id")
    private val customWallpaperPathKey = stringPreferencesKey("custom_wallpaper_path")
    private val wallpaperDimAlphaKey = floatPreferencesKey("wallpaper_dim_alpha")
    private val readReceiptsKey = booleanPreferencesKey("read_receipts")
    private val downloadedMediaIdsKey = stringSetPreferencesKey("downloaded_media_ids")
    private val chatWallpapersJsonKey = stringPreferencesKey("chat_wallpapers_json")
    private val appLockEnabledKey = booleanPreferencesKey("app_lock_enabled")
    private val appLockPinHashKey = stringPreferencesKey("app_lock_pin_hash")
    private val appLockUseBiometricKey = booleanPreferencesKey("app_lock_use_biometric")
    private val musicCountryCodeKey = stringPreferencesKey("music_country_code")
    private val backgroundNotificationsEnabledKey = booleanPreferencesKey("background_notifications_enabled")
    private val lockedChatIdsKey = stringSetPreferencesKey("locked_chat_ids")
    private val hideLockedChatsKey = booleanPreferencesKey("hide_locked_chats")
    private val lockedChatsSecretCodeHashKey = stringPreferencesKey("locked_chats_secret_code_hash")
    private val dismissedAnnouncementIdKey = stringPreferencesKey("dismissed_announcement_id")

    val themePreference: Flow<ThemePreference> = context.verdeDataStore.data.map { prefs ->
        ThemePreference.fromRaw(prefs[themeKey])
    }

    val wallpaperId: Flow<String> = context.verdeDataStore.data.map { prefs ->
        prefs[wallpaperKey] ?: "doodle"
    }

    val accentColorId: Flow<String> = context.verdeDataStore.data.map { prefs ->
        prefs[accentColorKey] ?: "emerald"
    }

    val layoutStyleId: Flow<String> = context.verdeDataStore.data.map { prefs ->
        prefs[layoutStyleKey] ?: "classic"
    }

    val customWallpaperPath: Flow<String?> = context.verdeDataStore.data.map { prefs ->
        prefs[customWallpaperPathKey]?.takeIf { it.isNotBlank() }
    }

    val wallpaperDimAlpha: Flow<Float> = context.verdeDataStore.data.map { prefs ->
        (prefs[wallpaperDimAlphaKey] ?: 0.12f).coerceIn(0f, 0.75f)
    }

    val readReceipts: Flow<Boolean> = context.verdeDataStore.data.map { prefs ->
        prefs[readReceiptsKey] ?: true
    }

    val downloadedMediaIds: Flow<Set<String>> = context.verdeDataStore.data.map { prefs ->
        prefs[downloadedMediaIdsKey] ?: emptySet()
    }

    val appLockEnabled: Flow<Boolean> = context.verdeDataStore.data.map { prefs ->
        prefs[appLockEnabledKey] ?: false
    }

    val appLockPinHash: Flow<String?> = context.verdeDataStore.data.map { prefs ->
        prefs[appLockPinHashKey]?.takeIf { it.isNotBlank() }
    }

    val appLockUseBiometric: Flow<Boolean> = context.verdeDataStore.data.map { prefs ->
        prefs[appLockUseBiometricKey] ?: false
    }

    val musicCountryCode: Flow<String?> = context.verdeDataStore.data.map { prefs ->
        prefs[musicCountryCodeKey]?.takeIf { it.length == 2 }
    }

    val backgroundNotificationsEnabled: Flow<Boolean> = context.verdeDataStore.data.map { prefs ->
        prefs[backgroundNotificationsEnabledKey] ?: true
    }

    val lockedChatIds: Flow<Set<String>> = context.verdeDataStore.data.map { prefs ->
        prefs[lockedChatIdsKey] ?: emptySet()
    }

    val hideLockedChats: Flow<Boolean> = context.verdeDataStore.data.map { prefs ->
        prefs[hideLockedChatsKey] ?: false
    }

    val lockedChatsSecretCodeHash: Flow<String?> = context.verdeDataStore.data.map { prefs ->
        prefs[lockedChatsSecretCodeHashKey]?.takeIf { it.isNotBlank() }
    }

    val dismissedAnnouncementId: Flow<String?> = context.verdeDataStore.data.map { prefs ->
        prefs[dismissedAnnouncementIdKey]?.takeIf { it.isNotBlank() }
    }


    val chatWallpapers: Flow<Map<String, String>> = context.verdeDataStore.data.map { prefs ->
        val raw = prefs[chatWallpapersJsonKey].orEmpty()
        if (raw.isBlank()) {
            emptyMap()
        } else {
            try {
                val obj = JSONObject(raw)
                buildMap {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = obj.optString(k)
                        if (v.isNotBlank()) put(k, v)
                    }
                }
            } catch (_: Exception) {
                emptyMap()
            }
        }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.verdeDataStore.edit { it[themeKey] = theme.name }
    }

    suspend fun setWallpaperId(id: String) {
        context.verdeDataStore.edit { it[wallpaperKey] = id }
    }

    suspend fun setAccentColorId(id: String) {
        context.verdeDataStore.edit { it[accentColorKey] = id }
    }

    suspend fun setLayoutStyleId(id: String) {
        context.verdeDataStore.edit { it[layoutStyleKey] = id }
    }

    suspend fun setCustomWallpaperPath(path: String?) {
        context.verdeDataStore.edit { prefs ->
            if (path.isNullOrBlank()) prefs.remove(customWallpaperPathKey)
            else prefs[customWallpaperPathKey] = path
        }
    }

    suspend fun setWallpaperDimAlpha(alpha: Float) {
        context.verdeDataStore.edit { it[wallpaperDimAlphaKey] = alpha.coerceIn(0f, 0.75f) }
    }

    suspend fun setReadReceipts(enabled: Boolean) {
        context.verdeDataStore.edit { it[readReceiptsKey] = enabled }
    }

    suspend fun setAppLockPin(pin: String, enableBiometric: Boolean? = null) {
        val hash = hashPin(pin)
        context.verdeDataStore.edit { prefs ->
            prefs[appLockEnabledKey] = true
            prefs[appLockPinHashKey] = hash
            if (enableBiometric != null) {
                prefs[appLockUseBiometricKey] = enableBiometric
            }
        }
    }

    suspend fun setAppLockUseBiometric(enabled: Boolean) {
        context.verdeDataStore.edit { it[appLockUseBiometricKey] = enabled }
    }

    suspend fun clearAppLock() {
        context.verdeDataStore.edit { prefs ->
            prefs[appLockEnabledKey] = false
            prefs.remove(appLockPinHashKey)
            prefs[appLockUseBiometricKey] = false
        }
    }

    suspend fun setMusicCountryCode(code: String?) {
        context.verdeDataStore.edit { prefs ->
            val clean = code?.trim()?.uppercase()
            if (clean.isNullOrBlank() || clean.length != 2) {
                prefs.remove(musicCountryCodeKey)
            } else {
                prefs[musicCountryCodeKey] = clean
            }
        }
    }

    suspend fun setBackgroundNotificationsEnabled(enabled: Boolean) {
        context.verdeDataStore.edit { it[backgroundNotificationsEnabledKey] = enabled }
    }

    suspend fun setChatLocked(chatId: String, locked: Boolean) {
        if (chatId.isBlank()) return
        context.verdeDataStore.edit { prefs ->
            val current = prefs[lockedChatIdsKey] ?: emptySet()
            prefs[lockedChatIdsKey] = if (locked) current + chatId else current - chatId
        }
    }

    suspend fun clearLockedChats() {
        context.verdeDataStore.edit { it.remove(lockedChatIdsKey) }
    }

    suspend fun setHideLockedChats(hidden: Boolean) {
        context.verdeDataStore.edit { prefs ->
            prefs[hideLockedChatsKey] = hidden
        }
    }

    suspend fun setLockedChatsSecretCode(code: String, hideNow: Boolean? = null) {
        val clean = code.trim()
        if (clean.isEmpty()) return
        val hash = hashSecretCode(clean)
        context.verdeDataStore.edit { prefs ->
            prefs[lockedChatsSecretCodeHashKey] = hash
            if (hideNow != null) {
                prefs[hideLockedChatsKey] = hideNow
            }
        }
    }

    suspend fun clearLockedChatsSecretCode() {
        context.verdeDataStore.edit { prefs ->
            prefs.remove(lockedChatsSecretCodeHashKey)
            prefs[hideLockedChatsKey] = false
        }
    }

    suspend fun setDismissedAnnouncementId(id: String) {
        context.verdeDataStore.edit { prefs ->
            if (id.isBlank()) prefs.remove(dismissedAnnouncementIdKey)
            else prefs[dismissedAnnouncementIdKey] = id
        }
    }


    suspend fun markMediaDownloaded(messageId: String) {
        if (messageId.isBlank()) return
        context.verdeDataStore.edit { prefs ->
            val current = prefs[downloadedMediaIdsKey] ?: emptySet()
            prefs[downloadedMediaIdsKey] = current + messageId
        }
    }

    suspend fun setChatWallpaper(chatId: String, wallpaperId: String?) {
        context.verdeDataStore.edit { prefs ->
            val existing = try {
                val raw = prefs[chatWallpapersJsonKey].orEmpty()
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            } catch (_: Exception) {
                JSONObject()
            }
            if (wallpaperId.isNullOrBlank()) {
                existing.remove(chatId)
            } else {
                existing.put(chatId, wallpaperId)
            }
            prefs[chatWallpapersJsonKey] = existing.toString()
        }
    }

    companion object {
        fun hashPin(pin: String): String {
            val salt = "verdechat_pin_v1:"
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest((salt + pin).toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun verifyPin(pin: String, storedHash: String?): Boolean {
            if (storedHash.isNullOrBlank() || pin.isBlank()) return false
            return hashPin(pin) == storedHash
        }

        fun hashSecretCode(code: String): String {
            val salt = "verdechat_secret_v1:"
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest((salt + code.trim()).toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun verifySecretCode(input: String, storedHash: String?): Boolean {
            val clean = input.trim()
            if (storedHash.isNullOrBlank() || clean.isEmpty()) return false
            return hashSecretCode(clean) == storedHash
        }
    }
}
