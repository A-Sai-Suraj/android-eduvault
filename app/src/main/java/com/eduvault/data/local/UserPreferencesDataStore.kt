package com.eduvault.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.eduvault.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "eduvault_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultSemesterKey: String = "semester_4",
    val showLabsInExplore: Boolean = true,
    val apiBaseUrl: String = "http://10.0.2.2:8000/",
    val lastSyncAt: Long = 0L,
    val lastSyncStatus: String = "Bundled offline catalog (R25 CSE)",
)

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_SEMESTER_KEY = stringPreferencesKey("default_semester_key")
        val SHOW_LABS = booleanPreferencesKey("show_labs_in_explore")
        val API_BASE_URL = stringPreferencesKey("api_base_url")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM)
        UserPreferences(
            themeMode = themeMode,
            defaultSemesterKey = prefs[Keys.DEFAULT_SEMESTER_KEY] ?: "semester_4",
            showLabsInExplore = prefs[Keys.SHOW_LABS] ?: true,
            apiBaseUrl = prefs[Keys.API_BASE_URL] ?: "http://10.0.2.2:8000/",
            lastSyncAt = prefs[Keys.LAST_SYNC_AT] ?: 0L,
            lastSyncStatus = prefs[Keys.LAST_SYNC_STATUS] ?: "Bundled offline catalog (R25 CSE)",
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultSemesterKey(semesterKey: String) {
        context.dataStore.edit { it[Keys.DEFAULT_SEMESTER_KEY] = semesterKey }
    }

    suspend fun setShowLabsInExplore(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_LABS] = show }
    }

    suspend fun setApiBaseUrl(url: String) {
        val normalized = url.trim().let { if (it.endsWith("/")) it else "$it/" }
        context.dataStore.edit { it[Keys.API_BASE_URL] = normalized }
    }

    suspend fun updateSyncStatus(timestamp: Long, status: String) {
        context.dataStore.edit {
            it[Keys.LAST_SYNC_AT] = timestamp
            it[Keys.LAST_SYNC_STATUS] = status
        }
    }
}
