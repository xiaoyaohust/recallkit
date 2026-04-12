package com.recallkit.feature.decks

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.recallkit.core.designsystem.RecallKitPanel
import com.recallkit.core.designsystem.RecallKitTheme
import com.recallkit.core.designsystem.RecallKitThemeTokens
import com.recallkit.core.model.AppLanguage
import com.recallkit.core.model.DeckPreviewSamples
import com.recallkit.core.model.DeckSummary
import com.recallkit.core.model.DeckTagSummary
import com.recallkit.core.model.cardCountText
import com.recallkit.core.model.completedPercentText
import com.recallkit.core.model.dueCountText
import com.recallkit.core.model.introducedPercentText
import com.recallkit.core.model.localizedLabel
import com.recallkit.core.model.localizedStatusText
import com.recallkit.core.model.localizedText
import com.recallkit.core.model.minuteCountText
import com.recallkit.core.model.newCountText
import com.recallkit.core.model.tagReviewSummaryText

private const val ManualDeckIdPrefix = "custom-"

@Composable
fun DeckListScreen(
    decks: List<DeckSummary>,
    isLoading: Boolean,
    errorMessage: String?,
    language: AppLanguage,
    importStatusMessage: String?,
    onStartLearning: (DeckSummary) -> Unit,
    onStartReview: (DeckSummary) -> Unit,
    onStartTagReview: (DeckSummary, String) -> Unit,
    onStartFavoriteReview: (DeckSummary) -> Unit,
    onImportDeckPackage: () -> Unit,
    onCreateManualDeck: (String, String) -> Unit,
    onAddManualCard: (String, String, String, String, String, String) -> Unit,
    onPasteBulkText: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedDeckId by rememberSaveable { mutableStateOf<String?>(null) }
    var manualDeckDialogVisible by rememberSaveable { mutableStateOf(false) }
    var manualCardTargetDeckId by rememberSaveable { mutableStateOf<String?>(null) }
    val clipboardManager = LocalClipboardManager.current
    val selectedDeck = decks.firstOrNull { it.deck.id == selectedDeckId }
    val manualCardTargetDeck = decks.firstOrNull { it.deck.id == manualCardTargetDeckId }

    if (selectedDeck != null) {
        DeckDetailScreen(
            deck = selectedDeck,
            onBack = { selectedDeckId = null },
            onStartLearning = { onStartLearning(selectedDeck) },
            onStartReview = { onStartReview(selectedDeck) },
            onStartTagReview = { tag -> onStartTagReview(selectedDeck, tag) },
            onStartFavoriteReview = { onStartFavoriteReview(selectedDeck) },
            onAddManualCard = if (selectedDeck.deck.id.startsWith(ManualDeckIdPrefix)) {
                { manualCardTargetDeckId = selectedDeck.deck.id }
            } else {
                null
            },
            language = language,
            modifier = modifier,
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(RecallKitThemeTokens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(RecallKitThemeTokens.SectionSpacing),
        ) {
            Text(
                text = localizedText(language, "Decks", "题库"),
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                text = localizedText(language, "Choose a deck and keep the path simple.", "选择一个题库，保持路径清晰。"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )

            ImportDeckPanel(
                language = language,
                importStatusMessage = importStatusMessage,
                onImportDeckPackage = onImportDeckPackage,
                onCreateManualDeck = { manualDeckDialogVisible = true },
                onPasteBulkText = {
                    onPasteBulkText(clipboardManager.getText()?.text.orEmpty())
                },
            )

            when {
                isLoading -> {
                    RecallKitPanel {
                        CircularProgressIndicator()
                    }
                }

                errorMessage != null -> {
                    RecallKitPanel {
                        Text(localizedText(language, "Unable to load deck library", "无法加载题库列表"), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                        )
                        Button(onClick = onRetry) {
                            Text(localizedText(language, "Retry", "重试"))
                        }
                    }
                }

                else -> decks.forEach { deck ->
                    DeckRow(
                        deck = deck,
                        language = language,
                        onOpenDetail = { selectedDeckId = deck.deck.id },
                        onStartLearning = { onStartLearning(deck) },
                        onStartReview = { onStartReview(deck) },
                    )
                }
            }
        }
    }

    if (manualDeckDialogVisible) {
        ManualDeckDialog(
            language = language,
            onDismiss = { manualDeckDialogVisible = false },
            onSave = { title, description ->
                manualDeckDialogVisible = false
                onCreateManualDeck(title, description)
            },
        )
    }

    manualCardTargetDeck?.let { targetDeck ->
        ManualCardDialog(
            language = language,
            deckTitle = targetDeck.deck.title,
            onDismiss = { manualCardTargetDeckId = null },
            onSave = { front, back, hint, explanation, tags ->
                manualCardTargetDeckId = null
                onAddManualCard(targetDeck.deck.id, front, back, hint, explanation, tags)
            },
        )
    }
}

@Composable
private fun ImportDeckPanel(
    language: AppLanguage,
    importStatusMessage: String?,
    onImportDeckPackage: () -> Unit,
    onCreateManualDeck: () -> Unit,
    onPasteBulkText: () -> Unit,
) {
    RecallKitPanel {
        Text(localizedText(language, "Have your own deck?", "有自己的题库吗？"), style = MaterialTheme.typography.titleLarge)
        Text(
            text = localizedText(language, "Create cards directly in RecallKit, or import a RecallKit deck package JSON for offline study.", "可以直接在 RecallKit 里制作卡片，也可以导入 RecallKit 题库 JSON 包离线学习。"),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onCreateManualDeck) {
                Text(localizedText(language, "Create custom deck", "新建自定义题库"))
            }
            OutlinedButton(onClick = onImportDeckPackage) {
                Text(localizedText(language, "Import file", "导入文件"))
            }
        }
        OutlinedButton(onClick = onPasteBulkText) {
            Text(localizedText(language, "Paste CSV / TSV / text list", "粘贴 CSV / TSV / 文本词表"))
        }
        importStatusMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )
        }
    }
}

