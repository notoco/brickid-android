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
import kotlinx.serialization.Serializable

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

enum class SortOrder { DATE_DESC, DATE_ASC, NAME_ASC, SCORE_DESC }

// How big the minifigure thumbnail is in the fixed top-right detection
// stack — a multiplier on that stack's base thumbnail size.
enum class MinifigThumbSize(val multiplier: Float) {
    SMALL(1f), MEDIUM(2f), LARGE(3f)
}

// All user preferences in one serializable blob so a backup can take the
// whole settings state with it and restore it on another device.
@Serializable
data class BackupSettings(
    val hideFeedback: Boolean = false,
    val hideColors: Boolean = false,
    val language: String = "system",
    val theme: String = "system",
    val accent: String = "green",
    val textScale: Float = 1f,
    val defaultScanCategory: String? = null,
    val shutterSound: Boolean = true,
    val shutterVibration: Boolean = true,
    val instructionSourceOrder: String = "",
    val historySort: String = SortOrder.DATE_DESC.name,
    val favoritesSort: String = SortOrder.DATE_DESC.name,
    val minifigThumbSize: String = MinifigThumbSize.MEDIUM.name,
    val buySourceOrder: String = "",
    val hideFavoritesExport: Boolean = false,
    val hideCollectionExport: Boolean = false,
    val hideResultsExport: Boolean = false,
    val checkForUpdates: Boolean = true
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val HIDE_FEEDBACK = booleanPreferencesKey("hide_feedback")
        val HIDE_COLORS = booleanPreferencesKey("hide_colors")
        val LANGUAGE = stringPreferencesKey("language") // "system" | "pl" | "en"
        val THEME = stringPreferencesKey("theme") // "system" | "light" | "dark" | "lego"
        val ACCENT = stringPreferencesKey("accent") // Accent.key, DESIGN.md ch. 2
        val TEXT_SCALE = stringPreferencesKey("text_scale") // 0.9 | 1 | 1.15 | 1.3, as a string
        val DEFAULT_SCAN_CATEGORY = stringPreferencesKey("default_scan_category") // ScanCategory.name
        val SHUTTER_SOUND = booleanPreferencesKey("shutter_sound")
        val SHUTTER_VIBRATION = booleanPreferencesKey("shutter_vibration")
        val INSTRUCTION_SOURCE_ORDER = stringPreferencesKey("instruction_source_order") // comma-joined
        val HISTORY_SORT = stringPreferencesKey("history_sort") // SortOrder.name
        val FAVORITES_SORT = stringPreferencesKey("favorites_sort") // SortOrder.name
        val MINIFIG_THUMB_SIZE = stringPreferencesKey("minifig_thumb_size") // MinifigThumbSize.name
        val BUY_SOURCE_ORDER = stringPreferencesKey("buy_source_order") // comma-joined
        val LAST_USED_INSTRUCTION_SOURCE = stringPreferencesKey("last_used_instruction_source")
        val HIDE_FAVORITES_EXPORT = booleanPreferencesKey("hide_favorites_export")
        val HIDE_COLLECTION_EXPORT = booleanPreferencesKey("hide_collection_export")
        val HIDE_RESULTS_EXPORT = booleanPreferencesKey("hide_results_export")
        val CHECK_FOR_UPDATES = booleanPreferencesKey("check_for_updates")
        // Not part of BackupSettings — local to this install, meaningless on
        // another device/after a restore.
        val UPDATES_CHECKED_AT = stringPreferencesKey("updates_checked_at") // millis, as a string
        val LAST_SEEN_VERSION = stringPreferencesKey("last_seen_version")
    }

    val hideFeedback: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.HIDE_FEEDBACK] ?: false }

    val hideColors: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.HIDE_COLORS] ?: false }

    val language: Flow<String> =
        context.settingsDataStore.data.map { it[Keys.LANGUAGE] ?: "system" }

    val theme: Flow<String> =
        context.settingsDataStore.data.map { it[Keys.THEME] ?: "system" }

    // An unknown/missing key (e.g. from an old backup) falls back to green —
    // DESIGN.md ch. 2.
    val accent: Flow<String> =
        context.settingsDataStore.data.map { it[Keys.ACCENT] ?: "green" }

    val textScale: Flow<Float> =
        context.settingsDataStore.data.map { it[Keys.TEXT_SCALE]?.toFloatOrNull() ?: 1f }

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

    // Whichever instruction source the user picked most recently (across any
    // set) — not a user-facing setting, just a convenience so the picker can
    // float it to the top next time instead of always showing the static
    // configured order. Null until the first pick.
    val lastUsedInstructionSource: Flow<String?> =
        context.settingsDataStore.data.map { it[Keys.LAST_USED_INSTRUCTION_SOURCE] }

    val hideFavoritesExport: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.HIDE_FAVORITES_EXPORT] ?: false }

    val hideCollectionExport: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.HIDE_COLLECTION_EXPORT] ?: false }

    val hideResultsExport: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.HIDE_RESULTS_EXPORT] ?: false }

    val checkForUpdates: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.CHECK_FOR_UPDATES] ?: true }

    val updatesCheckedAt: Flow<Long> =
        context.settingsDataStore.data.map { it[Keys.UPDATES_CHECKED_AT]?.toLongOrNull() ?: 0L }

    val lastSeenVersion: Flow<String?> =
        context.settingsDataStore.data.map { it[Keys.LAST_SEEN_VERSION] }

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

    suspend fun setAccent(accentKey: String) {
        context.settingsDataStore.edit { it[Keys.ACCENT] = accentKey }
    }

    suspend fun setTextScale(scale: Float) {
        context.settingsDataStore.edit { it[Keys.TEXT_SCALE] = scale.toString() }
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

    suspend fun setLastUsedInstructionSource(name: String) {
        context.settingsDataStore.edit { it[Keys.LAST_USED_INSTRUCTION_SOURCE] = name }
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

    suspend fun setHideFavoritesExport(hide: Boolean) {
        context.settingsDataStore.edit { it[Keys.HIDE_FAVORITES_EXPORT] = hide }
    }

    suspend fun setHideCollectionExport(hide: Boolean) {
        context.settingsDataStore.edit { it[Keys.HIDE_COLLECTION_EXPORT] = hide }
    }

    suspend fun setHideResultsExport(hide: Boolean) {
        context.settingsDataStore.edit { it[Keys.HIDE_RESULTS_EXPORT] = hide }
    }

    suspend fun setCheckForUpdates(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.CHECK_FOR_UPDATES] = enabled }
    }

    suspend fun setUpdatesCheckedAt(millis: Long) {
        context.settingsDataStore.edit { it[Keys.UPDATES_CHECKED_AT] = millis.toString() }
    }

    suspend fun setLastSeenVersion(version: String) {
        context.settingsDataStore.edit { it[Keys.LAST_SEEN_VERSION] = version }
    }

    // Snapshot / restore of every preference — used by the backup, so a
    // backup contains the complete settings state, not just history/favorites.
    suspend fun snapshot(): BackupSettings {
        val prefs = context.settingsDataStore.data.first()
        return BackupSettings(
            hideFeedback = prefs[Keys.HIDE_FEEDBACK] ?: false,
            hideColors = prefs[Keys.HIDE_COLORS] ?: false,
            language = prefs[Keys.LANGUAGE] ?: "system",
            theme = prefs[Keys.THEME] ?: "system",
            accent = prefs[Keys.ACCENT] ?: "green",
            textScale = prefs[Keys.TEXT_SCALE]?.toFloatOrNull() ?: 1f,
            defaultScanCategory = prefs[Keys.DEFAULT_SCAN_CATEGORY],
            shutterSound = prefs[Keys.SHUTTER_SOUND] ?: true,
            shutterVibration = prefs[Keys.SHUTTER_VIBRATION] ?: true,
            instructionSourceOrder = prefs[Keys.INSTRUCTION_SOURCE_ORDER] ?: "",
            historySort = prefs[Keys.HISTORY_SORT] ?: SortOrder.DATE_DESC.name,
            favoritesSort = prefs[Keys.FAVORITES_SORT] ?: SortOrder.DATE_DESC.name,
            minifigThumbSize = prefs[Keys.MINIFIG_THUMB_SIZE] ?: MinifigThumbSize.MEDIUM.name,
            buySourceOrder = prefs[Keys.BUY_SOURCE_ORDER] ?: "",
            hideFavoritesExport = prefs[Keys.HIDE_FAVORITES_EXPORT] ?: false,
            hideCollectionExport = prefs[Keys.HIDE_COLLECTION_EXPORT] ?: false,
            hideResultsExport = prefs[Keys.HIDE_RESULTS_EXPORT] ?: false,
            checkForUpdates = prefs[Keys.CHECK_FOR_UPDATES] ?: true
        )
    }

    suspend fun applySnapshot(snap: BackupSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.HIDE_FEEDBACK] = snap.hideFeedback
            prefs[Keys.HIDE_COLORS] = snap.hideColors
            prefs[Keys.LANGUAGE] = snap.language
            prefs[Keys.THEME] = snap.theme
            prefs[Keys.ACCENT] = snap.accent
            prefs[Keys.TEXT_SCALE] = snap.textScale.toString()
            if (snap.defaultScanCategory != null) prefs[Keys.DEFAULT_SCAN_CATEGORY] = snap.defaultScanCategory
            prefs[Keys.SHUTTER_SOUND] = snap.shutterSound
            prefs[Keys.SHUTTER_VIBRATION] = snap.shutterVibration
            if (snap.instructionSourceOrder.isNotEmpty()) prefs[Keys.INSTRUCTION_SOURCE_ORDER] = snap.instructionSourceOrder
            prefs[Keys.HISTORY_SORT] = snap.historySort
            prefs[Keys.FAVORITES_SORT] = snap.favoritesSort
            prefs[Keys.MINIFIG_THUMB_SIZE] = snap.minifigThumbSize
            if (snap.buySourceOrder.isNotEmpty()) prefs[Keys.BUY_SOURCE_ORDER] = snap.buySourceOrder
            prefs[Keys.HIDE_FAVORITES_EXPORT] = snap.hideFavoritesExport
            prefs[Keys.HIDE_COLLECTION_EXPORT] = snap.hideCollectionExport
            prefs[Keys.HIDE_RESULTS_EXPORT] = snap.hideResultsExport
            prefs[Keys.CHECK_FOR_UPDATES] = snap.checkForUpdates
        }
    }

    // One-shot, blocking read of just the language preference — used at
    // process startup (BrickScanApp.onCreate) to apply the locale override
    // via AppCompatDelegate *before* any Activity/Compose content is built,
    // so the very first frame is already in the right language instead of
    // flashing the system default and then recreating.
    fun readLanguageBlocking(): String = runBlocking { language.first() }
}
