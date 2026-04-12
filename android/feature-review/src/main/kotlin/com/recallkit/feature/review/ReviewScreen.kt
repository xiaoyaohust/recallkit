package com.recallkit.feature.review

import android.app.Application
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.recallkit.core.model.Deck
import com.recallkit.core.model.DeckPreviewSamples
import com.recallkit.core.model.StudyFeedback
import com.recallkit.core.model.cardCountText
import com.recallkit.core.model.localizedLabel
import com.recallkit.core.model.localizedText
import com.recallkit.core.model.mediaPlaceholderText

@Composable
fun ReviewRoute(
    deck: Deck?,
    tagFilter: String?,
    favoriteOnly: Boolean,
    language: AppLanguage,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: ReviewSessionViewModel = viewModel(
        key = "review-${deck?.id ?: "missing"}-${tagFilter ?: "all"}-${if (favoriteOnly) "favorites" else "scheduled"}",
        factory = ReviewSessionViewModel.factory(application, deck, tagFilter, favoriteOnly),
    )
    val uiState by viewModel.uiState.collectAsState()

    ReviewScreen(
        uiState = uiState,
        language = language,
        onClose = onClose,
        onToggleReveal = viewModel::toggleReveal,
        onToggleFavorite = viewModel::toggleFavorite,
        onSubmitFeedback = viewModel::submitFeedback,
        modifier = modifier,
    )
}

@Composable
fun ReviewScreen(
    uiState: ReviewUiState,
    language: AppLanguage,
    onClose: () -> Unit,
    onToggleReveal: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSubmitFeedback: (StudyFeedback) -> Unit,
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (uiState.deckTitle == "Review") localizedText(language, "Review", "复习") else uiState.deckTitle,
                    style = MaterialTheme.typography.displaySmall,
                )
                Text(
                    text = when {
                        uiState.favoriteOnly -> localizedText(language, "Review cards you marked as important.", "复习你标记为重点的卡片。")
                        uiState.tagFilter != null -> localizedText(language, "Review due cards tagged ${uiState.tagFilter}.", "复习标签为 ${uiState.tagFilter} 的到期卡片。")
                        else -> localizedText(language, "Review cards that are due based on your local schedule.", "按本地间隔重复计划复习到期卡片。")
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
            }

            SummaryPill(text = uiState.progressText)
        }

        when (uiState.screenState) {
            ReviewScreenState.LOADING -> {
                RecallKitPanel {
                    CircularProgressIndicator()
                }
            }

            ReviewScreenState.EMPTY -> {
                MessagePanel(
                    title = localizedText(language, "No due cards", "暂无待复习卡片"),
                    message = reviewEmptyMessage(uiState = uiState, language = language),
                    language = language,
                    onClose = onClose,
                )
            }

            ReviewScreenState.ERROR -> {
                MessagePanel(
                    title = localizedText(language, "Unable to start review", "无法开始复习"),
                    message = localizedReviewErrorMessage(uiState.message, language),
                    language = language,
                    onClose = onClose,
                )
            }

            ReviewScreenState.COMPLETED -> {
                CompletionPanel(
                    summary = uiState.summary,
                    language = language,
                    onClose = onClose,
                )
            }

            ReviewScreenState.ACTIVE -> {
                ActiveReviewContent(
                    card = uiState.currentCard,
                    isFavorite = uiState.isCurrentCardFavorite,
                    isAnswerRevealed = uiState.isAnswerRevealed,
                    onToggleReveal = onToggleReveal,
                    onToggleFavorite = onToggleFavorite,
                    onSubmitFeedback = onSubmitFeedback,
                    language = language,
                )
            }
        }
    }
}

private fun localizedReviewErrorMessage(
    message: String?,
    language: AppLanguage,
): String {
    return when (message) {
        null -> localizedText(language, "An unexpected error occurred.", "发生了一个意外错误。")
        "No deck selected for review." -> localizedText(language, "No deck selected for review.", "没有选择要复习的题库。")
        "Failed to save review progress." -> localizedText(language, "Failed to save review progress.", "复习进度保存失败。")
        "Failed to update favorite state." -> localizedText(language, "Failed to update favorite state.", "收藏状态更新失败。")
        "Failed to prepare the review queue." -> localizedText(language, "Failed to prepare the review queue.", "复习队列准备失败。")
        else -> message
    }
}

private fun reviewEmptyMessage(
    uiState: ReviewUiState,
    language: AppLanguage,
): String {
    return when {
        uiState.favoriteOnly -> localizedText(language, "No favorite cards are ready for review yet. Mark cards while studying, then come back here for a focused pass.", "还没有可复习的收藏卡片。学习时先标记重点，再回来做专项复习。")
        uiState.tagFilter != null -> localizedText(language, "No cards tagged ${uiState.tagFilter} are due right now. Try another tag, or learn new cards to keep momentum.", "标签为 ${uiState.tagFilter} 的卡片现在还没到复习时间。可以换个标签，或学习新卡保持节奏。")
        else -> localizedText(language, "No cards are due for this deck right now. If you want to keep momentum, learn up to 10 new cards and they will return on schedule.", "这个题库现在没有到期卡片。如果想继续推进，可以先学 10 张以内的新卡，它们会按计划回来复习。")
    }
}

