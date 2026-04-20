package com.hollidayhq.openclaw.gateway

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "openclaw_settings")

class SettingsManager(private val context: Context) {
    companion object {
        val GATEWAY_URL = stringPreferencesKey("gateway_url")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val ACTIVE_SESSION = stringPreferencesKey("active_session")
    }

    val gatewayUrl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[GATEWAY_URL] ?: "ws://100.68.222.2:18789"
    }

    val authToken: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[AUTH_TOKEN] ?: ""
    }

    val activeSession: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[ACTIVE_SESSION] ?: ""
    }

    suspend fun saveGatewayUrl(url: String) {
        context.dataStore.edit { it[GATEWAY_URL] = url }
    }

    suspend fun saveAuthToken(token: String) {
        context.dataStore.edit { it[AUTH_TOKEN] = token }
    }

    suspend fun saveActiveSession(key: String) {
        context.dataStore.edit { it[ACTIVE_SESSION] = key }
    }
}
