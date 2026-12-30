package com.nandohypesoft.vibecast.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val PROFILES = stringPreferencesKey("radio_profiles")
        val SELECTED_ID = stringPreferencesKey("selected_profile_id")
        val PLAYLIST = stringPreferencesKey("playlist_uris")
        val VIGNETTES = stringPreferencesKey("vignette_uris")
        val AD_FREE_EXPIRATION = longPreferencesKey("ad_free_expiration_time")
        val LAST_INTERSTITIAL_TIME = longPreferencesKey("last_interstitial_time")
        val IS_ADMIN = booleanPreferencesKey("is_admin_access")
        val DEVICE_ID = stringPreferencesKey("device_unique_id")
        val LAST_SEEN_WHATS_NEW_VERSION = intPreferencesKey("last_seen_whats_new_version")
        val MISSION_COMPLETION_0 = longPreferencesKey("mission_completion_0")
        val MISSION_COMPLETION_1 = longPreferencesKey("mission_completion_1")
        val MISSION_COMPLETION_2 = longPreferencesKey("mission_completion_2")
        val MISSION_COMPLETION_3 = longPreferencesKey("mission_completion_3")
        val MISSION_STREAK = intPreferencesKey("mission_streak_count")
        val MISSION_LAST_DATE = longPreferencesKey("mission_last_completion_date")
    }

    val deviceIdFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[Keys.DEVICE_ID] ?: run {
            // Usa o ANDROID_ID do sistema, que é persistente ao aparelho
            val androidId = android.provider.Settings.Secure.getString(
                context.contentResolver, 
                android.provider.Settings.Secure.ANDROID_ID
            ) ?: java.util.UUID.randomUUID().toString().substring(0, 8)
            
            val finalId = androidId.take(8).uppercase()
            finalId
        }
    }

    suspend fun saveDeviceId(id: String) {
        context.dataStore.edit { preferences ->
            preferences[Keys.DEVICE_ID] = id
        }
    }

    val adFreeExpirationFlow: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[Keys.AD_FREE_EXPIRATION] ?: 0L
    }

    val lastInterstitialTimeFlow: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[Keys.LAST_INTERSTITIAL_TIME] ?: 0L
    }

    val isAdminFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[Keys.IS_ADMIN] ?: false
    }

    suspend fun setAdFreeExpiration(timestamp: Long) {
        context.dataStore.edit { preferences ->
            preferences[Keys.AD_FREE_EXPIRATION] = timestamp
        }
    }

    suspend fun setLastInterstitialTime(timestamp: Long) {
        context.dataStore.edit { preferences ->
            preferences[Keys.LAST_INTERSTITIAL_TIME] = timestamp
        }
    }

    suspend fun setAdminStatus(isAdmin: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[Keys.IS_ADMIN] = isAdmin
        }
    }

    fun getMissionCompletionFlow(index: Int): Flow<Long> {
        val key = when (index) {
            0 -> Keys.MISSION_COMPLETION_0
            1 -> Keys.MISSION_COMPLETION_1
            2 -> Keys.MISSION_COMPLETION_2
            3 -> Keys.MISSION_COMPLETION_3
            else -> return kotlinx.coroutines.flow.flowOf(0L)
        }
        return context.dataStore.data.map { prefs -> prefs[key] ?: 0L }
    }

    suspend fun setMissionCompletionTime(index: Int, time: Long) {
        val key = when (index) {
            0 -> Keys.MISSION_COMPLETION_0
            1 -> Keys.MISSION_COMPLETION_1
            2 -> Keys.MISSION_COMPLETION_2
            3 -> Keys.MISSION_COMPLETION_3
            else -> return
        }
        context.dataStore.edit { prefs -> prefs[key] = time }
        updateStreak()
    }

    val streakFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.MISSION_STREAK] ?: 0
    }

    private suspend fun updateStreak() {
        context.dataStore.edit { prefs ->
            val lastDate = prefs[Keys.MISSION_LAST_DATE] ?: 0L
            val currentStreak = prefs[Keys.MISSION_STREAK] ?: 0

            val calToday = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val todayMidnight = calToday.timeInMillis

            val calLast = java.util.Calendar.getInstance().apply {
                timeInMillis = lastDate
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val lastMidnight = calLast.timeInMillis

            val diffDays = ((todayMidnight - lastMidnight) / (1000 * 60 * 60 * 24)).toInt()

            when (diffDays) {
                0 -> { }
                1 -> { prefs[Keys.MISSION_STREAK] = currentStreak + 1 }
                else -> { prefs[Keys.MISSION_STREAK] = maxOf(1, currentStreak + 1) } // Se for primeira vez ou reinício
            }
            prefs[Keys.MISSION_LAST_DATE] = System.currentTimeMillis()
        }
    }

    val lastSeenWhatsNewVersionFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[Keys.LAST_SEEN_WHATS_NEW_VERSION] ?: 0
    }

    suspend fun saveLastSeenWhatsNewVersion(version: Int) {
        context.dataStore.edit { preferences ->
            preferences[Keys.LAST_SEEN_WHATS_NEW_VERSION] = version
        }
    }

    // ... (restante do código da playlist e perfis mantido internamente)
    val playlistFlow: Flow<List<String>> = context.dataStore.data.map { preferences ->
        val json = preferences[Keys.PLAYLIST] ?: "[]"
        try { Json.decodeFromString<List<String>>(json) } catch (e: Exception) { emptyList() }
    }
    val vignettesFlow: Flow<List<String?>> = context.dataStore.data.map { preferences ->
        val json = preferences[Keys.VIGNETTES] ?: "[null, null, null, null, null]"
        try { Json.decodeFromString<List<String?>>(json) } catch (e: Exception) { List(5) { null } }
    }
    suspend fun savePlaylist(uris: List<String>) {
        context.dataStore.edit { preferences -> preferences[Keys.PLAYLIST] = Json.encodeToString(uris) }
    }
    suspend fun saveVignettes(uris: List<String?>) {
        context.dataStore.edit { preferences -> preferences[Keys.VIGNETTES] = Json.encodeToString(uris) }
    }
    val profilesFlow: Flow<List<StreamConfig>> = context.dataStore.data.map { preferences ->
        val json = preferences[Keys.PROFILES] ?: "[]"
        try { Json.decodeFromString<List<StreamConfig>>(json) } catch (e: Exception) { emptyList() }
    }
    val selectedProfileIdFlow: Flow<String?> = context.dataStore.data.map { preferences -> preferences[Keys.SELECTED_ID] }
    suspend fun saveProfiles(profiles: List<StreamConfig>) {
        context.dataStore.edit { preferences -> preferences[Keys.PROFILES] = Json.encodeToString(profiles) }
    }
    suspend fun selectProfile(id: String) {
        context.dataStore.edit { preferences -> preferences[Keys.SELECTED_ID] = id }
    }
}
