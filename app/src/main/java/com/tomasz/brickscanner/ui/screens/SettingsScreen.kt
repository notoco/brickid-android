package com.tomasz.brickscanner.ui.screens

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import com.tomasz.brickscanner.BuildConfig
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ALL_BUY_SOURCES
import com.tomasz.brickscanner.data.ALL_INSTRUCTION_SOURCES
import com.tomasz.brickscanner.data.MinifigThumbSize
import com.tomasz.brickscanner.data.ScanCategory
import com.tomasz.brickscanner.data.SortOrder
import com.tomasz.brickscanner.ui.components.AccentPicker
import com.tomasz.brickscanner.ui.components.SettingsActionChip
import com.tomasz.brickscanner.ui.components.SettingsAppearanceTile
import com.tomasz.brickscanner.ui.components.SettingsBottomSheet
import com.tomasz.brickscanner.ui.components.SettingsChipRow
import com.tomasz.brickscanner.ui.components.SettingsConfirmSheet
import com.tomasz.brickscanner.ui.components.SettingsLinkTile
import com.tomasz.brickscanner.ui.components.SettingsReorderableList
import com.tomasz.brickscanner.ui.components.SettingsNavTile
import com.tomasz.brickscanner.ui.components.SettingsPickRow
import com.tomasz.brickscanner.ui.components.SettingsSectionHeader
import com.tomasz.brickscanner.ui.components.SettingsToggleTile
import com.tomasz.brickscanner.ui.components.UpdateSheet
import com.tomasz.brickscanner.ui.label
import com.tomasz.brickscanner.ui.openInBrowser
import com.tomasz.brickscanner.ui.viewmodel.SettingsViewModel
import compose.icons.TablerIcons
import compose.icons.tablericons.DeviceMobile
import compose.icons.tablericons.Download
import compose.icons.tablericons.ExternalLink
import compose.icons.tablericons.Lego
import compose.icons.tablericons.Link
import compose.icons.tablericons.Moon
import compose.icons.tablericons.Refresh
import compose.icons.tablericons.Share
import compose.icons.tablericons.Sun
import compose.icons.tablericons.Upload
import kotlinx.coroutines.launch

// Always redirects to the fixed-name asset of the latest GitHub release,
// so the "Udostępnij aplikację" link leads straight to the APK, not the
// release page — see UpdateInstaller.kt / the release workflow for the
// matching upload name.
private const val APK_DOWNLOAD_URL = "https://github.com/notoco/brickid-android/releases/latest/download/BrickID.apk"

// "Źródła i linki" (DESIGN.md): every service, library, font and icon set
// the app itself relies on — the same list as README's "Sources & credits".
private data class SourceCredit(val label: String, val description: Int, val url: String)

