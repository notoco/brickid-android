package com.tomasz.brickscanner.ui

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.tomasz.brickscanner.ui.theme.Accent
import com.tomasz.brickscanner.ui.theme.LocalLegoStyle
import compose.icons.TablerIcons
import compose.icons.tablericons.ArrowBack
import compose.icons.tablericons.Book
import compose.icons.tablericons.Bookmark
import compose.icons.tablericons.Camera
import compose.icons.tablericons.Check
import compose.icons.tablericons.ClearAll
import compose.icons.tablericons.History
import compose.icons.tablericons.Package
import compose.icons.tablericons.Qrcode
import compose.icons.tablericons.Settings
import compose.icons.tablericons.Share
import compose.icons.tablericons.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tomasz.brickscanner.BuildConfig
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ALL_INSTRUCTION_SOURCES
import com.tomasz.brickscanner.data.BackupManager
import com.tomasz.brickscanner.data.CollectionRepository
import com.tomasz.brickscanner.data.MinifigCatalogRepository
import com.tomasz.brickscanner.data.ScanRepository
import com.tomasz.brickscanner.data.SettingsRepository
import com.tomasz.brickscanner.data.UPDATE_CHECK_MAX_AGE_MS
import com.tomasz.brickscanner.data.UpdatesRepository
import com.tomasz.brickscanner.data.bricklinkItemImageUrl
import com.tomasz.brickscanner.data.isNewerVersion
import com.tomasz.brickscanner.ui.components.UpdateSheet
import com.tomasz.brickscanner.ui.viewmodel.InstructionLinkViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.tomasz.brickscanner.ui.camera.CameraSession
import com.tomasz.brickscanner.ui.camera.copyUriToScanFile
import com.tomasz.brickscanner.ui.camera.deleteCropFiles
import com.tomasz.brickscanner.ui.camera.deleteScanFiles
import com.tomasz.brickscanner.ui.screens.BoxBarcodeScanScreen
import com.tomasz.brickscanner.ui.screens.CollectionScreen
import com.tomasz.brickscanner.ui.screens.FavoritesScreen
import com.tomasz.brickscanner.ui.screens.HistoryDetailScreen
import com.tomasz.brickscanner.ui.screens.HistoryScreen
import com.tomasz.brickscanner.ui.screens.InstructionsQrScanScreen
import com.tomasz.brickscanner.ui.screens.MinifigScanScreen
import com.tomasz.brickscanner.ui.screens.ResultsScreen
import com.tomasz.brickscanner.ui.screens.ReviewScreen
import com.tomasz.brickscanner.ui.screens.ScanScreen
import com.tomasz.brickscanner.ui.screens.SavedInstructionsScreen
import com.tomasz.brickscanner.ui.screens.SettingsScreen
import com.tomasz.brickscanner.ui.screens.WebViewScreen
import com.tomasz.brickscanner.ui.viewmodel.CollectionViewModel
import com.tomasz.brickscanner.ui.viewmodel.FavoritesViewModel
import com.tomasz.brickscanner.ui.viewmodel.HistoryViewModel
import com.tomasz.brickscanner.ui.viewmodel.MinifigScanViewModel
import com.tomasz.brickscanner.ui.viewmodel.ScanViewModel
import com.tomasz.brickscanner.ui.viewmodel.SettingsViewModel
import com.tomasz.brickscanner.ui.viewmodel.ViewModelFactory

private const val ROUTE_SCAN = "scan"
private const val ROUTE_REVIEW = "review"
private const val ROUTE_RESULTS = "results"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_HISTORY_DETAIL = "history_detail/{scanId}"
private const val ROUTE_FAVORITES = "favorites"
private const val ROUTE_COLLECTION = "collection"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_MINIFIG_SCAN = "minifig_scan"
private const val ROUTE_BOX_BARCODE_SCAN = "box_barcode_scan"
private const val ROUTE_INSTRUCTIONS_QR_SCAN = "instructions_qr_scan"
private const val ROUTE_SAVED_INSTRUCTIONS = "saved_instructions"
private const val ROUTE_WEB = "web/{title}/{url}/{setId}"