@Composable
private fun DeckRow(
    deck: DeckSummary,
    language: AppLanguage,
    onOpenDetail: () -> Unit,
    onStartLearning: () -> Unit,
    onStartReview: () -> Unit,
) {
    RecallKitPanel {
        Text(deck.deck.title, style = MaterialTheme.typography.titleLarge)
        Text(
            text = deck.deck.description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricPill(cardCountText(language, deck.cardCount))
            MetricPill(newCountText(language, deck.newCount))
            MetricPill(dueCountText(language, deck.dueCount))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricPill(deck.localizedStatusText(language))
            MetricPill(completedPercentText(language, deck.completionPercentText))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = onStartLearning,
                enabled = deck.newCount > 0,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (deck.newCount > 0) localizedText(language, "Learn", "学习") else localizedText(language, "All introduced", "已全部引入"))
            }
            OutlinedButton(
                onClick = onStartReview,
                enabled = deck.dueCount > 0,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (deck.dueCount > 0) localizedText(language, "Review", "复习") else localizedText(language, "No due cards", "暂无待复习"))
            }
        }
        TextButton(onClick = onOpenDetail) {
            Text(localizedText(language, "View deck details", "查看题库详情"))
        }
    }
}

@Composable
private fun DeckDetailScreen(
    deck: DeckSummary,
    onBack: () -> Unit,
    onStartLearning: () -> Unit,
    onStartReview: () -> Unit,
    onStartTagReview: (String) -> Unit,
    onStartFavoriteReview: () -> Unit,
    onAddManualCard: (() -> Unit)?,
    language: AppLanguage,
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
        TextButton(onClick = onBack) {
            Text(localizedText(language, "Back to decks", "返回题库"))
        }

        RecallKitPanel {
            Text(deck.deck.title, style = MaterialTheme.typography.displaySmall)
            Text(
                text = deck.deck.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricPill(deck.deck.category)
                MetricPill(deck.deck.language.uppercase())
                MetricPill(minuteCountText(language, deck.deck.estimatedMinutes))
                MetricPill("v${deck.deck.version}")
            }
            Text(
                text = deck.contentState.localizedLabel(language),
                style = MaterialTheme.typography.bodyMedium,
                color = if (deck.contentState.status.name == "UPDATED") {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                },
            )
        }

        RecallKitPanel {
            Text(localizedText(language, "Progress", "学习进度"), style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatBlock(title = localizedText(language, "Cards", "卡片"), value = deck.cardCount.toString(), modifier = Modifier.weight(1f))
                StatBlock(title = localizedText(language, "New", "新卡"), value = deck.newCount.toString(), modifier = Modifier.weight(1f))
                StatBlock(title = localizedText(language, "Due", "待复习"), value = deck.dueCount.toString(), modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatBlock(title = localizedText(language, "Favorites", "收藏"), value = deck.favoriteCount.toString(), modifier = Modifier.weight(1f))
                StatBlock(title = localizedText(language, "Media", "媒体"), value = deck.mediaCardCount.toString(), modifier = Modifier.weight(1f))
            }
            MetricPill(introducedPercentText(language, deck.completionPercentText))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = onStartLearning,
                    enabled = deck.newCount > 0,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (deck.newCount > 0) localizedText(language, "Learn new cards", "学习新卡") else localizedText(language, "All introduced", "新卡已学完"))
                }
                OutlinedButton(
                    onClick = onStartReview,
                    enabled = deck.dueCount > 0,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (deck.dueCount > 0) localizedText(language, "Review due cards", "复习到期卡片") else localizedText(language, "No due cards", "暂无待复习"))
                }
            }
            OutlinedButton(
                onClick = onStartFavoriteReview,
                enabled = deck.favoriteCount > 0,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (deck.favoriteCount > 0) localizedText(language, "Review favorite cards", "复习收藏卡片") else localizedText(language, "No favorite cards yet", "还没有收藏卡片"))
            }
        }

        if (onAddManualCard != null) {
            RecallKitPanel {
                Text(localizedText(language, "Custom deck tools", "自定义题库工具"), style = MaterialTheme.typography.titleLarge)
                Text(
                    text = localizedText(language, "Add your own text cards. They will be saved locally and included in Learn, Review, Search, and Stats.", "添加你自己的文本卡片。它们会保存在本机，并自动进入学习、复习、搜索和统计。"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
                Button(onClick = onAddManualCard) {
                    Text(localizedText(language, "Add card", "添加卡片"))
                }
            }
        }

        RecallKitPanel {
            Text(localizedText(language, "Review by tag", "按标签复习"), style = MaterialTheme.typography.titleLarge)
            if (deck.tagSummaries.isEmpty()) {
                Text(
                    text = localizedText(language, "No tags are available for this deck yet.", "这个题库暂时没有可用标签。"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    deck.tagSummaries.forEach { tagSummary ->
                        TagReviewRow(
                            tagSummary = tagSummary,
                            language = language,
                            onStartReview = { onStartTagReview(tagSummary.tag) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TagReviewRow(
    tagSummary: DeckTagSummary,
    language: AppLanguage,
    onStartReview: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tagSummary.tag, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = tagReviewSummaryText(language, tagSummary.cardCount, tagSummary.dueCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )
        }
        OutlinedButton(
            onClick = onStartReview,
            enabled = tagSummary.dueCount > 0,
        ) {
            Text(if (tagSummary.dueCount > 0) localizedText(language, "Review", "复习") else localizedText(language, "No due", "暂无到期"))
        }
    }
}

@Composable
private fun ManualDeckDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(localizedText(language, "New custom deck", "新建自定义题库")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(localizedText(language, "Title", "标题")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(localizedText(language, "Description", "描述")) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = localizedText(language, "After creating the deck, open its detail page to add cards. Everything stays offline on this device.", "创建题库后，进入题库详情页即可继续添加卡片。所有内容都会离线保存在本机。"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, description) },
                enabled = title.isNotBlank(),
            ) {
                Text(localizedText(language, "Create", "创建"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(localizedText(language, "Cancel", "取消"))
            }
        },
    )
}

@Composable
private fun ManualCardDialog(
    language: AppLanguage,
    deckTitle: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit,
) {
    var front by rememberSaveable { mutableStateOf("") }
    var back by rememberSaveable { mutableStateOf("") }
    var hint by rememberSaveable { mutableStateOf("") }
    var explanation by rememberSaveable { mutableStateOf("") }
    var tags by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(localizedText(language, "Add card", "添加卡片")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = deckTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text(localizedText(language, "Front", "正面")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it },
                    label = { Text(localizedText(language, "Back", "背面")) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = hint,
                    onValueChange = { hint = it },
                    label = { Text(localizedText(language, "Hint", "提示")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = explanation,
                    onValueChange = { explanation = it },
                    label = { Text(localizedText(language, "Explanation", "解释")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text(localizedText(language, "Tags, separated by commas", "标签，用逗号分隔")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(front, back, hint, explanation, tags) },
                enabled = front.isNotBlank() && back.isNotBlank(),
            ) {
                Text(localizedText(language, "Save", "保存"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(localizedText(language, "Cancel", "取消"))
            }
        },
    )
}

@Composable
private fun StatBlock(
    title: String,
    value: String,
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
private fun DeckListPreview() {
    RecallKitTheme {
        DeckListScreen(
            decks = DeckPreviewSamples.deckSummaries,
            isLoading = false,
            errorMessage = null,
            language = AppLanguage.ENGLISH,
            importStatusMessage = null,
            onStartLearning = {},
            onStartReview = {},
            onStartTagReview = { _, _ -> },
            onStartFavoriteReview = {},
            onImportDeckPackage = {},
            onCreateManualDeck = { _, _ -> },
            onAddManualCard = { _, _, _, _, _, _ -> },
            onPasteBulkText = {},
            onRetry = {},
        )
    }
}
