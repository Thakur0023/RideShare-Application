package com.ankit.rideshare.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.authDataStore by preferencesDataStore(name = "auth")

class TokenStore(private val context: Context) {

    private val tokenKey = stringPreferencesKey("token")
    private val roleKey = stringPreferencesKey("role")
    private val userIdKey = longPreferencesKey("user_id")

    suspend fun save(token: String, role: String, userId: Long) {
        context.authDataStore.edit { prefs ->
            prefs[tokenKey] = token
            prefs[roleKey] = role
            prefs[userIdKey] = userId
        }
    }

    suspend fun token(): String? = context.authDataStore.data.first()[tokenKey]

    suspend fun role(): String? = context.authDataStore.data.first()[roleKey]

    suspend fun userId(): Long? = context.authDataStore.data.first()[userIdKey]

    suspend fun clear() {
        context.authDataStore.edit { it.clear() }
    }
}