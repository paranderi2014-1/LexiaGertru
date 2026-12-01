package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lexiaDataStore: DataStore<Preferences> by preferencesDataStore(name = "lexiapy_prefs")

class ThemePreferencesRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val biometricKey = booleanPreferencesKey("biometric_lock_enabled")
    private val offlineSnapshotKey = booleanPreferencesKey("offline_pack_ready")

    val themeMode: Flow<ThemeMode> = context.lexiaDataStore.data.map { prefs ->
        val raw = prefs[themeKey] ?: ThemeMode.AUTO.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.AUTO
    }

    val biometricLockEnabled: Flow<Boolean> = context.lexiaDataStore.data.map { prefs ->
        prefs[biometricKey] ?: false
    }

    val offlinePackReady: Flow<Boolean> = context.lexiaDataStore.data.map { prefs ->
        prefs[offlineSnapshotKey] ?: true
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.lexiaDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun cycleThemeMode(current: ThemeMode): ThemeMode {
        val next = when (current) {
            ThemeMode.AUTO -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.AUTO
        }
        setThemeMode(next)
        return next
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.lexiaDataStore.edit { prefs ->
            prefs[biometricKey] = enabled
        }
    }
}
