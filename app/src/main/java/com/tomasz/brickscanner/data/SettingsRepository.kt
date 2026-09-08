package com.tomasz.brickscanner.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

enum class SortOrder { DATE_DESC, DATE_ASC, NAME_ASC, SCORE_DESC }

// How big the minifigure thumbnail shown over a scanned blind-bag code is
// relative to the code's on-screen size (before clamping to 1/5 of the view).
enum class MinifigThumbSize(val multiplier: Float) {
    SMALL(1f), MEDIUM(2f), LARGE(3f)
}

class SettingsRepository(private val context: Context) {
    private object Keys {
        val HIDE_FEEDBACK = booleanPreferencesKey("hide_feedback")
        val HIDE_COLORS = booleanPreferencesKey("hide_colors")
        val LANGUAGE = stringPreferencesKey("language") // "system" | "pl" | "en"
        val THEME = stringPreferencesKey("theme") // "system" | "light" | "dark"
        val DEFAULT_SCAN_CATEGORY = stringPreferencesKey("default_scan_category") // ScanCategory.name
        val SHUTTER_SOUND = booleanPreferencesKey("shutter_sound")
        val SHUTTER_VIBRATION = booleanPreferencesKey("shutter_vibration")
        val INSTRUCTION_SOURCE_ORDER = stringPreferencesKey("instruction_source_order") // comma-joined
        val HISTORY_SORT = stringPreferencesKey("history_sort") // SortOrder.name
        val FAVORITES_SORT = stringPreferencesKey("favorites_sort") // SortOrder.name
        val MINIFIG_THUMB_SIZE = stringPreferencesKey("minifig_thumb_size") // MinifigThumbSize.name
        val BUY_SOURCE_ORDER = stringPreferencesKey("buy_source_order") // comma-joined
    }

    val hideFeedback: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.HIDE_FEEDBACK] ?: false }

    val hideColors: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.HIDE_COLORS] ?: false }

    val language: Flow<String> =
        context.settingsDataStore.data.map { it[Keys.LANGUAGE] ?: "system" }

    val theme: Flow<String> =
        context.settingsDataStore.data.map { it[Keys.THEME] ?: "system" }

    val defaultScanCategory: Flow<ScanCategory> =
        context.settingsDataStore.data.map { prefs ->
            prefs[Keys.DEFAULT_SCAN_CATEGORY]?.let { runCatching { ScanCategory.valueOf(it) }.getOrNull() }
                ?: ScanCategory.AUTO
        }

    val shutterSound: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.SHUTTER_SOUND] ?: true }

    val shutterVibration: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.SHUTTER_VIBRATION] ?: true }

    // Ordered list of ENABLED instruction source names — a source missing
    // from this list is hidden from the picker menu. Defaults to every
    // known source, in their original (research-order) priority.
    val instructionSourceOrder: Flow<List<String>> =
        context.settingsDataStore.data.map { prefs ->
            prefs[Keys.INSTRUCTION_SOURCE_ORDER]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: ALL_INSTRUCTION_SOURCES
        }

    val historySort: Flow<SortOrder> =
        context.settingsDataStore.data.map { prefs ->
            prefs[Keys.HISTORY_SORT]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() } ?: SortOrder.DATE_DESC
        }

    val favoritesSort: Flow<SortOrder> =
        context.settingsDataStore.data.map { prefs ->
            prefs[Keys.FAVORITES_SORT]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() } ?: SortOrder.DATE_DESC
        }

    val minifigThumbSize: Flow<MinifigThumbSize> =
        context.settingsDataStore.data.map { prefs ->
            prefs[Keys.MINIFIG_THUMB_SIZE]?.let { runCatching { MinifigThumbSize.valueOf(it) }.getOrNull() }
                ?: MinifigThumbSize.MEDIUM
        }

    // Ordered list of ENABLED buy-source names — a source missing from this
    // list is hidden from the buy picker menu. Defaults to every known source,
    // in original (research-order) priority.
    val buySourceOrder: Flow<List<String>> =
        context.settingsDataStore.data.map { prefs ->
            prefs[Keys.BUY_SOURCE_ORDER]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: ALL_BUY_SOURCES
        }

    suspend fun setHideFeedback(hide: Boolean) {
        context.settingsDataStore.edit { it[Keys.HIDE_FEEDBACK] = hide }
    }

    suspend fun setHideColors(hide: Boolean) {
        context.settingsDataStore.edit { it[Keys.HIDE_COLORS] = hide }
    }

    suspend fun setLanguage(languageTag: String) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = languageTag }
    }

    suspend fun setTheme(theme: String) {
        context.settingsDataStore.edit { it[Keys.THEME] = theme }
    }

    suspend fun setDefaultScanCategory(category: ScanCategory) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_SCAN_CATEGORY] = category.name }
    }

    suspend fun setShutterSound(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHUTTER_SOUND] = enabled }
    }

    suspend fun setShutterVibration(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHUTTER_VIBRATION] = enabled }
    }

    suspend fun setInstructionSourceOrder(order: List<String>) {
        context.settingsDataStore.edit { it[Keys.INSTRUCTION_SOURCE_ORDER] = order.joinToString(",") }
    }

    suspend fun setHistorySort(order: SortOrder) {
        context.settingsDataStore.edit { it[Keys.HISTORY_SORT] = order.name }
    }

    suspend fun setFavoritesSort(order: SortOrder) {
        context.settingsDataStore.edit { it[Keys.FAVORITES_SORT] = order.name }
    }

    suspend fun setMinifigThumbSize(size: MinifigThumbSize) {
        context.settingsDataStore.edit { it[Keys.MINIFIG_THUMB_SIZE] = size.name }
    }

    suspend fun setBuySourceOrder(order: List<String>) {
        context.settingsDataStore.edit { it[Keys.BUY_SOURCE_ORDER] = order.joinToString(",") }
    }

    // One-shot, blocking read of just the language preference — used at
    // process startup (BrickScanApp.onCreate) to apply the locale override
    // via AppCompatDelegate *before* any Activity/Compose content is built,
    // so the very first frame is already in the right language instead of
    // flashing the system default and then recreating.
    fun readLanguageBlocking(): String = runBlocking { language.first() }
}
