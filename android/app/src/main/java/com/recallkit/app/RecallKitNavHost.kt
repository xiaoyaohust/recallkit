package com.recallkit.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.recallkit.feature.decks.DeckListScreen
import com.recallkit.feature.home.HomeScreen
import com.recallkit.feature.progress.ProgressRoute
import com.recallkit.feature.review.ReviewRoute
import com.recallkit.feature.search.SearchRoute
import com.recallkit.feature.settings.SettingsRoute
import com.recallkit.feature.study.StudyRoute

@Composable
fun RecallKitNavHost(
    navController: NavHostController,
    uiState: RecallKitAppUiState,
    onRetryLoad: () -> Unit,
    onImportDeckPackage: (String) -> Unit,
    onCreateManualDeck: (String, String) -> Unit,
    onAddManualCard: (String, String, String, String, String, String) -> Unit,
    onPasteBulkText: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val topLevelDestinations = listOf(
        RecallKitRoute.Home,
        RecallKitRoute.Decks,
        RecallKitRoute.Search,
        RecallKitRoute.Progress,
        RecallKitRoute.Settings,
    )
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route
    val showBottomBar = currentRoute != RecallKitRoute.Study.route && currentRoute != RecallKitRoute.Review.route
    val recommendedDeckId = uiState.deckSummaries.firstOrNull()?.deck?.id
    val language = uiState.language
    val deckImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onImportDeckPackage(it.toString()) }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topLevelDestinations.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                val label = destination.label(language)
                                when (destination) {
                                    RecallKitRoute.Home -> Icon(Icons.Rounded.Home, contentDescription = label)
                                    RecallKitRoute.Decks -> Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = label)
                                    RecallKitRoute.Search -> Icon(Icons.Rounded.Search, contentDescription = label)
                                    RecallKitRoute.Progress -> Icon(Icons.Rounded.BarChart, contentDescription = label)
                                    RecallKitRoute.Settings -> Icon(Icons.Rounded.Settings, contentDescription = label)
                                    RecallKitRoute.Study, RecallKitRoute.Review -> Unit
                                }
                            },
                            label = { Text(destination.label(language)) }
                        )
                    }
                }
            }
        },
        modifier = modifier,
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = RecallKitRoute.Home.route,
            modifier = modifier,
        ) {
            composable(RecallKitRoute.Home.route) {
                HomeScreen(
                    dashboard = uiState.homeDashboard,
                    recommendedDeck = uiState.deckSummaries.firstOrNull(),
                    isLoading = uiState.isLoading,
                    errorMessage = uiState.errorMessage,
                    language = language,
                    onContinueLearning = {
                        recommendedDeckId?.let { navController.navigate(RecallKitRoute.Study.withDeckId(it)) }
                    },
                    onStartReview = {
                        recommendedDeckId?.let { navController.navigate(RecallKitRoute.Review.withDeckId(it)) }
                    },
                    onOpenDecks = { navController.navigate(RecallKitRoute.Decks.route) },
                    onOpenStats = { navController.navigate(RecallKitRoute.Progress.route) },
                    onOpenSettings = { navController.navigate(RecallKitRoute.Settings.route) },
                    onRetry = onRetryLoad,
                    modifier = Modifier.padding(padding),
                )
            }
            composable(RecallKitRoute.Decks.route) {
                DeckListScreen(
                    decks = uiState.deckSummaries,
                    isLoading = uiState.isLoading,
                    errorMessage = uiState.errorMessage,
                    language = language,
                    importStatusMessage = uiState.statusMessage,
                    onStartLearning = { deck ->
                        navController.navigate(RecallKitRoute.Study.withDeckId(deck.deck.id))
                    },
                    onStartReview = { deck ->
                        navController.navigate(RecallKitRoute.Review.withDeckId(deck.deck.id))
                    },
                    onStartTagReview = { deck, tag ->
                        navController.navigate(RecallKitRoute.Review.withDeckId(deck.deck.id, tag))
                    },
                    onStartFavoriteReview = { deck ->
                        navController.navigate(RecallKitRoute.Review.withDeckId(deck.deck.id, favoriteOnly = true))
                    },
                    onImportDeckPackage = {
                        deckImportLauncher.launch(
                            arrayOf("application/json", "text/json", "text/plain", "text/csv", "text/tab-separated-values", "*/*")
                        )
                    },
                    onCreateManualDeck = onCreateManualDeck,
                    onAddManualCard = onAddManualCard,
                    onPasteBulkText = onPasteBulkText,
                    onRetry = onRetryLoad,
                    modifier = Modifier.padding(padding),
                )
            }
            composable(RecallKitRoute.Search.route) {
                SearchRoute(
                    language = language,
                    modifier = Modifier.padding(padding),
                )
            }
            composable(RecallKitRoute.Progress.route) {
                ProgressRoute(
                    language = language,
                    modifier = Modifier.padding(padding),
                )
            }
            composable(RecallKitRoute.Settings.route) {
                SettingsRoute(
                    language = language,
                    onProgressReset = onRetryLoad,
                    onLanguageChanged = onRetryLoad,
                    modifier = Modifier.padding(padding),
                )
            }
            composable(
                route = RecallKitRoute.Study.route,
                arguments = listOf(navArgument("deckId") { type = NavType.StringType }),
            ) { entry ->
                val deckId = entry.arguments?.getString("deckId")
                StudyRoute(
                    deck = uiState.deckSummaries.firstOrNull { it.deck.id == deckId }?.deck,
                    language = language,
                    onClose = {
                        navController.popBackStack()
                        onRetryLoad()
                    },
                    modifier = Modifier.padding(padding),
                )
            }
            composable(
                route = RecallKitRoute.Review.route,
                arguments = listOf(
                    navArgument("deckId") { type = NavType.StringType },
                    navArgument("tag") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("favorites") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                ),
            ) { entry ->
                val deckId = entry.arguments?.getString("deckId")
                val tag = entry.arguments?.getString("tag")
                val favoriteOnly = entry.arguments?.getBoolean("favorites") ?: false
                ReviewRoute(
                    deck = uiState.deckSummaries.firstOrNull { it.deck.id == deckId }?.deck,
                    tagFilter = tag,
                    favoriteOnly = favoriteOnly,
                    language = language,
                    onClose = {
                        navController.popBackStack()
                        onRetryLoad()
                    },
                    modifier = Modifier.padding(padding),
                )
            }
        }
    }
}
