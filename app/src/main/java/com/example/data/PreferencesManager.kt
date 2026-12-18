package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.verdeDataStore by preferencesDataStore(name = "verdechat_prefs")

class PreferencesManager(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val wallpaperKey = stringPreferencesKey("wallpaper_id")
    private val readReceiptsKey = booleanPreferencesKey("read_receipts")

    val themePreference: Flow<ThemePreference> = context.verdeDataStore.data.map { prefs ->
        ThemePreference.fromRaw(prefs[themeKey])
    }

    val wallpaperId: Flow<String> = context.verdeDataStore.data.map { prefs ->
        prefs[wallpaperKey] ?: "doodle"
    }

    val readReceipts: Flow<Boolean> = context.verdeDataStore.data.map { prefs ->
        prefs[readReceiptsKey] ?: true
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.verdeDataStore.edit { it[themeKey] = theme.name }
    }

    suspend fun setWallpaperId(id: String) {
        context.verdeDataStore.edit { it[wallpaperKey] = id }
    }

    suspend fun setReadReceipts(enabled: Boolean) {
        context.verdeDataStore.edit { it[readReceiptsKey] = enabled }
    }
}
