package com.stopscroll.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "stopscroll_preferences")

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object PreferencesKeys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DAILY_SOCIAL_LIMIT_MINUTES = intPreferencesKey("daily_social_limit_minutes")
        val PREFERRED_FOCUS_DURATION_MINUTES = intPreferencesKey("preferred_focus_duration_minutes")
        val BLOCKING_INTENSITY = stringPreferencesKey("blocking_intensity") // "GENTLE", "INTENTIONAL_PAUSE", "STRICT"
        val INTENTIONAL_DELAY_SECONDS = intPreferencesKey("intentional_delay_seconds")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_HOURS_START = stringPreferencesKey("quiet_hours_start") // e.g. "22:00"
        val QUIET_HOURS_END = stringPreferencesKey("quiet_hours_end") // e.g. "07:00"
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DAILY_SUMMARY_TIME = stringPreferencesKey("daily_summary_time") // "21:00"
        val CURRENT_FOCUS_START_TIME = longPreferencesKey("current_focus_start_time")
        val CURRENT_FOCUS_DURATION_MINUTES = intPreferencesKey("current_focus_duration_minutes")
        val IS_FOCUS_ACTIVE = booleanPreferencesKey("is_focus_active")
        val CUSTOM_FOCUS_PRESETS = stringPreferencesKey("custom_focus_presets")
        val UNINSTALL_PROTECTION_ENABLED = booleanPreferencesKey("uninstall_protection_enabled")
        val UNINSTALL_UNLOCK_REQUESTED_AT = longPreferencesKey("uninstall_unlock_requested_at")
    }

    val isOnboardingCompleted: Flow<Boolean> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.ONBOARDING_COMPLETED] ?: false }

    val dailySocialLimitMinutes: Flow<Int> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.DAILY_SOCIAL_LIMIT_MINUTES] ?: 60 }

    val preferredFocusDuration: Flow<Int> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.PREFERRED_FOCUS_DURATION_MINUTES] ?: 25 }

    val blockingIntensity: Flow<String> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.BLOCKING_INTENSITY] ?: "INTENTIONAL_PAUSE" }

    val intentionalDelaySeconds: Flow<Int> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.INTENTIONAL_DELAY_SECONDS] ?: 10 }

    val quietHoursEnabled: Flow<Boolean> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.QUIET_HOURS_ENABLED] ?: false }

    val quietHoursStart: Flow<String> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.QUIET_HOURS_START] ?: "22:00" }

    val quietHoursEnd: Flow<String> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.QUIET_HOURS_END] ?: "07:00" }

    val isDarkTheme: Flow<Boolean?> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.DARK_THEME] }

    val notificationsEnabled: Flow<Boolean> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.NOTIFICATIONS_ENABLED] ?: true }

    val uninstallProtectionEnabled: Flow<Boolean> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.UNINSTALL_PROTECTION_ENABLED] ?: true }

    val uninstallUnlockRequestedAt: Flow<Long> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.UNINSTALL_UNLOCK_REQUESTED_AT] ?: 0L }

    val isFocusActive: Flow<Boolean> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.IS_FOCUS_ACTIVE] ?: false }

    val currentFocusStartTime: Flow<Long> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.CURRENT_FOCUS_START_TIME] ?: 0L }

    val currentFocusDurationMinutes: Flow<Int> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { it[PreferencesKeys.CURRENT_FOCUS_DURATION_MINUTES] ?: 25 }

    val focusPresets: Flow<List<Int>> = context.dataStore.data
        .catch { emitEmptyPreferences(it) }
        .map { prefs ->
            val raw = prefs[PreferencesKeys.CUSTOM_FOCUS_PRESETS]
            if (raw.isNullOrBlank()) {
                listOf(15, 25, 45, 60)
            } else {
                raw.split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                    .filter { it in 1..180 }
                    .distinct()
                    .sorted()
                    .ifEmpty { listOf(15, 25, 45, 60) }
            }
        }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setDailySocialLimit(minutes: Int) {
        context.dataStore.edit { it[PreferencesKeys.DAILY_SOCIAL_LIMIT_MINUTES] = minutes }
    }

    suspend fun setPreferredFocusDuration(minutes: Int) {
        context.dataStore.edit { it[PreferencesKeys.PREFERRED_FOCUS_DURATION_MINUTES] = minutes }
    }

    suspend fun setBlockingIntensity(intensity: String) {
        context.dataStore.edit { it[PreferencesKeys.BLOCKING_INTENSITY] = intensity }
    }

    suspend fun setIntentionalDelay(seconds: Int) {
        context.dataStore.edit { it[PreferencesKeys.INTENTIONAL_DELAY_SECONDS] = seconds }
    }

    suspend fun setQuietHours(enabled: Boolean, start: String, end: String) {
        context.dataStore.edit {
            it[PreferencesKeys.QUIET_HOURS_ENABLED] = enabled
            it[PreferencesKeys.QUIET_HOURS_START] = start
            it[PreferencesKeys.QUIET_HOURS_END] = end
        }
    }

    suspend fun setDarkTheme(enabled: Boolean?) {
        context.dataStore.edit {
            if (enabled == null) {
                it.remove(PreferencesKeys.DARK_THEME)
            } else {
                it[PreferencesKeys.DARK_THEME] = enabled
            }
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setUninstallProtectionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.UNINSTALL_PROTECTION_ENABLED] = enabled }
    }

    suspend fun setUninstallUnlockRequestedAt(timestampMs: Long) {
        context.dataStore.edit { it[PreferencesKeys.UNINSTALL_UNLOCK_REQUESTED_AT] = timestampMs }
    }

    suspend fun startFocusSession(startTime: Long, durationMinutes: Int) {
        context.dataStore.edit {
            it[PreferencesKeys.IS_FOCUS_ACTIVE] = true
            it[PreferencesKeys.CURRENT_FOCUS_START_TIME] = startTime
            it[PreferencesKeys.CURRENT_FOCUS_DURATION_MINUTES] = durationMinutes
        }
    }

    suspend fun stopFocusSession() {
        context.dataStore.edit {
            it[PreferencesKeys.IS_FOCUS_ACTIVE] = false
            it[PreferencesKeys.CURRENT_FOCUS_START_TIME] = 0L
        }
    }

    suspend fun addCustomFocusPreset(minutes: Int) {
        val clamped = minutes.coerceIn(1, 180)
        context.dataStore.edit { prefs ->
            val current = prefs[PreferencesKeys.CUSTOM_FOCUS_PRESETS]
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.toMutableSet()
                ?: mutableSetOf(15, 25, 45, 60)
            current.add(clamped)
            prefs[PreferencesKeys.CUSTOM_FOCUS_PRESETS] = current.sorted().joinToString(",")
        }
    }

    suspend fun removeCustomFocusPreset(minutes: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[PreferencesKeys.CUSTOM_FOCUS_PRESETS]
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.toMutableSet()
                ?: mutableSetOf(15, 25, 45, 60)
            if (current.size > 1) {
                current.remove(minutes)
                prefs[PreferencesKeys.CUSTOM_FOCUS_PRESETS] = current.sorted().joinToString(",")
            }
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }

    private fun emitEmptyPreferences(exception: Throwable) {
        if (exception is IOException) {
            // handle error
        } else {
            throw exception
        }
    }
}
