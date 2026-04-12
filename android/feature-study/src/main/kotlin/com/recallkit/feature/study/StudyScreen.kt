package com.recallkit.feature.study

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
fun StudyRoute(
    deck: Deck?,
    language: AppLanguage,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: StudySessionViewModel = viewModel(
        key = "study-${deck?.id ?: "missing"}",
        factory = StudySessionViewModel.factory(application, deck),
    )
    val uiState by viewModel.uiState.collectAsState()

    StudyScreen(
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
fun StudyScreen(
    uiState: StudyUiState,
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
            .padding(RecallKitThemeTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(RecallKitThemeTokens.SectionSpacing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (uiState.deckTitle == "Study") localizedText(language, "Study", "学习") else uiState.deckTitle,
                    style = MaterialTheme.typography.displaySmall,
                )
                Text(
                    text = localizedText(language, "Learn new cards with a calm, focused flow.", "用安静、专注的流程学习新卡。"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
            }

            SummaryPill(text = uiState.progressText)
        }

        when (uiState.screenState) {
            StudyScreenState.LOADING -> {
                RecallKitPanel {
                    CircularProgressIndicator()
                }
            }

            StudyScreenState.EMPTY -> {
                MessagePanel(
                    title = localizedText(language, "No new cards left", "没有新卡了"),
                    message = localizedText(language, "This deck has no new cards left. You're caught up on introductions; come back for review when cards are due.", "这个题库的新卡已经学完。等卡片到期后，再回来复习即可。"),
                    language = language,
                    onClose = onClose,
                )
            }

            StudyScreenState.ERROR -> {
                MessagePanel(
                    title = localizedText(language, "Unable to start learning", "无法开始学习"),
                    message = localizedStudyErrorMessage(uiState.message, language),
                    language = language,
                    onClose = onClose,
                )
            }

            StudyScreenState.COMPLETED -> {
                CompletionPanel(
                    summary = uiState.summary,
                    language = language,
                    onClose = onClose,
                )
            }

            StudyScreenState.ACTIVE -> {
                ActiveStudyContent(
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

private fun localizedStudyErrorMessage(
    message: String?,
    language: AppLanguage,
): String {
    return when (message) {
        null -> localizedText(language, "An unexpected error occurred.", "发生了一个意外错误。")
        "No deck selected for learning." -> localizedText(language, "No deck selected for learning.", "没有选择要学习的题库。")
        "Failed to save learning progress." -> localizedText(language, "Failed to save learning progress.", "学习进度保存失败。")
        "Failed to update favorite state." -> localizedText(language, "Failed to update favorite state.", "收藏状态更新失败。")
        "Failed to prepare the learn session." -> localizedText(language, "Failed to prepare the learn session.", "学习卡片准备失败。")
        else -> message
    }
}

@Composable
private fun ActiveStudyContent(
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
                text = localizedText(language, "Reveal the answer before grading the card.", "先查看答案，再评价这张卡。"),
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
    summary: LearnSessionSummary?,
    language: AppLanguage,
    onClose: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(RecallKitThemeTokens.SectionSpacing)) {
        RecallKitPanel {
            Text(localizedText(language, "Session complete", "本轮学习完成"), style = MaterialTheme.typography.titleLarge)
            Text(
                text = localizedText(language, "You finished today's new-card batch for this deck.", "你已经完成这个题库今天的新卡批次。"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )

            summary?.let {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryPill(text = cardCountText(language, it.studiedCount))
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
private fun StudyScreenPreview() {
    RecallKitTheme {
        StudyScreen(
            uiState = StudyUiState(
                deckTitle = DeckPreviewSamples.items.first().title,
                progressText = "1 / 3",
                screenState = StudyScreenState.ACTIVE,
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
