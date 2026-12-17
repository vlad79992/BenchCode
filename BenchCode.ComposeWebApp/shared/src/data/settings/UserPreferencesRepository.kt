package org.codebench.composewebapp.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {
    private object PreferencesKeys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    }

    val accessTokenFlow: Flow<String?> =
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.ACCESS_TOKEN]
        }

    val refreshTokenFlow: Flow<String?> =
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.REFRESH_TOKEN]
        }

    suspend fun saveTokens(accessToken: String, refreshToken: String?) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.ACCESS_TOKEN] = accessToken
            if (refreshToken == null) {
                preferences -= PreferencesKeys.REFRESH_TOKEN
            } else {
                preferences[PreferencesKeys.REFRESH_TOKEN] = refreshToken
            }
        }
    }

    suspend fun clearTokens() {
        dataStore.edit { preferences ->
            preferences -= PreferencesKeys.ACCESS_TOKEN
            preferences -= PreferencesKeys.REFRESH_TOKEN
        }
    }
}
