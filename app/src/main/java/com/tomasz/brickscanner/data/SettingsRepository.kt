package com.tomasz.brickscanner.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val HIDE_FEEDBACK = booleanPreferencesKey("hide_feedback")
        val HIDE_COLORS = booleanPreferencesKey("hide_colors")
    }

    val hideFeedback: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.HIDE_FEEDBACK] ?: false }

    val hideColors: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.HIDE_COLORS] ?: false }

    suspend fun setHideFeedback(hide: Boolean) {
        context.settingsDataStore.edit { it[Keys.HIDE_FEEDBACK] = hide }
    }

    suspend fun setHideColors(hide: Boolean) {
        context.settingsDataStore.edit { it[Keys.HIDE_COLORS] = hide }
    }
}
