package com.mowasalah.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.preferences by preferencesDataStore("mowasalah")

class LocalPreferences(private val context: Context) {
    private val biometricKey = booleanPreferencesKey("biometric_lock")

    val biometricLock: Flow<Boolean> = context.preferences.data.map { prefs ->
        prefs[biometricKey] == true
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.preferences.edit { prefs ->
            prefs[biometricKey] = enabled
        }
    }
}
