package com.recallkit.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController

@Composable
fun RecallKitApp(
    pendingSharedText: String? = null,
    onPendingSharedTextConsumed: () -> Unit = {},
    appViewModel: RecallKitAppViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val uiState by appViewModel.uiState.collectAsState()

    LaunchedEffect(pendingSharedText) {
        val text = pendingSharedText
        if (!text.isNullOrBlank()) {
            appViewModel.importBulkText(text, sourceName = "Shared cards")
            onPendingSharedTextConsumed()
        }
    }

    RecallKitNavHost(
        navController = navController,
        uiState = uiState,
        onRetryLoad = appViewModel::loadLibrary,
        onImportDeckPackage = appViewModel::importDeckPackage,
        onCreateManualDeck = appViewModel::createManualDeck,
        onAddManualCard = appViewModel::addManualCard,
        onPasteBulkText = appViewModel::importBulkText,
    )
}
