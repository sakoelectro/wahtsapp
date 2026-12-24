package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "multilink_prefs")

data class UserPrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val privacyModeEnabled: Boolean = false,
    val pinHash: String = "",
    val defaultCountryCode: String = "+33",
    val globalAutoSignature: Boolean = true,
    val webZoomPercent: Int = 100
) {
    val hasPinLock: Boolean get() = pinHash.isNotBlank()
}

class AppPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PRIVACY_MODE = booleanPreferencesKey("privacy_mode")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val DEFAULT_COUNTRY = stringPreferencesKey("default_country_code")
        val GLOBAL_AUTO_SIGNATURE = booleanPreferencesKey("global_auto_signature")
        val WEB_ZOOM_PERCENT = stringPreferencesKey("web_zoom_percent")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        UserPrefs(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.key),
            privacyModeEnabled = prefs[Keys.PRIVACY_MODE] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            defaultCountryCode = prefs[Keys.DEFAULT_COUNTRY] ?: "+33",
            globalAutoSignature = prefs[Keys.GLOBAL_AUTO_SIGNATURE] ?: true,
            webZoomPercent = prefs[Keys.WEB_ZOOM_PERCENT]?.toIntOrNull()?.coerceIn(60, 140) ?: 100
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setPrivacyMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRIVACY_MODE] = enabled }
    }

    suspend fun setPin(rawPin: String) {
        context.dataStore.edit {
            it[Keys.PIN_HASH] = if (rawPin.isBlank()) "" else hashPin(rawPin)
        }
    }

    fun verifyPin(rawPin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return true
        return hashPin(rawPin) == storedHash
    }

    suspend fun setDefaultCountryCode(code: String) {
        context.dataStore.edit { it[Keys.DEFAULT_COUNTRY] = code }
    }

    suspend fun setGlobalAutoSignature(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GLOBAL_AUTO_SIGNATURE] = enabled }
    }

    suspend fun setWebZoomPercent(percent: Int) {
        context.dataStore.edit { it[Keys.WEB_ZOOM_PERCENT] = percent.coerceIn(60, 140).toString() }
    }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("multilink_pin_salt_v1:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
