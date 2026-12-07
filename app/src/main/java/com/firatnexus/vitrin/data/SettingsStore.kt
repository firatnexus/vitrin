package com.firatnexus.vitrin.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

enum class ThemeMode { System, Light, Dark }

/** Colour palettes (each has a dark and a matching light variant). Default: Ink. */
enum class PaletteId { Cocoa, Ink, Oled, Forest, Graphite }
enum class MotionMode { System, Reduced, Full }

data class Settings(
    val theme: ThemeMode = ThemeMode.System,
    val palette: PaletteId = PaletteId.Ink,
    val motion: MotionMode = MotionMode.System,
    val intervalHours: Int = 12,
    val lastCheck: Long = 0,
    /** Count pre-releases (rc, beta…) as updates. Off by default. */
    val includePre: Boolean = false,
)

class SettingsStore(private val context: Context) {
    private val kTheme = stringPreferencesKey("theme")
    private val kPalette = stringPreferencesKey("palette")
    private val kMotion = stringPreferencesKey("motion")
    private val kInterval = intPreferencesKey("interval_hours")
    private val kNotified = stringSetPreferencesKey("notified")
    private val kLastCheck = longPreferencesKey("last_check")
    private val kPre = androidx.datastore.preferences.core.booleanPreferencesKey("include_pre")

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            theme = p[kTheme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.System,
            palette = p[kPalette]?.let { runCatching { PaletteId.valueOf(it) }.getOrNull() } ?: PaletteId.Ink,
            motion = p[kMotion]?.let { runCatching { MotionMode.valueOf(it) }.getOrNull() } ?: MotionMode.System,
            intervalHours = p[kInterval] ?: 12,
            lastCheck = p[kLastCheck] ?: 0,
            includePre = p[kPre] ?: false,
        )
    }

    suspend fun current(): Settings = settings.first()
    suspend fun setTheme(m: ThemeMode) = context.dataStore.edit { it[kTheme] = m.name }
    suspend fun setPalette(p: PaletteId) = context.dataStore.edit { it[kPalette] = p.name }
    suspend fun setMotion(m: MotionMode) = context.dataStore.edit { it[kMotion] = m.name }
    suspend fun setInterval(h: Int) = context.dataStore.edit { it[kInterval] = h }
    suspend fun setIncludePre(v: Boolean) = context.dataStore.edit { it[kPre] = v }
    suspend fun setLastCheck(t: Long) = context.dataStore.edit { it[kLastCheck] = t }

    suspend fun notified(): Set<String> = context.dataStore.data.first()[kNotified] ?: emptySet()
    suspend fun addNotified(keys: Collection<String>) = context.dataStore.edit {
        it[kNotified] = ((it[kNotified] ?: emptySet()) + keys).toList().takeLast(300).toSet()
    }
    suspend fun clearAll() = context.dataStore.edit { it.clear() }
}
