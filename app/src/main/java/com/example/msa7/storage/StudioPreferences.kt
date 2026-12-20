package com.example.msa7.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.msa7.core.AiDirectorMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "msa7_prefs")

data class StudioSettings(
    val darkMode: Boolean = true,
    val arabicRtl: Boolean = false,
    val defaultFps: Int = 24,
    val autosaveEnabled: Boolean = true,
    val aiModelName: String = "gemini-4-hydrogen",
    val aiDirectorMode: AiDirectorMode = AiDirectorMode.ASSISTED,
    val lowMemoryPreview: Boolean = false
)

class StudioPreferences(private val context: Context) {

    private val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
    private val KEY_ARABIC = booleanPreferencesKey("arabic_rtl")
    private val KEY_FPS = intPreferencesKey("default_fps")
    private val KEY_AUTOSAVE = booleanPreferencesKey("autosave")
    private val KEY_AI_MODEL = stringPreferencesKey("ai_model")
    private val KEY_AI_MODE = stringPreferencesKey("ai_mode")
    private val KEY_LOW_MEM = booleanPreferencesKey("low_mem_preview")

    val settings: Flow<StudioSettings> = context.studioDataStore.data.map { p ->
        StudioSettings(
            darkMode = p[KEY_DARK_MODE] ?: true,
            arabicRtl = p[KEY_ARABIC] ?: false,
            defaultFps = p[KEY_FPS] ?: 24,
            autosaveEnabled = p[KEY_AUTOSAVE] ?: true,
            aiModelName = p[KEY_AI_MODEL] ?: "gemini-4-hydrogen",
            aiDirectorMode = runCatching {
                AiDirectorMode.valueOf(p[KEY_AI_MODE] ?: AiDirectorMode.ASSISTED.name)
            }.getOrDefault(AiDirectorMode.ASSISTED),
            lowMemoryPreview = p[KEY_LOW_MEM] ?: false
        )
    }

    suspend fun setDarkMode(v: Boolean) { context.studioDataStore.edit { it[KEY_DARK_MODE] = v } }
    suspend fun setArabicRtl(v: Boolean) { context.studioDataStore.edit { it[KEY_ARABIC] = v } }
    suspend fun setDefaultFps(v: Int) { context.studioDataStore.edit { it[KEY_FPS] = v } }
    suspend fun setAutosave(v: Boolean) { context.studioDataStore.edit { it[KEY_AUTOSAVE] = v } }
    suspend fun setAiModel(v: String) { context.studioDataStore.edit { it[KEY_AI_MODEL] = v } }
    suspend fun setAiDirectorMode(v: AiDirectorMode) { context.studioDataStore.edit { it[KEY_AI_MODE] = v.name } }
    suspend fun setLowMemoryPreview(v: Boolean) { context.studioDataStore.edit { it[KEY_LOW_MEM] = v } }
}
