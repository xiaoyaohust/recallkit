package com.recallkit.feature.progress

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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.recallkit.core.model.deckProgressSupportingText
import com.recallkit.core.model.introducedPercentText
import com.recallkit.core.model.localizedText
import com.recallkit.core.model.weakTagSupportingText

@Composable
fun ProgressRoute(
    language: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: ProgressViewModel = viewModel(
        factory = ProgressViewModel.factory(application),
    )
    val uiState by viewModel.uiState.collectAsState()

    ProgressScreen(
        uiState = uiState,
        language = language,
        onRetry = viewModel::load,
        modifier = modifier,
    )
}

@Composable
fun ProgressScreen(
    uiState: ProgressUiState,
    language: AppLanguage,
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
        Text(localizedText(language, "Stats", "统计"), style = MaterialTheme.typography.displaySmall)

        when {
            uiState.isLoading -> {
                RecallKitPanel {
                    CircularProgressIndicator()
                }
            }

            uiState.errorMessage != null -> {
                RecallKitPanel {
                    Text(localizedText(language, "Unable to load stats", "无法加载统计"), style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = localizedProgressErrorMessage(uiState.errorMessage, language),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    )
                    Button(onClick = onRetry) {
                        Text(localizedText(language, "Retry", "重试"))
                    }
                }
            }

            else -> {
                DashboardContent(dashboard = uiState.dashboard, language = language)
            }
        }
    }
}

private fun localizedProgressErrorMessage(
    message: String,
    language: AppLanguage,
): String {
    return when (message) {
        "Failed to load local stats." -> localizedText(language, "Failed to load local stats.", "本地统计加载失败。")
        else -> message
    }
}

@Composable
private fun DashboardContent(
    dashboard: ProgressDashboard,
    language: AppLanguage,
) {
    RecallKitPanel {
        Text(localizedText(language, "Today", "今天"), style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricBlock(value = dashboard.todayLearnCount.toString(), title = localizedText(language, "Learned", "已学习"), modifier = Modifier.weight(1f))
            MetricBlock(value = dashboard.todayReviewCount.toString(), title = localizedText(language, "Reviewed", "已复习"), modifier = Modifier.weight(1f))
            MetricBlock(value = "${dashboard.streakDays}d", title = localizedText(language, "Streak", "连续"), modifier = Modifier.weight(1f))
        }
    }

    RecallKitPanel {
        Text(localizedText(language, "Library", "题库"), style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricBlock(value = dashboard.totalLearnedCardCount.toString(), title = localizedText(language, "Introduced", "已引入"), modifier = Modifier.weight(1f))
            MetricBlock(value = dashboard.deckStats.size.toString(), title = localizedText(language, "Decks", "题库"), modifier = Modifier.weight(1f))
        }
    }

    RecallKitPanel {
        Text(localizedText(language, "Weak tags", "薄弱标签"), style = MaterialTheme.typography.titleLarge)

        if (dashboard.weakTagStats.isEmpty()) {
            Text(
                text = localizedText(language, "No weak tags yet. Once you mark cards as Again or Hard, RecallKit will surface the patterns here.", "暂时没有薄弱标签。当你把卡片标为“不会”或“模糊”后，RecallKit 会在这里展示模式。"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                dashboard.weakTagStats.forEach { tag ->
                    WeakTagRow(tag = tag, language = language)
                }
            }
        }
    }

    RecallKitPanel {
        Text(localizedText(language, "Deck progress", "题库进度"), style = MaterialTheme.typography.titleLarge)

        if (dashboard.deckStats.isEmpty()) {
            Text(
                text = localizedText(language, "No local decks are available yet.", "暂时没有可用的本地题库。"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                dashboard.deckStats.forEach { deck ->
                    DeckProgressRow(deck = deck, language = language)
                }
            }
        }
    }
}

@Composable
private fun WeakTagRow(
    tag: WeakTagStat,
    language: AppLanguage,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(tag.tag, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = weakTagSupportingText(language, tag.weakCount, tag.reviewedCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )
        }
        Text(
            text = tag.weakCount.toString(),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun DeckProgressRow(
    deck: DeckProgressStat,
    language: AppLanguage,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(deck.title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = deck.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
            }
            Text(
                text = introducedPercentText(language, "${(deck.completionRate * 100).toInt()}%"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        LinearProgressIndicator(
            progress = { deck.completionRate },
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = deckProgressSupportingText(language, deck.dueCount, deck.newCount, deck.totalCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
        )
    }
}

@Composable
private fun MetricBlock(
    value: String,
    title: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(RecallKitThemeTokens.CornerMedium),
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
    }
}

@Preview
@Composable
private fun ProgressPreview() {
    RecallKitTheme {
        ProgressScreen(
            uiState = ProgressUiState(
                isLoading = false,
                dashboard = ProgressDashboard(
                    todayLearnCount = 10,
                    todayReviewCount = 6,
                    totalLearnedCardCount = 18,
                    streakDays = 3,
                    weakTagStats = listOf(
                        WeakTagStat(
                            tag = "verb",
                            weakCount = 3,
                            reviewedCount = 5,
                        )
                    ),
                    deckStats = listOf(
                        DeckProgressStat(
                            id = "starter-basic-english",
                            title = "Basic English Starter",
                            subtitle = "A calm starter set for the first RecallKit build.",
                            completionRate = 0.42f,
                            progressText = "42% introduced",
                            dueCount = 4,
                            newCount = 12,
                            totalCount = 30,
                        )
                    ),
                ),
            ),
            language = AppLanguage.ENGLISH,
            onRetry = {},
        )
    }
}