@Composable
private fun ActiveReviewContent(
    card: Card?,
    isFavorite: Boolean,
    isAnswerRevealed: Boolean,
    onToggleReveal: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSubmitFeedback: (StudyFeedback) -> Unit,
    language: AppLanguage,
) {
    Column(verticalArrangement = Arrangement.spacedBy(RecallKitThemeTokens.SectionSpacing)) {
        RecallKitPanel(
            modifier = Modifier.animateContentSize(),
        ) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isAnswerRevealed) localizedText(language, "Back", "背面") else localizedText(language, "Front", "正面"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
                OutlinedButton(onClick = onToggleFavorite) {
                    Text(if (isFavorite) "★" else "☆")
                }
            }

            Text(
                text = card?.front ?: "",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (!isAnswerRevealed) {
                card?.hint?.takeIf { it.isNotBlank() }?.let { hint ->
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    )
                }

                OutlinedButton(onClick = onToggleReveal) {
                    Text(localizedText(language, "Reveal answer", "显示答案"))
                }
            } else {
                HorizontalDivider()

                Text(
                    text = card?.back ?: "",
                    style = MaterialTheme.typography.headlineMedium,
                )

                card?.explanation?.takeIf { it.isNotBlank() }?.let { explanation ->
                    DetailBlock(title = localizedText(language, "Explanation", "解释"), content = explanation)
                }

                card?.examples?.firstOrNull()?.let { example ->
                    DetailBlock(title = localizedText(language, "Example", "例句"), content = example)
                }

                card?.mnemonic?.takeIf { it.isNotBlank() }?.let { mnemonic ->
                    DetailBlock(title = localizedText(language, "Memory hook", "记忆点"), content = mnemonic)
                }

                card?.tags?.takeIf { it.isNotEmpty() }?.let { tags ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tags.take(3).forEach { tag ->
                            SummaryPill(text = tag)
                        }
                    }
                }

                if (card != null && (card.contentType != "text" || card.mediaRefs.isNotEmpty())) {
                    DetailBlock(
                        title = localizedText(language, "Media", "媒体"),
                        content = mediaPlaceholderText(language, card.mediaRefs.size),
                    )
                }
            }
        }

        if (isAnswerRevealed) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeedbackButton(
                    title = StudyFeedback.AGAIN.localizedLabel(language),
                    modifier = Modifier.weight(1f),
                    onClick = { onSubmitFeedback(StudyFeedback.AGAIN) },
                )
                FeedbackButton(
                    title = StudyFeedback.HARD.localizedLabel(language),
                    modifier = Modifier.weight(1f),
                    onClick = { onSubmitFeedback(StudyFeedback.HARD) },
                )
                FeedbackButton(
                    title = StudyFeedback.GOOD.localizedLabel(language),
                    modifier = Modifier.weight(1f),
                    onClick = { onSubmitFeedback(StudyFeedback.GOOD) },
                )
            }
        } else {
            Text(
                text = localizedText(language, "Reveal the answer before grading the review.", "先查看答案，再评价这张复习卡。"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )
        }
    }
}

@Composable
private fun MessagePanel(
    title: String,
    message: String,
    language: AppLanguage,
    onClose: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(RecallKitThemeTokens.SectionSpacing)) {
        RecallKitPanel {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )
        }

        Button(onClick = onClose) {
            Text(localizedText(language, "Close", "关闭"))
        }
    }
}

@Composable
private fun CompletionPanel(
    summary: ReviewSessionSummary?,
    language: AppLanguage,
    onClose: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(RecallKitThemeTokens.SectionSpacing)) {
        RecallKitPanel {
            Text(localizedText(language, "Review complete", "本轮复习完成"), style = MaterialTheme.typography.titleLarge)
            Text(
                text = localizedText(language, "Your due cards for this round have been rescheduled locally.", "本轮到期卡片已经在本地重新排期。"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )

            summary?.let {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryPill(text = cardCountText(language, it.reviewedCount))
                    SummaryPill(text = "${StudyFeedback.AGAIN.localizedLabel(language)} ${it.againCount}")
                    SummaryPill(text = "${StudyFeedback.HARD.localizedLabel(language)} ${it.hardCount}")
                    SummaryPill(text = "${StudyFeedback.GOOD.localizedLabel(language)} ${it.goodCount}")
                }
            }
        }

        Button(onClick = onClose) {
            Text(localizedText(language, "Close", "关闭"))
        }
    }
}

@Composable
private fun DetailBlock(
    title: String,
    content: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
        )
        Text(
            text = content,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun SummaryPill(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(999.dp),
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun FeedbackButton(
    title: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
    ) {
        Text(title)
    }
}

@Preview
@Composable
private fun ReviewScreenPreview() {
    RecallKitTheme {
        ReviewScreen(
            uiState = ReviewUiState(
                deckTitle = DeckPreviewSamples.items.first().title,
                tagFilter = null,
                favoriteOnly = false,
                progressText = "1 / 3",
                screenState = ReviewScreenState.ACTIVE,
                currentCard = Card(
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
                isAnswerRevealed = true,
            ),
            language = AppLanguage.ENGLISH,
            onClose = {},
            onToggleReveal = {},
            onToggleFavorite = {},
            onSubmitFeedback = {},
        )
    }
}
