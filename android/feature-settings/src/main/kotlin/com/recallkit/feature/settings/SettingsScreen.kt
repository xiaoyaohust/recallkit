package com.recallkit.feature.settings

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.recallkit.core.designsystem.RecallKitPanel
import com.recallkit.core.designsystem.RecallKitTheme
import com.recallkit.core.designsystem.RecallKitThemeTokens
import com.recallkit.core.model.AppLanguage
import com.recallkit.core.model.localizedText

@Composable
fun SettingsRoute(
    language: AppLanguage,
    onProgressReset: () -> Unit,
    onLanguageChanged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.factory(application),
    )
    val uiState by viewModel.uiState.collectAsState()

    SettingsScreen(
        uiState = uiState,
        language = language,
        onReminderEnabledChange = viewModel::setReminderEnabled,
        onShiftReminderMinutes = viewModel::shiftReminderMinutes,
        onDailyNewCardLimitChange = viewModel::setDailyNewCardLimit,
        onDailyReviewCardLimitChange = viewModel::setDailyReviewCardLimit,
        onLanguageChange = { nextLanguage -> viewModel.setLanguage(nextLanguage, onLanguageChanged) },
        onImportDeckPackage = { uriString -> viewModel.importDeckPackage(uriString, onProgressReset) },
        onExportProgressBackup = viewModel::exportProgressBackup,
        onResetLocalProgress = { viewModel.resetLocalProgress(onProgressReset) },
        onNotificationPermissionDenied = viewModel::showPermissionDeniedMessage,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    language: AppLanguage,
    onReminderEnabledChange: (Boolean) -> Unit,
    onShiftReminderMinutes: (Int) -> Unit,
    onDailyNewCardLimitChange: (Int) -> Unit,
    onDailyReviewCardLimitChange: (Int) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onImportDeckPackage: (String) -> Unit,
    onExportProgressBackup: (String) -> Unit,
    onResetLocalProgress: () -> Unit,
    onNotificationPermissionDenied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var resetDialogVisible by remember { mutableStateOf(false) }
    var helpVisible by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onReminderEnabledChange(true)
        } else {
            onReminderEnabledChange(false)
            onNotificationPermissionDenied()
        }
    }
    val deckImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onImportDeckPackage(it.toString()) }
    }
    val progressExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { onExportProgressBackup(it.toString()) }
    }

    if (helpVisible) {
        HelpScreen(
            language = language,
            onBack = { helpVisible = false },
            modifier = modifier,
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(RecallKitThemeTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(RecallKitThemeTokens.SectionSpacing),
    ) {
        Text(localizedText(language, "Settings", "设置"), style = MaterialTheme.typography.displaySmall)

        if (uiState.isLoading) {
            RecallKitPanel {
                CircularProgressIndicator()
            }
        } else {
            RecallKitPanel {
                Text(localizedText(language, "Language", "语言"), style = MaterialTheme.typography.titleLarge)
                Text(
                    text = localizedText(language, "Change RecallKit's interface language. Deck and card content keeps the language provided by the deck package.", "切换 RecallKit 的界面语言。题库和卡片正文会保持题库包自身提供的语言。"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppLanguage.entries.forEach { option ->
                        OutlinedButton(
                            onClick = { onLanguageChange(option) },
                            enabled = language != option,
                        ) {
                            Text(option.displayName)
                        }
                    }
                }
            }

            RecallKitPanel {
                Text(localizedText(language, "Help", "帮助"), style = MaterialTheme.typography.titleLarge)
                Text(
                    text = localizedText(language, "Not sure where to start? Open the help guide for Home, Decks, Learn, Review, Stats, Settings, and offline backups.", "不知道怎么开始？这里有一份使用说明，按功能讲清楚首页、题库、学习、复习、统计和离线备份。"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
                OutlinedButton(onClick = { helpVisible = true }) {
                    Text(localizedText(language, "Open help guide", "打开使用帮助"))
                }
            }

            RecallKitPanel {
                Text(localizedText(language, "Reminders", "提醒"), style = MaterialTheme.typography.titleLarge)
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(localizedText(language, "Daily study reminder", "每日学习提醒"), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = localizedText(language, "Reminder time: ${uiState.reminderTimeText}", "提醒时间：${uiState.reminderTimeText}"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                        )
                    }
                    Switch(
                        checked = uiState.reminderEnabled,
                        onCheckedChange = { checked ->
                            if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val permissionState = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                )
                                if (permissionState == PackageManager.PERMISSION_GRANTED) {
                                    onReminderEnabledChange(true)
                                } else {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                onReminderEnabledChange(checked)
                            }
                        },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { onShiftReminderMinutes(-15) },
                        enabled = uiState.reminderEnabled,
                    ) {
                        Text(localizedText(language, "-15 min", "-15 分钟"))
                    }
                    OutlinedButton(
                        onClick = { onShiftReminderMinutes(15) },
                        enabled = uiState.reminderEnabled,
                    ) {
                        Text(localizedText(language, "+15 min", "+15 分钟"))
                    }
                }
            }

            RecallKitPanel {
                Text(localizedText(language, "Daily goals", "每日目标"), style = MaterialTheme.typography.titleLarge)
                GoalStepper(
                    title = localizedText(language, "New cards per day", "每日新卡"),
                    value = uiState.dailyNewCardLimit,
                    language = language,
                    onDecrease = { onDailyNewCardLimitChange(uiState.dailyNewCardLimit - 1) },
                    onIncrease = { onDailyNewCardLimitChange(uiState.dailyNewCardLimit + 1) },
                )
                GoalStepper(
                    title = localizedText(language, "Review cap per day", "每日复习上限"),
                    value = uiState.dailyReviewCardLimit,
                    language = language,
                    onDecrease = { onDailyReviewCardLimitChange(uiState.dailyReviewCardLimit - 5) },
                    onIncrease = { onDailyReviewCardLimitChange(uiState.dailyReviewCardLimit + 5) },
                )
            }

            RecallKitPanel {
                Text(localizedText(language, "Data", "数据"), style = MaterialTheme.typography.titleLarge)
                Text(
                    text = localizedText(language, "Reset removes local card progress and session history. Bundled decks stay available offline.", "重置会删除本地卡片进度和学习记录。内置题库仍会离线可用。"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
                OutlinedButton(
                    onClick = {
                        deckImportLauncher.launch(
                            arrayOf("application/json", "text/json", "text/plain", "text/csv", "text/tab-separated-values", "*/*")
                        )
                    },
                ) {
                    Text(localizedText(language, "Import deck file", "导入题库文件"))
                }
                OutlinedButton(
                    onClick = {
                        progressExportLauncher.launch("recallkit-progress-backup.json")
                    },
                ) {
                    Text(localizedText(language, "Export progress backup", "导出学习进度备份"))
                }
                Button(onClick = { resetDialogVisible = true }) {
                    Text(localizedText(language, "Reset local progress", "重置本地进度"))
                }
            }

            RecallKitPanel {
                Text(localizedText(language, "Privacy", "隐私"), style = MaterialTheme.typography.titleLarge)
                Text(
                    text = localizedText(language, "All learning data stays on this device by default. RecallKit does not use accounts, cloud sync, or a remote API in this MVP.", "所有学习数据默认只保存在这台设备上。MVP 阶段 RecallKit 不使用账号、云同步或远端 API。"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
            }

            RecallKitPanel {
                Text(localizedText(language, "About", "关于"), style = MaterialTheme.typography.titleLarge)
                Text("RecallKit MVP", style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = localizedText(language, "Offline spaced repetition for focused study.", "离线间隔重复，服务专注学习。"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
            }

            uiState.statusMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
            }
        }
    }

    if (resetDialogVisible) {
        AlertDialog(
            onDismissRequest = { resetDialogVisible = false },
            title = { Text(localizedText(language, "Reset local progress?", "要重置本地进度吗？")) },
            text = { Text(localizedText(language, "This removes card progress and study session history from this device.", "这会从本机删除卡片进度和学习记录。")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        resetDialogVisible = false
                        onResetLocalProgress()
                    },
                ) {
                    Text(localizedText(language, "Reset", "重置"))
                }
            },
            dismissButton = {
                TextButton(onClick = { resetDialogVisible = false }) {
                    Text(localizedText(language, "Cancel", "取消"))
                }
            },
        )
    }
}

@Composable
private fun GoalStepper(
    title: String,
    value: Int,
    language: AppLanguage,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = localizedText(language, "$value cards", "$value 张卡片"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onDecrease) {
                Text("-")
            }
            OutlinedButton(onClick = onIncrease) {
                Text("+")
            }
        }
    }
}

@Preview
@Composable
private fun SettingsPreview() {
    RecallKitTheme {
        SettingsScreen(
            uiState = SettingsUiState(
                isLoading = false,
                reminderEnabled = true,
                reminderMinutesAfterMidnight = 9 * 60,
                statusMessage = "Daily reminder enabled.",
            ),
            language = AppLanguage.ENGLISH,
            onReminderEnabledChange = {},
            onShiftReminderMinutes = {},
            onDailyNewCardLimitChange = {},
            onDailyReviewCardLimitChange = {},
            onLanguageChange = {},
            onImportDeckPackage = {},
            onExportProgressBackup = {},
            onResetLocalProgress = {},
            onNotificationPermissionDenied = {},
        )
    }
}
