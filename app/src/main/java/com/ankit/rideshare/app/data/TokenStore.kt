package com.ankit.rideshare.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.authDataStore by preferencesDataStore(name = "auth")

private val Context.cloudAuth by preferencesDataStore(name = "cloud_auth")

class TokenStore(context: Context, local: Boolean) {
    private val storage = if (local) context.authDataStore else context.cloudAuth

    private val tokenKey = stringPreferencesKey("token")
    private val roleKey = stringPreferencesKey("role")
    private val userIdKey = longPreferencesKey("user_id")

    suspend fun save(token: String, role: String, userId: Long) {
        storage.edit { prefs ->
            prefs[tokenKey] = token
            prefs[roleKey] = role
            prefs[userIdKey] = userId
        }
    }

    suspend fun token(): String? = storage.data.first()[tokenKey]

    suspend fun role(): String? = storage.data.first()[roleKey]

    suspend fun userId(): Long? = storage.data.first()[userIdKey]

    suspend fun clear() {
        storage.edit { it.clear() }
    }
}