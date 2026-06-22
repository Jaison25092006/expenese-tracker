package com.example.personalexpensetracker.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
    }

    val darkModePreference: Flow<ThemePreference> = dataStore.data.map { prefs ->
        when (prefs[Keys.DARK_MODE]) {
            ThemePreference.LIGHT.name -> ThemePreference.LIGHT
            ThemePreference.DARK.name -> ThemePreference.DARK
            else -> ThemePreference.SYSTEM
        }
    }

    val currencyCode: Flow<String> = dataStore.data.map { prefs ->
        prefs[Keys.CURRENCY_CODE] ?: "USD"
    }

    val currencySymbol: Flow<String> = dataStore.data.map { prefs ->
        prefs[Keys.CURRENCY_SYMBOL] ?: "$"
    }

    suspend fun setDarkMode(preference: ThemePreference) {
        dataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = preference.name
        }
    }

    suspend fun setCurrency(code: String, symbol: String) {
        dataStore.edit { prefs ->
            prefs[Keys.CURRENCY_CODE] = code
            prefs[Keys.CURRENCY_SYMBOL] = symbol
        }
    }
}

enum class ThemePreference {
    SYSTEM, LIGHT, DARK
}
