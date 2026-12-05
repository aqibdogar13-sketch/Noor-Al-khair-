package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.localization.AppLanguage
import com.example.model.ConnectionMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "noor_al_khair_prefs")

data class StoredSettings(
    val language: AppLanguage = AppLanguage.EN,
    val darkMode: Boolean = false,
    val connectionMode: ConnectionMode = ConnectionMode.LOCAL_SANDBOX,
    val apiBaseUrl: String = DEFAULT_API_BASE_URL,
    val authToken: String? = null,
    val currentUserId: String? = null
)

const val DEFAULT_API_BASE_URL = "http://10.0.2.2:4000/"

class AppPreferences(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val CONNECTION_MODE = stringPreferencesKey("connection_mode")
        val API_BASE_URL = stringPreferencesKey("api_base_url")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val CURRENT_USER_ID = stringPreferencesKey("current_user_id")
    }

    val settingsFlow: Flow<StoredSettings> = context.dataStore.data.map { prefs ->
        val lang = if (prefs[Keys.LANGUAGE] == AppLanguage.AR.code) AppLanguage.AR else AppLanguage.EN
        val mode = if (prefs[Keys.CONNECTION_MODE] == ConnectionMode.REMOTE_API.name) {
            ConnectionMode.REMOTE_API
        } else {
            ConnectionMode.LOCAL_SANDBOX
        }
        val baseUrl = prefs[Keys.API_BASE_URL]?.takeIf { it.isNotBlank() } ?: DEFAULT_API_BASE_URL
        StoredSettings(
            language = lang,
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            connectionMode = mode,
            apiBaseUrl = baseUrl,
            authToken = prefs[Keys.AUTH_TOKEN],
            currentUserId = prefs[Keys.CURRENT_USER_ID]
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setConnectionMode(mode: ConnectionMode) {
        context.dataStore.edit { it[Keys.CONNECTION_MODE] = mode.name }
    }

    suspend fun setApiBaseUrl(url: String) {
        val normalized = normalizeUrl(url)
        context.dataStore.edit { it[Keys.API_BASE_URL] = normalized }
    }

    suspend fun saveSession(userId: String, token: String) {
        context.dataStore.edit {
            it[Keys.CURRENT_USER_ID] = userId
            it[Keys.AUTH_TOKEN] = token
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit {
            it.remove(Keys.CURRENT_USER_ID)
            it.remove(Keys.AUTH_TOKEN)
        }
    }

    companion object {
        fun normalizeUrl(raw: String): String {
            val trimmed = raw.trim().ifEmpty { DEFAULT_API_BASE_URL }
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
            val cleaned = withScheme.removeSuffix("/api/").removeSuffix("/api")
            return if (cleaned.endsWith("/")) cleaned else "$cleaned/"
        }
    }
}
