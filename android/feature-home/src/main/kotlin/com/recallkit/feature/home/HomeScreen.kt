package com.recallkit.feature.home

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.recallkit.core.designsystem.RecallKitPanel
import com.recallkit.core.designsystem.RecallKitTheme
import com.recallkit.core.designsystem.RecallKitThemeTokens
import com.recallkit.core.model.AppLanguage
import com.recallkit.core.model.DeckPreviewSamples
import com.recallkit.core.model.DeckSummary
import com.recallkit.core.model.HomeDashboard
import com.recallkit.core.model.cardCountText
import com.recallkit.core.model.localizedHeadline
import com.recallkit.core.model.localizedStatusText
import com.recallkit.core.model.localizedSupportingText
import com.recallkit.core.model.localizedText

@Composable
fun HomeScreen(
    dashboard: HomeDashboard,
    recommendedDeck: DeckSummary?,
    isLoading: Boolean,
    errorMessage: String?,
    language: AppLanguage,
    onContinueLearning: () -> Unit,
    onStartReview: () -> Unit,
    onOpenDecks: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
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
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "RecallKit",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = localizedText(language, "Open the app and know exactly what to do today.", "打开 App，就知道今天该做什么。"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )
        }

        RecallKitPanel {
            when {
                isLoading -> {
                    CircularProgressIndicator()
                }

                errorMessage != null -> {
                    Text(localizedText(language, "Unable to load local content", "无法加载本地内容"), style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    )
                    Button(onClick = onRetry) {
                        Text(localizedText(language, "Retry", "重试"))
                    }
                }

                else -> {
                    Text(localizedText(language, "Today's focus", "今日重点"), style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = dashboard.localizedHeadline(language),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = dashboard.localizedSupportingText(language, recommendedDeck?.deck?.title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = onContinueLearning,
                            enabled = recommendedDeck != null,
                        ) {
                            Text(localizedText(language, "Start learning", "开始学习"))
                        }
                        OutlinedButton(
                            onClick = onStartReview,
                            enabled = dashboard.todayDueCount > 0,
                        ) {
                            Text(localizedText(language, "Start review", "开始复习"))
                        }
                    }
                }
            }
        }

        RecallKitPanel {
            Text(localizedText(language, "Today", "今天"), style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricBlock(value = dashboard.todayDueCount.toString(), title = localizedText(language, "Due", "待复习"), modifier = Modifier.weight(1f))
                MetricBlock(value = dashboard.todayLearnCount.toString(), title = localizedText(language, "Learn", "学习"), modifier = Modifier.weight(1f))
                MetricBlock(value = "${dashboard.streakDays}d", title = localizedText(language, "Streak", "连续"), modifier = Modifier.weight(1f))
            }
        }

        recommendedDeck?.let { summary ->
            RecallKitPanel {
                Text(localizedText(language, "Continue with", "继续学习"), style = MaterialTheme.typography.titleLarge)
                Text(summary.deck.title, style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = summary.deck.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryPill(text = cardCountText(language, summary.cardCount))
                    SummaryPill(text = summary.localizedStatusText(language))
                }
            }
        }

        RecallKitPanel {
            Text(localizedText(language, "Quick access", "快捷入口"), style = MaterialTheme.typography.titleLarge)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickAccessButton(title = localizedText(language, "Browse decks", "浏览题库"), onClick = onOpenDecks)
                QuickAccessButton(title = localizedText(language, "View stats", "查看统计"), onClick = onOpenStats)
                QuickAccessButton(title = localizedText(language, "Open settings", "打开设置"), onClick = onOpenSettings)
            }
        }
    }
}

@Composable
private fun SummaryPill(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(999.dp),
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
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

@Composable
private fun QuickAccessButton(
    title: String,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(title, modifier = Modifier.weight(1f))
        Text(">")
    }
}

@Preview
@Composable
private fun HomeScreenPreview() {
    RecallKitTheme {
        HomeScreen(
            dashboard = DeckPreviewSamples.homeDashboard,
            recommendedDeck = DeckPreviewSamples.deckSummaries.firstOrNull(),
            isLoading = false,
            errorMessage = null,
            language = AppLanguage.ENGLISH,
            onContinueLearning = {},
            onStartReview = {},
            onOpenDecks = {},
            onOpenStats = {},
            onOpenSettings = {},
            onRetry = {},
        )
    }
}