// Bottom-nav icon, with a colored "stud" backdrop while the LEGO appearance
// is active (DESIGN.md ch. 6 "Własne wyglądy") instead of swapping Tabler
// Icons' whole icon set for one theme.
@Composable
private fun NavIcon(icon: ImageVector, studColor: Color) {
    if (LocalLegoStyle.current) {
        Box(
            modifier = Modifier.size(32.dp).background(studColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    } else {
        Icon(icon, contentDescription = null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(
    repository: ScanRepository,
    settingsRepository: SettingsRepository,
    backupManager: BackupManager,
    minifigCatalogRepository: MinifigCatalogRepository,
    collectionRepository: CollectionRepository,
    updatesRepository: UpdatesRepository,
    sharedImageUri: Uri? = null,
    onSharedImageConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    // Hoisted above the NavHost so it survives ScanScreen's dispose/remount
    // across bottom-tab switches — see CameraSession for why.
    val cameraSession = remember { CameraSession() }
    val factory = remember {
        ViewModelFactory(repository, settingsRepository, backupManager, minifigCatalogRepository, collectionRepository, updatesRepository)
    }
    val scanViewModel: ScanViewModel = viewModel(factory = factory)
    val historyViewModel: HistoryViewModel = viewModel(factory = factory)
    val favoritesViewModel: FavoritesViewModel = viewModel(factory = factory)
    val collectionViewModel: CollectionViewModel = viewModel(factory = factory)
    val settingsViewModel: SettingsViewModel = viewModel(factory = factory)
    val instructionLinkViewModel: InstructionLinkViewModel = viewModel(factory = factory)
    // Hoisted here (not scoped to the minifig_scan destination) since the
    // default Scan screen's own always-on barcode auto-detect needs it too —
    // its init block's GitHub catalog prefetch now effectively runs at app
    // start, but the result is cached locally for 24h either way.
    val minifigScanViewModel: MinifigScanViewModel = viewModel(factory = factory)
    val instructionLinks by instructionLinkViewModel.links.collectAsState()
    val instructionSourceOrder by settingsViewModel.instructionSourceOrder.collectAsState()
    val lastUsedInstructionSource by settingsViewModel.lastUsedInstructionSource.collectAsState()
    // What every instructions picker actually displays — the user's
    // configured order with their most recently picked source floated to the
    // front, so repeating the same source (the common case) costs one less
    // scroll/tap next time. The raw instructionSourceOrder is left alone for
    // Settings' own reorder screen, which must keep showing the true
    // configured priority, not this dynamic view of it.
    val effectiveInstructionSourceOrder = remember(instructionSourceOrder, lastUsedInstructionSource) {
        withLastUsedFirst(instructionSourceOrder, lastUsedInstructionSource)
    }
    val updateReleases by settingsViewModel.updateReleases.collectAsState()
    val updateProgress by settingsViewModel.updateProgress.collectAsState()
    val buySourceOrder by settingsViewModel.buySourceOrder.collectAsState()
    val hideFavoritesExport by settingsViewModel.hideFavoritesExport.collectAsState()
    val hideCollectionExport by settingsViewModel.hideCollectionExport.collectAsState()
    val hideResultsExport by settingsViewModel.hideResultsExport.collectAsState()
    val favoriteKeys by favoritesViewModel.favoriteKeys.collectAsState()
    val minifigIds by collectionViewModel.minifigIds.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_SCAN
    val isTopLevel = currentRoute == ROUTE_SCAN || currentRoute == ROUTE_HISTORY ||
        currentRoute == ROUTE_COLLECTION || currentRoute == ROUTE_FAVORITES
    // The page actually on screen in the WebView right now — a source's
    // search page (e.g. ToysPeriod) navigates on to the real instructions
    // page from a tap inside the WebView itself, so the nav-arg url/title
    // (fixed at the moment `openLink` was called) would otherwise let the
    // star/share actions save or share the search page instead of the
    // specific instructions the user actually found. Keyed on the
    // back-stack entry's id so it resets for every new "web/" visit.
    var webViewLiveUrl by remember(backStackEntry?.id) { mutableStateOf<String?>(null) }
    var webViewLiveTitle by remember(backStackEntry?.id) { mutableStateOf<String?>(null) }
    // BrickLink set image discovered on the page once it finished loading —
    // used for the searched-set favorite thumbnail and the history entry.
    var webViewLiveImageUrl by remember(backStackEntry?.id) { mutableStateOf<String?>(null) }
    // setId is the brickognize/BrickLink set number (e.g. "42143-1") when the
    // linked page is a set's BrickLink catalog page — lets the WebView top
    // bar offer a "find instructions" shortcut. Null for parts/figs/anything
    // else that was never a set in the first place.
    val openLink: (String, String, String?) -> Unit = { title, url, setId ->
        navController.navigate(
            "web/${Uri.encode(title)}/${Uri.encode(url)}/${Uri.encode(setId ?: "none")}"
        )
    }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showUpdateSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // The camera binding is kept alive across the 4 bottom tabs (see
    // CameraSession) so switching back to Scan is instant instead of
    // reopening the camera device every time — but it still needs to let go
    // once the user leaves for a genuinely different flow (Review, Results,
    // Settings…), or it — and its privacy indicator — would stay on forever.
    LaunchedEffect(isTopLevel) {
        if (!isTopLevel) cameraSession.unbind()
    }

    // setId of whatever "web/" page is currently live, same parsing as the
    // top bar's own "find instructions" block below — used here just to spot
    // "this live page is a set's instructions source" for the last-used
    // tracking right after.
    val currentWebSetId = if (currentRoute.startsWith("web/")) {
        backStackEntry?.arguments?.getString("setId")?.let { Uri.decode(it) }?.takeIf { it != "none" }
    } else {
        null
    }
    // Records whichever instruction source the live WebView page actually
    // belongs to as "last used" — fires for every path that can land on one
    // (the instructions picker, the saved-instructions list, re-opening a
    // starred page), with no extra plumbing into any of them, since they all
    // already flow through this same live-URL tracking. Buy-source pages and
    // manual set/part lookups never carry a setId here (or resolve to
    // BrickLink, which isn't in ALL_INSTRUCTION_SOURCES), so they're not
    // mistaken for an instructions visit.
    LaunchedEffect(webViewLiveUrl, currentWebSetId) {
        val url = webViewLiveUrl
        if (url != null && currentWebSetId != null) {
            val label = sourceLabelFor(url)
            if (label in ALL_INSTRUCTION_SOURCES) {
                settingsViewModel.setLastUsedInstructionSource(label)
            }
        }
    }

    LaunchedEffect(sharedImageUri) {
        if (sharedImageUri != null) {
            scanViewModel.reset()
            scanViewModel.pendingImageFile = copyUriToScanFile(context, sharedImageUri)
            navController.navigate(ROUTE_REVIEW)
            onSharedImageConsumed()
        }
    }

    // Same mechanism as Tuneport/Memiarnia: a toast if the app just updated
    // itself, then (at most once a day, after a short delay so it never
    // competes with the very first frame) an unprompted GitHub check.
    LaunchedEffect(Unit) {
        val lastSeen = settingsRepository.lastSeenVersion.first()
        if (lastSeen != null && lastSeen != BuildConfig.VERSION_NAME) {
            coroutineScope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = context.getString(R.string.update_toast_just_updated, BuildConfig.VERSION_NAME),
                    actionLabel = context.getString(R.string.update_toast_action_whatsnew),
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) showUpdateSheet = true
            }
        }
        if (lastSeen != BuildConfig.VERSION_NAME) {
            settingsRepository.setLastSeenVersion(BuildConfig.VERSION_NAME)
        }

        delay(3000)
        if (settingsRepository.checkForUpdates.first()) {
            val checkedAt = settingsRepository.updatesCheckedAt.first()
            if (System.currentTimeMillis() - checkedAt > UPDATE_CHECK_MAX_AGE_MS) {
                try {
                    val releases = updatesRepository.refresh()
                    settingsViewModel.updateReleases.value = releases
                    settingsRepository.setUpdatesCheckedAt(System.currentTimeMillis())
                    val fresh = releases.filter { it.url != null && isNewerVersion(it.version, BuildConfig.VERSION_NAME) }
                    if (fresh.isNotEmpty()) {
                        val result = snackbarHostState.showSnackbar(
                            message = context.getString(R.string.update_available_short, fresh.first().version),
                            actionLabel = context.getString(R.string.update_toast_action_view),
                            duration = SnackbarDuration.Long
                        )
                        if (result == SnackbarResult.ActionPerformed) showUpdateSheet = true
                    }
                } catch (e: Exception) {
                    Log.w("AppRoot", "Startup update check failed", e)
                }
            }
        }
    }

    if (showUpdateSheet) {
        UpdateSheet(
            fresh = settingsViewModel.newerReleases(BuildConfig.VERSION_NAME),
            recent = updateReleases,
            progress = updateProgress,
            onInstall = { url -> settingsViewModel.installUpdate(context, url) },
            onDismissRequest = { showUpdateSheet = false }
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text(stringResource(R.string.history_clear_confirm_title)) },
            text = { Text(stringResource(R.string.history_clear_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    historyViewModel.clearAll { paths ->
                        // "Clear history" has no undo — also remove the photo
                        // files the cleared history pointed at, plus crop leftovers.
                        deleteScanFiles(paths)
                        deleteCropFiles(context)
                    }
                    showClearHistoryDialog = false
                }) { Text(stringResource(R.string.dialog_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (currentRoute != ROUTE_SCAN) {
                TopAppBar(
                    title = {
                        Text(
                            screenTitle(currentRoute, backStackEntry),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        if (!isTopLevel) {
                            IconButton(onClick = {
                                if (currentRoute == ROUTE_RESULTS || currentRoute == ROUTE_REVIEW) scanViewModel.reset()
                                navController.popBackStack()
                            }) {
                                Icon(TablerIcons.ArrowBack, contentDescription = stringResource(R.string.back))
                            }
                        }
                    },
                    actions = {
                        if (currentRoute == ROUTE_HISTORY) {
                            IconButton(onClick = { showClearHistoryDialog = true }) {
                                Icon(TablerIcons.ClearAll, contentDescription = stringResource(R.string.history_clear_all))
                            }
                        }
                        if (currentRoute == ROUTE_HISTORY || currentRoute == ROUTE_FAVORITES) {
                            IconButton(onClick = { navController.navigate(ROUTE_SAVED_INSTRUCTIONS) }) {
                                Icon(TablerIcons.Book, contentDescription = stringResource(R.string.saved_instructions_title))
                            }
                            IconButton(onClick = { navController.navigate(ROUTE_SETTINGS) }) {
                                Icon(TablerIcons.Settings, contentDescription = stringResource(R.string.settings_title))
                            }
                        }
                        if (currentRoute == ROUTE_COLLECTION) {
                            IconButton(onClick = { navController.navigate(ROUTE_MINIFIG_SCAN) }) {
                                Icon(
                                    TablerIcons.Qrcode,
                                    contentDescription = stringResource(R.string.scan_minifig_barcode)
                                )
                            }
                        }
                        if (currentRoute.startsWith("web/")) {
                            val title = backStackEntry?.arguments?.getString("title")?.let { Uri.decode(it) }.orEmpty()
                            val url = backStackEntry?.arguments?.getString("url")?.let { Uri.decode(it) }.orEmpty()
                            val setId = backStackEntry?.arguments?.getString("setId")
                                ?.let { Uri.decode(it) }
                                ?.takeIf { it != "none" }
                            // Falls back to the nav-arg title/url only until the WebView's
                            // own onPageChanged fires — see the webViewLiveUrl comment above.
                            val liveTitle = webViewLiveTitle ?: title
                            val liveUrl = webViewLiveUrl ?: url
                            if (setId != null) {
                                // Keyed on the back-stack entry so navigating
                                // from one "web/" set to another starts with a
                                // closed menu instead of a stale open one.
                                var showInstructionsMenu by remember(backStackEntry?.id) { mutableStateOf(false) }
                                val instructionsTitle =
                                    context.getString(R.string.webview_instructions_title, title)
                                fun openInstructions(instructionsUrl: String) {
                                    showInstructionsMenu = false
                                    // Keep the real setId (not "none") on the destination page too —
                                    // that's the page the star/save button and this same source
                                    // picker need to keep working on, once the user is actually
                                    // looking at an instructions page and can judge if it's good.
                                    navController.navigate(
                                        "web/${Uri.encode(instructionsTitle)}/${Uri.encode(instructionsUrl)}/${Uri.encode(setId)}"
                                    )
                                }
                                val savedSourceName = instructionLinks[setId]?.sourceName
                                Box {
                                    IconButton(onClick = { showInstructionsMenu = true }) {
                                        Icon(TablerIcons.Book, contentDescription = stringResource(R.string.webview_find_instructions))
                                    }
                                    DropdownMenu(
                                        expanded = showInstructionsMenu,
                                        onDismissRequest = { showInstructionsMenu = false }
                                    ) {
                                        instructionSources(setId, effectiveInstructionSourceOrder).forEach { (sourceName, sourceUrl) ->
                                            DropdownMenuItem(
                                                text = { Text(sourceName) },
                                                onClick = { openInstructions(sourceUrl) },
                                                trailingIcon = if (sourceName == savedSourceName) {
                                                    { Icon(TablerIcons.Check, contentDescription = null) }
                                                } else null
                                            )
                                        }
                                    }
                                }
                                // Separate from the "favorite this set" star below —
                                // this saves the specific instructions PAGE currently on
                                // screen (once the user has actually looked at it and
                                // judged it's a good one), so Saved Instructions and the
                                // checkmark above remember it next time.
                                val isSavedInstructions = instructionLinks[setId]?.url == liveUrl
                                IconButton(onClick = {
                                    if (isSavedInstructions) {
                                        instructionLinkViewModel.remove(setId)
                                    } else {
                                        instructionLinkViewModel.save(setId, liveUrl, sourceLabelFor(liveUrl), liveTitle)
                                    }
                                }) {
                                    Icon(
                                        TablerIcons.Bookmark,
                                        contentDescription = stringResource(
                                            if (isSavedInstructions) R.string.webview_unsave_instructions else R.string.webview_save_instructions
                                        ),
                                        tint = if (isSavedInstructions) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val isSetFavorite = favoriteKeys.contains("set:$setId")
                                val setImageUrl = webViewLiveImageUrl.orEmpty()
                                    .ifBlank { bricklinkItemImageUrl("set", setId) }
                                IconButton(onClick = {
                                    favoritesViewModel.toggleSetFavorite(setId, liveTitle, liveUrl, setImageUrl)
                                }) {
                                    Icon(
                                        TablerIcons.Star,
                                        contentDescription = stringResource(
                                            if (isSetFavorite) R.string.webview_unfavorite_set else R.string.webview_favorite_set
                                        ),
                                        // Tabler has no separate filled/outline star — tint alone
                                        // now carries the favorited state (shape no longer does).
                                        tint = if (isSetFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val isCollectedSet = minifigIds.contains(setId)
                                val setSeriesLabel = stringResource(R.string.category_sets)
                                IconButton(onClick = {
                                    // A set found by number can be collected
                                    // straight from its page, like any scan result.
                                    // Its catalog thumbnail comes from the page
                                    // image (or the deterministic BrickLink CDN
                                    // URL when the page image wasn't scraped).
                                    collectionViewModel.toggleCollectedItem(
                                        id = setId,
                                        name = liveTitle,
                                        imgUrl = setImageUrl,
                                        series = setSeriesLabel,
                                        type = "set",
                                        url = liveUrl
                                    )
                                }) {
                                    Icon(
                                        TablerIcons.Package,
                                        contentDescription = stringResource(R.string.collection_add_figure),
                                        tint = if (isCollectedSet) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                            IconButton(onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "$liveTitle\n$liveUrl")
                                }
                                context.startActivity(Intent.createChooser(shareIntent, null))
                            }) {
                                Icon(TablerIcons.Share, contentDescription = stringResource(R.string.webview_share))
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (isTopLevel) {
                // A floating, inset pill instead of an edge-to-edge bar — same
                // feel as Przepisnik/Memiarnia's bottom tab bar. True backdrop
                // blur needs API 31+ or an extra library, so this uses a plain
                // (slightly translucent) tonal surface with a shadow instead.
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp, top = 4.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 6.dp
                ) {
                NavigationBar(
                    containerColor = Color.Transparent,
                    windowInsets = WindowInsets(0, 0, 0, 0)
                ) {
                    // Standard bottom-nav pattern: saveState/restoreState keeps
                    // each tab's own scroll position & UI state (via
                    // rememberSaveable) across switches, and popUpTo the graph's
                    // start destination (instead of each tab popping back to
                    // itself) keeps exactly one back-stack entry per tab instead
                    // of growing unbounded when bouncing between tabs directly.
                    NavigationBarItem(
                        selected = currentRoute == ROUTE_SCAN,
                        onClick = {
                            navController.navigate(ROUTE_SCAN) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { NavIcon(TablerIcons.Camera, Accent.RED.light.accent) },
                        label = { Text(stringResource(R.string.nav_scan)) }
                    )
                    NavigationBarItem(
                        selected = currentRoute == ROUTE_HISTORY,
                        onClick = {
                            navController.navigate(ROUTE_HISTORY) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { NavIcon(TablerIcons.History, Accent.BLUE.light.accent) },
                        label = { Text(stringResource(R.string.nav_history)) }
                    )
                    NavigationBarItem(
                        selected = currentRoute == ROUTE_COLLECTION,
                        onClick = {
                            navController.navigate(ROUTE_COLLECTION) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { NavIcon(TablerIcons.Package, Accent.GREEN.light.accent) },
                        label = { Text(stringResource(R.string.nav_collection)) }
                    )
                    NavigationBarItem(
                        selected = currentRoute == ROUTE_FAVORITES,
                        onClick = {
                            navController.navigate(ROUTE_FAVORITES) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { NavIcon(TablerIcons.Star, Accent.YELLOW.light.accent) },
                        label = { Text(stringResource(R.string.nav_favorites)) }
                    )
                }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_SCAN,
            // Top-level screens get bottom-inset padding for free from the
            // NavigationBar shown below them; screens without it (Review,
            // Results, History detail, About, WebView) need it applied here,
            // or their own bottom-most content ends up under the system nav bar.
            modifier = Modifier
                .padding(padding)
                .then(if (!isTopLevel) Modifier.navigationBarsPadding() else Modifier),
            // No default crossfade: Scan's camera stays bound in the background
            // across navigation (see CameraPreview.kt) for a fast return, so a
            // default fade would keep its live feed visibly animating under the
            // destination tile taking over. Bottom-nav tabs should snap instantly
            // anyway, like any other tab bar.
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            composable(ROUTE_SCAN) {
                ScanScreen(
                    viewModel = scanViewModel,
                    settingsViewModel = settingsViewModel,
                    cameraSession = cameraSession,
                    minifigScanViewModel = minifigScanViewModel,
                    favoritesViewModel = favoritesViewModel,
                    onReview = { navController.navigate(ROUTE_REVIEW) },
                    onScanMinifigBox = { navController.navigate(ROUTE_MINIFIG_SCAN) },
                    onScanBoxBarcode = { navController.navigate(ROUTE_BOX_BARCODE_SCAN) },
                    onScanInstructionsQr = { navController.navigate(ROUTE_INSTRUCTIONS_QR_SCAN) },
                    buySourceOrder = buySourceOrder,
                    onOpenLink = openLink,
                    onSetSearch = { setNumber ->
                        val bricklinkUrl = "https://www.bricklink.com/v2/catalog/catalogitem.page?S=${Uri.encode(setNumber)}"
                        // Recorded straight into the normal scan history so a
                        // looked-up set shows up there just like any scan.
                        historyViewModel.recordSetSearch(setNumber, bricklinkUrl)
                        navController.navigate(
                            "web/${Uri.encode("BrickLink – $setNumber")}/${Uri.encode(bricklinkUrl)}/${Uri.encode(setNumber)}"
                        )
                    }
                )
            }
            composable(ROUTE_REVIEW) {
                ReviewScreen(
                    viewModel = scanViewModel,
                    onConfirmed = { navController.navigate(ROUTE_RESULTS) { popUpTo(ROUTE_SCAN) } },
                    onCancel = {
                        scanViewModel.pendingImageFile = null
                        navController.popBackStack()
                    }
                )
            }
            composable(ROUTE_RESULTS) {
                ResultsScreen(
                    viewModel = scanViewModel,
                    favoritesViewModel = favoritesViewModel,
                    settingsViewModel = settingsViewModel,
                    collectionViewModel = collectionViewModel,
                    instructionLinks = instructionLinks,
                    instructionSourceOrder = effectiveInstructionSourceOrder,
                    buySourceOrder = buySourceOrder,
                    onOpenLink = openLink,
                    hideBrickLinkExport = hideResultsExport
                )
            }
            composable(ROUTE_HISTORY) {
                HistoryScreen(
                    viewModel = historyViewModel,
                    favoritesViewModel = favoritesViewModel,
                    collectionViewModel = collectionViewModel,
                    instructionSourceOrder = effectiveInstructionSourceOrder,
                    buySourceOrder = buySourceOrder,
                    onOpenLink = openLink,
                    onOpenDetail = { id -> navController.navigate("history_detail/$id") }
                )
            }
            composable(
                route = ROUTE_HISTORY_DETAIL,
                arguments = listOf(navArgument("scanId") { type = NavType.LongType })
            ) { entry ->
                val scanId = entry.arguments?.getLong("scanId") ?: 0L
                HistoryDetailScreen(
                    scanId = scanId,
                    viewModel = historyViewModel,
                    favoritesViewModel = favoritesViewModel,
                    scanViewModel = scanViewModel,
                    settingsViewModel = settingsViewModel,
                    collectionViewModel = collectionViewModel,
                    instructionLinks = instructionLinks,
                    instructionSourceOrder = effectiveInstructionSourceOrder,
                    buySourceOrder = buySourceOrder,
                    onOpenLink = openLink,
                    onRescan = { navController.navigate(ROUTE_RESULTS) }
                )
            }
            composable(ROUTE_FAVORITES) {
                FavoritesScreen(
                    viewModel = favoritesViewModel,
                    collectionViewModel = collectionViewModel,
                    instructionLinks = instructionLinks,
                    instructionSourceOrder = effectiveInstructionSourceOrder,
                    buySourceOrder = buySourceOrder,
                    hideBrickLinkExport = hideFavoritesExport,
                    onOpenLink = openLink
                )
            }
            composable(ROUTE_COLLECTION) {
                CollectionScreen(
                    viewModel = collectionViewModel,
                    favoritesViewModel = favoritesViewModel,
                    instructionSourceOrder = effectiveInstructionSourceOrder,
                    buySourceOrder = buySourceOrder,
                    hideBrickLinkExport = hideCollectionExport,
                    onOpenLink = openLink
                )
            }
            composable(ROUTE_SETTINGS) {
                SettingsScreen(viewModel = settingsViewModel)
            }
            composable(ROUTE_SAVED_INSTRUCTIONS) {
                SavedInstructionsScreen(viewModel = instructionLinkViewModel, onOpenLink = openLink)
            }
            composable(ROUTE_MINIFIG_SCAN) {
                MinifigScanScreen(
                    viewModel = minifigScanViewModel,
                    settingsViewModel = settingsViewModel,
                    favoritesViewModel = favoritesViewModel,
                    onOpenLink = openLink
                )
            }
            composable(ROUTE_BOX_BARCODE_SCAN) {
                BoxBarcodeScanScreen(
                    buySourceOrder = buySourceOrder,
                    onOpenLink = openLink
                )
            }
            composable(ROUTE_INSTRUCTIONS_QR_SCAN) {
                InstructionsQrScanScreen()
            }
            composable(
                route = ROUTE_WEB,
                arguments = listOf(
                    navArgument("title") { type = NavType.StringType },
                    navArgument("url") { type = NavType.StringType },
                    navArgument("setId") { type = NavType.StringType }
                )
            ) { entry ->
                val encodedUrl = entry.arguments?.getString("url") ?: ""
                val routeSetId = entry.arguments?.getString("setId")
                    ?.let { Uri.decode(it) }
                    ?.takeIf { it != "none" }
                WebViewScreen(
                    url = Uri.decode(encodedUrl),
                    setId = routeSetId,
                    onPageChanged = { pageTitle, pageUrl ->
                        webViewLiveTitle = pageTitle
                        webViewLiveUrl = pageUrl
                    },
                    onSetImageFound = { imageUrl ->
                        webViewLiveImageUrl = imageUrl
                        if (routeSetId != null) {
                            historyViewModel.stampSetSearch(routeSetId, imageUrl, webViewLiveTitle)
                        }
                    },
                    onInstructionsPdfDownloaded = { setId, sourceUrl, sourceName, title, localPath ->
                        instructionLinkViewModel.attachPdf(setId, sourceUrl, sourceName, title, localPath)
                    }
                )
            }
        }
    }
}

@Composable
private fun screenTitle(route: String, backStackEntry: NavBackStackEntry?): String = when {
    route == ROUTE_SCAN -> stringResource(R.string.app_name)
    route == ROUTE_REVIEW -> stringResource(R.string.review_title)
    route == ROUTE_RESULTS -> stringResource(R.string.results_title)
    route == ROUTE_HISTORY -> stringResource(R.string.history_title)
    route.startsWith("history_detail") -> stringResource(R.string.history_detail_title)
    route == ROUTE_COLLECTION -> stringResource(R.string.collection_title)
    route == ROUTE_FAVORITES -> stringResource(R.string.favorites_title)
    route == ROUTE_SETTINGS -> stringResource(R.string.settings_title)
    route == ROUTE_SAVED_INSTRUCTIONS -> stringResource(R.string.saved_instructions_title)
    route == ROUTE_MINIFIG_SCAN -> stringResource(R.string.minifig_scan_title)
    route == ROUTE_BOX_BARCODE_SCAN -> stringResource(R.string.box_barcode_scan_title)
    route == ROUTE_INSTRUCTIONS_QR_SCAN -> stringResource(R.string.instructions_qr_scan_title)
    route.startsWith("web/") ->
        backStackEntry?.arguments?.getString("title")?.let { Uri.decode(it) } ?: stringResource(R.string.app_name)
    else -> stringResource(R.string.app_name)
}
