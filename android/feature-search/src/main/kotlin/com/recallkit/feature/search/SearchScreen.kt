package com.recallkit.feature.search

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.recallkit.core.designsystem.RecallKitPanel
import com.recallkit.core.designsystem.RecallKitTheme
import com.recallkit.core.designsystem.RecallKitThemeTokens
import com.recallkit.core.model.AppLanguage
import com.recallkit.core.model.Card
import com.recallkit.core.model.DeckPreviewSamples
import com.recallkit.core.model.localizedText
import com.recallkit.core.model.mediaRefsText

@Composable
fun SearchRoute(
    language: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: SearchViewModel = viewModel(
        factory = SearchViewModel.factory(application),
    )
    val uiState by viewModel.uiState.collectAsState()

    SearchScreen(
        uiState = uiState,
        language = language,
        onQueryChange = viewModel::updateQuery,
        onToggleFavorite = viewModel::toggleFavorite,
        onRetry = viewModel::load,
        modifier = modifier,
    )
}

@Composable
fun SearchScreen(
    uiState: SearchUiState,
    language: AppLanguage,
    onQueryChange: (String) -> Unit,
    onToggleFavorite: (Card) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(RecallKitThemeTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(RecallKitThemeTokens.SectionSpacing),
    ) {
        Text(localizedText(language, "Search", "搜索"), style = MaterialTheme.typography.displaySmall)
        Text(
            text = localizedText(language, "Search across local cards. Useful once a vertical deck grows beyond a few hundred items.", "在本地卡片中搜索。垂直题库超过几百张后会非常实用。"),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
        )
        OutlinedTextField(
            value = uiState.query,
            onValueChange = onQueryChange,
            label = { Text(localizedText(language, "Search cards, answers, tags...", "搜索卡片、答案、标签…")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        when {
            uiState.isLoading -> {
                RecallKitPanel {
                    CircularProgressIndicator()
                }
            }

            uiState.errorMessage != null -> {
                RecallKitPanel {
                    Text(localizedText(language, "Unable to search cards", "无法搜索卡片"), style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = localizedSearchErrorMessage(uiState.errorMessage, language),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    )
                    Button(onClick = onRetry) {
                        Text(localizedText(language, "Retry", "重试"))
                    }
                }
            }

            uiState.results.isEmpty() -> {
                RecallKitPanel {
                    Text(localizedText(language, "No matching cards", "没有匹配卡片"), style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = localizedText(language, "Try a shorter keyword or search by tag.", "试试更短的关键词，或按标签搜索。"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    )
                }
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    uiState.results.forEach { result ->
                        SearchResultRow(
                            result = result,
                            language = language,
                            onToggleFavorite = { onToggleFavorite(result.card) },
                        )
                    }
                }
            }
        }
    }
}

private fun localizedSearchErrorMessage(
    message: String,
    language: AppLanguage,
): String {
    return when (message) {
        "Failed to load local card index." -> localizedText(language, "Failed to load local card index.", "本地卡片索引加载失败。")
        "Failed to update favorite state." -> localizedText(language, "Failed to update favorite state.", "收藏状态更新失败。")
        else -> message
    }
}

@Composable
private fun SearchResultRow(
    result: CardSearchResult,
    language: AppLanguage,
    onToggleFavorite: () -> Unit,
) {
    RecallKitPanel {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(result.card.front, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = result.card.back,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill(result.deck.title)
                    result.card.tags.take(3).forEach { tag ->
                        MetricPill(tag)
                    }
                }
                if (result.card.contentType != "text" || result.card.mediaRefs.isNotEmpty()) {
                    Text(
                        text = mediaRefsText(language, result.card.mediaRefs.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    )
                }
            }
            OutlinedButton(onClick = onToggleFavorite) {
                Text(if (result.isFavorite) "★" else "☆")
            }
        }
    }
}

@Composable
private fun MetricPill(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Preview
@Composable
private fun SearchScreenPreview() {
    RecallKitTheme {
        SearchScreen(
            uiState = SearchUiState(
                isLoading = false,
                query = "adapt",
                results = listOf(
                    CardSearchResult(
                        card = Card(
                            id = "preview-card",
                            deckId = "starter-basic-english",
                            front = "adapt",
                            back = "to change your behavior so that it fits a new situation",
                            hint = "Change to fit",
                            explanation = "Use it when someone becomes comfortable with a new environment.",
                            tags = listOf("starter", "verb"),
                            difficulty = 1,
                            examples = listOf("It takes time to adapt to a new city."),
                            mnemonic = "Adjust to the map.",
                            order = 1,
                            contentType = "text",
                            mediaRefs = emptyList(),
                            knowledgePointId = "preview",
                            sourceRef = "preview",
                        ),
                        deck = DeckPreviewSamples.items.first(),
                        isFavorite = true,
                    )
                ),
            ),
            onQueryChange = {},
            onToggleFavorite = {},
            onRetry = {},
            language = AppLanguage.ENGLISH,
        )
    }
}
