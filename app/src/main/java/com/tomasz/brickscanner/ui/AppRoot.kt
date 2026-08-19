package com.tomasz.brickscanner.ui

import android.net.Uri
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ScanRepository
import com.tomasz.brickscanner.ui.screens.AboutScreen
import com.tomasz.brickscanner.ui.screens.HistoryDetailScreen
import com.tomasz.brickscanner.ui.screens.HistoryScreen
import com.tomasz.brickscanner.ui.screens.ResultsScreen
import com.tomasz.brickscanner.ui.screens.ScanScreen
import com.tomasz.brickscanner.ui.screens.WebViewScreen
import com.tomasz.brickscanner.ui.viewmodel.HistoryViewModel
import com.tomasz.brickscanner.ui.viewmodel.ScanViewModel
import com.tomasz.brickscanner.ui.viewmodel.ViewModelFactory

private const val ROUTE_SCAN = "scan"
private const val ROUTE_RESULTS = "results"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_HISTORY_DETAIL = "history_detail/{scanId}"
private const val ROUTE_ABOUT = "about"
private const val ROUTE_WEB = "web/{title}/{url}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(repository: ScanRepository) {
    val navController = rememberNavController()
    val factory = remember { ViewModelFactory(repository) }
    val scanViewModel: ScanViewModel = viewModel(factory = factory)
    val historyViewModel: HistoryViewModel = viewModel(factory = factory)

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_SCAN
    val isTopLevel = currentRoute == ROUTE_SCAN || currentRoute == ROUTE_HISTORY
    val openLink: (String, String) -> Unit = { title, url ->
        navController.navigate("web/${Uri.encode(title)}/${Uri.encode(url)}")
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (currentRoute != ROUTE_SCAN) {
                TopAppBar(
                    title = { Text(screenTitle(currentRoute, backStackEntry)) },
                    navigationIcon = {
                        if (!isTopLevel) {
                            IconButton(onClick = {
                                if (currentRoute == ROUTE_RESULTS) scanViewModel.reset()
                                navController.popBackStack()
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                            }
                        }
                    },
                    actions = {
                        if (currentRoute == ROUTE_HISTORY) {
                            IconButton(onClick = { navController.navigate(ROUTE_ABOUT) }) {
                                Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.about_title))
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (isTopLevel) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == ROUTE_SCAN,
                        onClick = {
                            navController.navigate(ROUTE_SCAN) {
                                popUpTo(ROUTE_SCAN) { inclusive = true }
                            }
                        },
                        icon = { Icon(Icons.Filled.CameraAlt, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_scan)) }
                    )
                    NavigationBarItem(
                        selected = currentRoute == ROUTE_HISTORY,
                        onClick = {
                            navController.navigate(ROUTE_HISTORY) { launchSingleTop = true }
                        },
                        icon = { Icon(Icons.Filled.History, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_history)) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_SCAN,
            modifier = Modifier.padding(padding)
        ) {
            composable(ROUTE_SCAN) {
                ScanScreen(viewModel = scanViewModel, onResult = { navController.navigate(ROUTE_RESULTS) })
            }
            composable(ROUTE_RESULTS) {
                ResultsScreen(viewModel = scanViewModel, onOpenLink = openLink)
            }
            composable(ROUTE_HISTORY) {
                HistoryScreen(
                    viewModel = historyViewModel,
                    onOpenDetail = { id -> navController.navigate("history_detail/$id") }
                )
            }
            composable(
                route = ROUTE_HISTORY_DETAIL,
                arguments = listOf(navArgument("scanId") { type = NavType.LongType })
            ) { entry ->
                val scanId = entry.arguments?.getLong("scanId") ?: 0L
                HistoryDetailScreen(scanId = scanId, viewModel = historyViewModel, onOpenLink = openLink)
            }
            composable(ROUTE_ABOUT) {
                AboutScreen(onOpenLink = openLink)
            }
            composable(
                route = ROUTE_WEB,
                arguments = listOf(
                    navArgument("title") { type = NavType.StringType },
                    navArgument("url") { type = NavType.StringType }
                )
            ) { entry ->
                val encodedUrl = entry.arguments?.getString("url") ?: ""
                WebViewScreen(url = Uri.decode(encodedUrl))
            }
        }
    }
}

@Composable
private fun screenTitle(route: String, backStackEntry: NavBackStackEntry?): String = when {
    route == ROUTE_SCAN -> stringResource(R.string.app_name)
    route == ROUTE_RESULTS -> stringResource(R.string.results_title)
    route == ROUTE_HISTORY -> stringResource(R.string.history_title)
    route.startsWith("history_detail") -> stringResource(R.string.history_detail_title)
    route == ROUTE_ABOUT -> stringResource(R.string.about_title)
    route.startsWith("web/") ->
        backStackEntry?.arguments?.getString("title")?.let { Uri.decode(it) } ?: stringResource(R.string.app_name)
    else -> stringResource(R.string.app_name)
}