private val SOURCE_CREDITS = listOf(
    SourceCredit("Brickognize", R.string.source_brickognize_desc, "https://brickognize.com"),
    SourceCredit("BrickLink", R.string.source_catalog_desc, "https://www.bricklink.com"),
    SourceCredit("BrickOwl", R.string.source_catalog_desc, "https://www.brickowl.com"),
    SourceCredit("Rebrickable", R.string.source_catalog_desc, "https://rebrickable.com"),
    SourceCredit("Brickset", R.string.source_catalog_desc, "https://brickset.com"),
    SourceCredit("le0pard/lego-scanner", R.string.source_lego_scanner_desc, "https://github.com/le0pard/lego-scanner"),
    SourceCredit("Tabler Icons", R.string.source_tabler_icons_desc, "https://tabler.io/icons"),
    SourceCredit("Fredoka", R.string.source_fredoka_desc, "https://fonts.google.com/specimen/Fredoka"),
    SourceCredit("GitHub", R.string.source_github_desc, "https://github.com/notoco/brickid-android")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val checkForUpdates by viewModel.checkForUpdates.collectAsState()
    val updateReleases by viewModel.updateReleases.collectAsState()
    val checkingForUpdates by viewModel.checkingForUpdates.collectAsState()
    val updateProgress by viewModel.updateProgress.collectAsState()
    var showUpdateSheet by remember { mutableStateOf(false) }
    var showSourcesSheet by remember { mutableStateOf(false) }
    val freshReleases = viewModel.newerReleases(BuildConfig.VERSION_NAME)
    val hideFeedback by viewModel.hideFeedback.collectAsState()
    val hideColors by viewModel.hideColors.collectAsState()
    val hideFavoritesExport by viewModel.hideFavoritesExport.collectAsState()
    val hideCollectionExport by viewModel.hideCollectionExport.collectAsState()
    val hideResultsExport by viewModel.hideResultsExport.collectAsState()
    val language by viewModel.language.collectAsState()
    val theme by viewModel.theme.collectAsState()
    val accent by viewModel.accent.collectAsState()
    val textScale by viewModel.textScale.collectAsState()
    val defaultCategory by viewModel.defaultScanCategory.collectAsState()
    val shutterSound by viewModel.shutterSound.collectAsState()
    val shutterVibration by viewModel.shutterVibration.collectAsState()
    val instructionSourceOrder by viewModel.instructionSourceOrder.collectAsState()
    val historySort by viewModel.historySort.collectAsState()
    val favoritesSort by viewModel.favoritesSort.collectAsState()
    val minifigThumbSize by viewModel.minifigThumbSize.collectAsState()
    val buySourceOrder by viewModel.buySourceOrder.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val collectionStats by viewModel.collectionStats.collectAsState()

    var showCategorySheet by remember { mutableStateOf(false) }
    var showInstructionSourcesSheet by remember { mutableStateOf(false) }
    var showBuySourcesSheet by remember { mutableStateOf(false) }
    var showHistorySortSheet by remember { mutableStateOf(false) }
    var showFavoritesSortSheet by remember { mutableStateOf(false) }
    var showStatsSheet by remember { mutableStateOf(false) }
    var showImportConfirm by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val successLabel = stringResource(R.string.settings_backup_success)
    val failedLabel = stringResource(R.string.settings_backup_failed)
    val cacheRefreshedLabel = stringResource(R.string.settings_cache_refresh_success)
    val cacheFailedLabel = stringResource(R.string.settings_cache_refresh_failed)
    val importFailedLabel = stringResource(R.string.settings_import_collection_failed)

    val context = LocalContext.current
    val activity = context as? Activity
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri) { success -> notify(if (success) successLabel else failedLabel) }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            showImportConfirm = true
        }
    }

    val importCollectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importCollection(uri) { result ->
                notify(
                    if (result != null) {
                        context.getString(R.string.settings_import_collection_result, result.added, result.skipped)
                    } else {
                        importFailedLabel
                    }
                )
            }
        }
    }

    val dark = when (theme) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // 1. Wygląd
            SettingsSectionHeader(stringResource(R.string.settings_theme_title))
            val themeSystemLabel = stringResource(R.string.settings_theme_system)
            val themeLightLabel = stringResource(R.string.settings_theme_light)
            val themeDarkLabel = stringResource(R.string.settings_theme_dark)
            SettingsChipRow(
                options = listOf("system", "light", "dark"),
                selected = theme,
                onSelect = viewModel::setTheme,
                icon = { value -> when (value) { "light" -> TablerIcons.Sun; "dark" -> TablerIcons.Moon; else -> TablerIcons.DeviceMobile } },
                contentDescriptionFor = { value -> when (value) { "light" -> themeLightLabel; "dark" -> themeDarkLabel; else -> themeSystemLabel } }
            )
            Spacer(Modifier.height(4.dp))
            SettingsAppearanceTile(
                icon = TablerIcons.Lego,
                title = stringResource(R.string.settings_lego_style_title),
                description = stringResource(R.string.settings_lego_style_desc),
                selected = theme == "lego",
                onClick = { viewModel.setTheme(if (theme == "lego") "system" else "lego") }
            )

            // 2. Kolor akcentu — own appearances like "lego" fix their own
            // colors instead (DESIGN.md ch. 6, "Własne wyglądy").
            if (theme != "lego") {
                SettingsSectionHeader(stringResource(R.string.settings_accent_title))
                val accentNames = stringArrayResource(R.array.accent_names)
                AccentPicker(
                    selected = accent,
                    dark = dark,
                    onSelect = viewModel::setAccent,
                    nameFor = { a -> accentNames.getOrElse(a.ordinal) { a.key } }
                )
            }

            // 3. Wielkość tekstu
            SettingsSectionHeader(stringResource(R.string.settings_text_scale_title))
            val scaleOptions = listOf(
                0.9f to stringResource(R.string.settings_text_scale_small),
                1f to stringResource(R.string.settings_text_scale_normal),
                1.15f to stringResource(R.string.settings_text_scale_large),
                1.3f to stringResource(R.string.settings_text_scale_xlarge)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                scaleOptions.forEachIndexed { index, (value, label) ->
                    val isSelected = textScale == value
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setTextScale(value) },
                        label = { Text("A", fontSize = (14 + index * 2).sp) },
                        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = label }
                    )
                }
            }

            // 4. Język (only because BrickID has more than one)
            SettingsSectionHeader(stringResource(R.string.settings_language_title))
            val langSystemLabel = stringResource(R.string.settings_language_system)
            val langPlLabel = stringResource(R.string.settings_language_pl)
            val langEnLabel = stringResource(R.string.settings_language_en)
            SettingsChipRow(
                options = listOf("system", "pl", "en"),
                selected = language,
                onSelect = { tag ->
                    viewModel.setLanguage(tag)
                    val locales = if (tag == "system") LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
                    AppCompatDelegate.setApplicationLocales(locales)
                    activity?.recreate()
                },
                label = { tag -> Text(when (tag) { "pl" -> langPlLabel; "en" -> langEnLabel; else -> langSystemLabel }) }
            )

            // Skanowanie
            SettingsSectionHeader(stringResource(R.string.settings_scan_title))
            SettingsNavTile(
                title = stringResource(R.string.settings_default_category),
                value = defaultCategory.label(),
                onClick = { showCategorySheet = true }
            )
            Text(stringResource(R.string.settings_minifig_thumb_title), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))
            val thumbSmallLabel = stringResource(R.string.settings_minifig_thumb_small)
            val thumbMediumLabel = stringResource(R.string.settings_minifig_thumb_medium)
            val thumbLargeLabel = stringResource(R.string.settings_minifig_thumb_large)
            SettingsChipRow(
                options = listOf(MinifigThumbSize.SMALL, MinifigThumbSize.MEDIUM, MinifigThumbSize.LARGE),
                selected = minifigThumbSize,
                onSelect = viewModel::setMinifigThumbSize,
                label = { size -> Text(when (size) { MinifigThumbSize.SMALL -> thumbSmallLabel; MinifigThumbSize.MEDIUM -> thumbMediumLabel; MinifigThumbSize.LARGE -> thumbLargeLabel }) }
            )
            Text(
                stringResource(R.string.settings_minifig_thumb_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            SettingsToggleTile(
                title = stringResource(R.string.settings_shutter_sound),
                description = stringResource(R.string.settings_shutter_sound_desc),
                checked = shutterSound,
                onCheckedChange = viewModel::setShutterSound
            )
            SettingsToggleTile(
                title = stringResource(R.string.settings_shutter_vibration),
                description = stringResource(R.string.settings_shutter_vibration_desc),
                checked = shutterVibration,
                onCheckedChange = viewModel::setShutterVibration
            )

            // Wyniki i eksport
            SettingsSectionHeader(stringResource(R.string.settings_export_title))
            SettingsToggleTile(stringResource(R.string.settings_hide_feedback), hideFeedback, viewModel::setHideFeedback, stringResource(R.string.settings_hide_feedback_desc))
            SettingsToggleTile(stringResource(R.string.settings_hide_colors), hideColors, viewModel::setHideColors, stringResource(R.string.settings_hide_colors_desc))
            SettingsToggleTile(stringResource(R.string.settings_hide_favorites_export), hideFavoritesExport, viewModel::setHideFavoritesExport, stringResource(R.string.settings_hide_favorites_export_desc))
            SettingsToggleTile(stringResource(R.string.settings_hide_collection_export), hideCollectionExport, viewModel::setHideCollectionExport, stringResource(R.string.settings_hide_collection_export_desc))
            SettingsToggleTile(stringResource(R.string.settings_hide_results_export), hideResultsExport, viewModel::setHideResultsExport, stringResource(R.string.settings_hide_results_export_desc))

            // Źródła
            SettingsSectionHeader(stringResource(R.string.settings_sources_title))
            SettingsNavTile(
                title = stringResource(R.string.settings_sources_instructions),
                value = stringResource(R.string.settings_count_of_total, instructionSourceOrder.size, ALL_INSTRUCTION_SOURCES.size),
                onClick = { showInstructionSourcesSheet = true }
            )
            SettingsNavTile(
                title = stringResource(R.string.settings_sources_buy),
                value = stringResource(R.string.settings_count_of_total, buySourceOrder.size, ALL_BUY_SOURCES.size),
                onClick = { showBuySourcesSheet = true }
            )

            // Sortowanie
            SettingsSectionHeader(stringResource(R.string.settings_sort_title))
            SettingsNavTile(
                title = stringResource(R.string.settings_sort_history),
                value = sortLabel(historySort),
                onClick = { showHistorySortSheet = true }
            )
            SettingsNavTile(
                title = stringResource(R.string.settings_sort_favorites),
                value = sortLabel(favoritesSort),
                onClick = { showFavoritesSortSheet = true }
            )

            // Kolekcja
            SettingsSectionHeader(stringResource(R.string.collection_title))
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsActionChip(
                    label = stringResource(R.string.settings_collection_import_chip),
                    icon = TablerIcons.Upload,
                    onClick = {
                        importCollectionLauncher.launch(
                            arrayOf("text/xml", "application/xml", "text/csv", "text/comma-separated-values", "*/*")
                        )
                    }
                )
                SettingsActionChip(
                    label = stringResource(R.string.settings_cache_refresh),
                    icon = TablerIcons.Refresh,
                    onClick = {
                        viewModel.refreshMinifigCatalog { success -> notify(if (success) cacheRefreshedLabel else cacheFailedLabel) }
                    }
                )
            }
            SettingsNavTile(
                title = stringResource(R.string.settings_stats_title),
                onClick = { showStatsSheet = true }
            )

            // Kopia zapasowa
            SettingsSectionHeader(stringResource(R.string.settings_backup_title))
            Text(
                stringResource(R.string.settings_backup_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val timestamp = remember { java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date()) }
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsActionChip(
                    label = stringResource(R.string.settings_backup_export),
                    icon = TablerIcons.Download,
                    onClick = { exportLauncher.launch("brickid-backup-$timestamp.zip") }
                )
                SettingsActionChip(
                    label = stringResource(R.string.settings_backup_import),
                    icon = TablerIcons.Upload,
                    onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream")) }
                )
            }

            // O aplikacji — one scrolling section like every other app built
            // on DESIGN.md (Memiarnia, Tuneport, Tailscale Auto), not a
            // separate screen.
            SettingsSectionHeader(stringResource(R.string.about_title))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.about_author, "notoco"))
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME))
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))
            SettingsNavTile(
                title = stringResource(R.string.settings_update_row_title),
                value = when {
                    checkingForUpdates -> stringResource(R.string.update_checking)
                    freshReleases.isNotEmpty() -> stringResource(R.string.update_available_short, freshReleases.first().version)
                    updateReleases.isNotEmpty() -> stringResource(R.string.update_latest)
                    else -> stringResource(R.string.update_changelog_hint)
                },
                onClick = {
                    viewModel.checkForUpdatesNow()
                    showUpdateSheet = true
                }
            )
            SettingsToggleTile(
                title = stringResource(R.string.settings_check_updates_title),
                description = stringResource(R.string.settings_check_updates_desc),
                checked = checkForUpdates,
                onCheckedChange = viewModel::setCheckForUpdates
            )
            Spacer(Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                SettingsActionChip(
                    label = stringResource(R.string.settings_project_page),
                    icon = TablerIcons.ExternalLink,
                    onClick = { openInBrowser(context, "https://github.com/notoco/brickid-android") }
                )
                SettingsActionChip(
                    label = stringResource(R.string.settings_sources_links),
                    icon = TablerIcons.Link,
                    onClick = { showSourcesSheet = true }
                )
            }
            Spacer(Modifier.height(4.dp))
            val shareText = stringResource(R.string.share_app_text) + "\n" + APK_DOWNLOAD_URL
            SettingsLinkTile(
                title = stringResource(R.string.settings_share_app_title),
                description = stringResource(R.string.settings_share_app_desc),
                icon = TablerIcons.Share,
                onClick = {
                    context.startActivity(Intent.createChooser(
                        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText),
                        null
                    ))
                }
            )

            Spacer(Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(Modifier.height(24.dp))

            Text(stringResource(R.string.about_credit_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.about_credit_body))

            Spacer(Modifier.height(24.dp))

            Text(stringResource(R.string.about_disclaimer_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.about_disclaimer_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.about_lego_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))
        }

        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp))
    }

    if (showUpdateSheet) {
        UpdateSheet(
            fresh = freshReleases,
            recent = updateReleases,
            progress = updateProgress,
            onInstall = { url -> viewModel.installUpdate(context, url) },
            onDismissRequest = { showUpdateSheet = false }
        )
    }

    if (showSourcesSheet) {
        SettingsBottomSheet(onDismissRequest = { showSourcesSheet = false }) {
            Text(stringResource(R.string.settings_sources_links), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(16.dp))
            SOURCE_CREDITS.forEach { credit ->
                SettingsLinkTile(
                    title = credit.label,
                    description = stringResource(credit.description),
                    onClick = { openInBrowser(context, credit.url) }
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showCategorySheet) {
        SettingsBottomSheet(onDismissRequest = { showCategorySheet = false }) {
            Text(stringResource(R.string.settings_default_category), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            ScanCategory.entries.forEach { cat ->
                SettingsPickRow(
                    label = cat.label(),
                    selected = defaultCategory == cat,
                    onClick = { viewModel.setDefaultScanCategory(cat); showCategorySheet = false }
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showInstructionSourcesSheet) {
        SettingsBottomSheet(onDismissRequest = { showInstructionSourcesSheet = false }) {
            Text(stringResource(R.string.settings_instruction_sources_title), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.settings_instruction_sources_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            SettingsReorderableList(
                visible = instructionSourceOrder,
                hidden = ALL_INSTRUCTION_SOURCES.filterNot { it in instructionSourceOrder },
                onReorder = { viewModel.setInstructionSourceOrder(it) },
                onHide = { viewModel.setInstructionSourceEnabled(it, false) },
                onShow = { viewModel.setInstructionSourceEnabled(it, true) },
                hiddenLabel = stringResource(R.string.settings_hidden_section),
                dragDescription = stringResource(R.string.settings_drag_handle),
                hideDescription = stringResource(R.string.settings_hide),
                showDescription = stringResource(R.string.settings_show)
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showBuySourcesSheet) {
        SettingsBottomSheet(onDismissRequest = { showBuySourcesSheet = false }) {
            Text(stringResource(R.string.settings_buy_sources_title), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.settings_buy_sources_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            SettingsReorderableList(
                visible = buySourceOrder,
                hidden = ALL_BUY_SOURCES.filterNot { it in buySourceOrder },
                onReorder = { viewModel.setBuySourceOrder(it) },
                onHide = { viewModel.setBuySourceEnabled(it, false) },
                onShow = { viewModel.setBuySourceEnabled(it, true) },
                hiddenLabel = stringResource(R.string.settings_hidden_section),
                dragDescription = stringResource(R.string.settings_drag_handle),
                hideDescription = stringResource(R.string.settings_hide),
                showDescription = stringResource(R.string.settings_show)
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showHistorySortSheet) {
        SettingsBottomSheet(onDismissRequest = { showHistorySortSheet = false }) {
            Text(stringResource(R.string.settings_sort_history), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            sortOptions(includeScore = true).forEach { (value, label) ->
                SettingsPickRow(label = label, selected = historySort == value, onClick = { viewModel.setHistorySort(value); showHistorySortSheet = false })
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showFavoritesSortSheet) {
        SettingsBottomSheet(onDismissRequest = { showFavoritesSortSheet = false }) {
            Text(stringResource(R.string.settings_sort_favorites), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            sortOptions(includeScore = false).forEach { (value, label) ->
                SettingsPickRow(label = label, selected = favoritesSort == value, onClick = { viewModel.setFavoritesSort(value); showFavoritesSortSheet = false })
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showStatsSheet) {
        SettingsBottomSheet(onDismissRequest = { showStatsSheet = false }) {
            Text(stringResource(R.string.settings_stats_title), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            StatRow(stringResource(R.string.settings_stats_total_scans), stats.totalScans.toString())
            StatRow(stringResource(R.string.settings_stats_total_favorites), stats.totalFavorites.toString())
            val topCategory = stats.topCategory?.let { raw -> runCatching { ScanCategory.valueOf(raw) }.getOrNull()?.label() ?: raw }
            if (topCategory != null) {
                StatRow(
                    stringResource(R.string.settings_stats_top_category),
                    stringResource(R.string.settings_stats_top_category_value, topCategory, stats.topCategoryCount)
                )
            }
            Spacer(Modifier.height(12.dp))
            StatRow(stringResource(R.string.settings_stats_collection_figures), collectionStats.figures.toString())
            StatRow(stringResource(R.string.settings_stats_collection_copies), collectionStats.figureCopies.toString())
            StatRow(stringResource(R.string.settings_stats_collection_sets), collectionStats.sets.toString())
            StatRow(stringResource(R.string.settings_stats_collection_parts), collectionStats.parts.toString())
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showImportConfirm) {
        SettingsConfirmSheet(
            title = stringResource(R.string.settings_backup_import_confirm_title),
            body = stringResource(R.string.settings_backup_import_confirm_body),
            confirmLabel = stringResource(R.string.settings_backup_import_confirm_action),
            onConfirm = {
                showImportConfirm = false
                pendingImportUri?.let { uri -> viewModel.importBackup(uri) { success -> notify(if (success) successLabel else failedLabel) } }
            },
            onDismissRequest = { showImportConfirm = false }
        )
    }
}

@Composable
private fun sortOptions(includeScore: Boolean): List<Pair<SortOrder, String>> = buildList {
    add(SortOrder.DATE_DESC to stringResource(R.string.settings_sort_date_desc))
    add(SortOrder.DATE_ASC to stringResource(R.string.settings_sort_date_asc))
    add(SortOrder.NAME_ASC to stringResource(R.string.settings_sort_name))
    if (includeScore) add(SortOrder.SCORE_DESC to stringResource(R.string.settings_sort_score))
}

@Composable
private fun sortLabel(order: SortOrder): String = when (order) {
    SortOrder.DATE_DESC -> stringResource(R.string.settings_sort_date_desc)
    SortOrder.DATE_ASC -> stringResource(R.string.settings_sort_date_asc)
    SortOrder.NAME_ASC -> stringResource(R.string.settings_sort_name)
    SortOrder.SCORE_DESC -> stringResource(R.string.settings_sort_score)
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
