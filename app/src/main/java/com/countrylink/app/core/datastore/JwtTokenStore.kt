package com.countrylink.app.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.countrylink.app.core.security.TokenCipher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.tokenDataStore by preferencesDataStore(name = "countrylink_tokens")

/**
 * Persists the session securely: access/refresh tokens are stored encrypted with a
 * Keystore-held key. The device id is stable across logouts so the backend can keep
 * associating the installation with the same device.
 */
@Singleton
class JwtTokenStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cipher: TokenCipher
) {
    private val dataStore get() = context.tokenDataStore

    val accessToken: Flow<String?> = dataStore.data.map { readSecret(it, ACCESS_TOKEN) }
    val refreshToken: Flow<String?> = dataStore.data.map { readSecret(it, REFRESH_TOKEN) }
    val hasSession: Flow<Boolean> = accessToken.map { !it.isNullOrBlank() }
    val cachedUserJson: Flow<String?> = dataStore.data.map { it[USER_JSON] }
    val pushToken: Flow<String?> = dataStore.data.map { it[PUSH_TOKEN] }
    val rememberDevice: Flow<Boolean> = dataStore.data.map { it[REMEMBER_DEVICE] ?: false }

    suspend fun currentAccessToken(): String? = accessToken.first()
    suspend fun currentRefreshToken(): String? = refreshToken.first()

    suspend fun saveTokens(access: String, refresh: String) {
        dataStore.edit { prefs ->
            prefs[ACCESS_TOKEN] = cipher.encrypt(access)
            prefs[REFRESH_TOKEN] = cipher.encrypt(refresh)
        }
    }

    suspend fun saveUserJson(json: String) {
        dataStore.edit { it[USER_JSON] = json }
    }

    suspend fun savePushToken(token: String) {
        dataStore.edit { it[PUSH_TOKEN] = token }
    }

    suspend fun setRememberDevice(remember: Boolean) {
        dataStore.edit { it[REMEMBER_DEVICE] = remember }
    }

    /** Clears credentials but keeps the stable device id. */
    suspend fun clear() {
        dataStore.edit { prefs ->
            prefs.remove(ACCESS_TOKEN)
            prefs.remove(REFRESH_TOKEN)
            prefs.remove(USER_JSON)
        }
    }

    suspend fun deviceId(): String {
        val existing = dataStore.data.first()[DEVICE_ID]
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        dataStore.edit { it[DEVICE_ID] = generated }
        return generated
    }

    private fun readSecret(prefs: Preferences, key: Preferences.Key<String>): String? {
        val stored = prefs[key] ?: return null
        return cipher.decrypt(stored)
    }
}
