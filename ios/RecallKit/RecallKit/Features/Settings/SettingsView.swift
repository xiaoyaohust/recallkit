import SwiftUI
import SwiftData
import UniformTypeIdentifiers

struct SettingsView: View {
    @Environment(\.modelContext) private var modelContext
    @Environment(\.recallKitLanguage) private var language
    @AppStorage("recallkit.language") private var languageRawValue = AppLanguage.english.rawValue
    @AppStorage("recallkit.reminder.enabled") private var reminderEnabled = false
    @AppStorage("recallkit.reminder.minutesAfterMidnight") private var reminderMinutesAfterMidnight = 9 * 60
    @AppStorage("recallkit.goal.dailyNewCards") private var dailyNewCardLimit = 10
    @AppStorage("recallkit.goal.dailyReviewCards") private var dailyReviewCardLimit = 20
    @State private var resetConfirmationIsPresented = false
    @State private var deckImporterIsPresented = false
    @State private var progressExporterIsPresented = false
    @State private var progressExportDocument = RecallKitJSONDocument()
    @State private var statusMessage: String?

    let onProgressReset: () -> Void

    init(onProgressReset: @escaping () -> Void = {}) {
        self.onProgressReset = onProgressReset
    }

    private var strings: RecallKitStrings {
        RecallKitStrings(language)
    }

    private var notificationLanguage: AppLanguage {
        AppLanguage(rawValue: languageRawValue) ?? language
    }

    var body: some View {
        List {
            Section(strings.text("Language", "语言")) {
                Picker(strings.text("Interface language", "界面语言"), selection: $languageRawValue) {
                    ForEach(AppLanguage.allCases) { language in
                        Text(language.displayName)
                            .tag(language.rawValue)
                    }
                }
                .pickerStyle(.segmented)

                Text(strings.text("This changes RecallKit's interface language. Deck and card content keeps the language provided by the deck package.", "这里会切换 RecallKit 的界面语言。题库和卡片正文会保持题库包自身提供的语言。"))
                    .font(.system(.footnote, design: .rounded))
                    .foregroundStyle(Color.rkTextSecondary)
            }

            Section(strings.text("Help", "帮助")) {
                NavigationLink {
                    HelpView()
                } label: {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(strings.text("Help guide", "使用帮助"))
                        Text(strings.text("Learn how to use Home, Decks, Learn, Review, Stats, Settings, and offline backups.", "介绍首页、题库、学习、复习、统计、设置和离线备份的用法。"))
                            .font(.system(.footnote, design: .rounded))
                            .foregroundStyle(Color.rkTextSecondary)
                    }
                }
            }

            Section(strings.text("Reminders", "提醒")) {
                Toggle(strings.text("Daily study reminder", "每日学习提醒"), isOn: $reminderEnabled)
                    .onChange(of: reminderEnabled) { _, newValue in
                        syncNotification(isEnabled: newValue)
                    }

                DatePicker(
                    strings.text("Reminder time", "提醒时间"),
                    selection: reminderTimeBinding,
                    displayedComponents: .hourAndMinute
                )
                .disabled(!reminderEnabled)
            }

            Section(strings.text("Daily goals", "每日目标")) {
                Stepper(
                    strings.text("New cards per day: \(dailyNewCardLimit)", "每日新卡：\(dailyNewCardLimit)"),
                    value: $dailyNewCardLimit,
                    in: 1...50
                )

                Stepper(
                    strings.text("Review cap per day: \(dailyReviewCardLimit)", "每日复习上限：\(dailyReviewCardLimit)"),
                    value: $dailyReviewCardLimit,
                    in: 1...200,
                    step: 5
                )

                Text(strings.text("RecallKit uses these limits to keep each Learn or Review round focused instead of turning study into a marathon.", "RecallKit 会用这些限制保持每轮学习或复习足够聚焦，避免一次学成马拉松。"))
                    .font(.system(.footnote, design: .rounded))
                    .foregroundStyle(Color.rkTextSecondary)
            }

            Section(strings.text("Data", "数据")) {
                Button(strings.text("Import deck file", "导入题库文件")) {
                    deckImporterIsPresented = true
                }

                Button(strings.text("Export progress backup", "导出学习进度备份")) {
                    exportProgressBackup()
                }

                Button(strings.text("Reset local progress", "重置本地进度"), role: .destructive) {
                    resetConfirmationIsPresented = true
                }

                if let statusMessage {
                    Text(statusMessage)
                        .font(.system(.footnote, design: .rounded))
                        .foregroundStyle(Color.rkTextSecondary)
                }
            }

            Section(strings.text("Privacy", "隐私")) {
                Text(strings.text("All learning data stays on this device by default. RecallKit does not use accounts, cloud sync, or a remote API in this MVP.", "所有学习数据默认只保存在这台设备上。MVP 阶段 RecallKit 不使用账号、云同步或远端 API。"))
                    .foregroundStyle(Color.rkTextSecondary)
            }

            Section(strings.text("About", "关于")) {
                Text("RecallKit MVP")
                Text(strings.text("Offline spaced repetition for focused study.", "离线间隔重复，服务专注学习。"))
                    .foregroundStyle(Color.rkTextSecondary)
            }
        }
        .scrollContentBackground(.hidden)
        .background(Color.rkBackground)
        .navigationTitle(strings.text("Settings", "设置"))
        .alert(strings.text("Reset local progress?", "要重置本地进度吗？"), isPresented: $resetConfirmationIsPresented) {
            Button(strings.text("Cancel", "取消"), role: .cancel) {}
            Button(strings.text("Reset", "重置"), role: .destructive) {
                resetLocalProgress()
            }
        } message: {
            Text(strings.text("This removes card progress and study session history from this device. Bundled decks stay available offline.", "这会从本机删除卡片进度和学习记录。内置题库仍会离线可用。"))
        }
        .fileImporter(
            isPresented: $deckImporterIsPresented,
            allowedContentTypes: deckImporterContentTypes,
            allowsMultipleSelection: false,
            onCompletion: handleDeckImport
        )
        .fileExporter(
            isPresented: $progressExporterIsPresented,
            document: progressExportDocument,
            contentType: .json,
            defaultFilename: "recallkit-progress-backup"
        ) { result in
            switch result {
            case .success:
                statusMessage = strings.text("Progress backup exported.", "学习进度备份已导出。")
            case let .failure(error):
                statusMessage = strings.text("Export failed: \(error.localizedDescription)", "导出失败：\(error.localizedDescription)")
            }
        }
        .task {
            syncNotification(isEnabled: reminderEnabled)
        }
        .onChange(of: languageRawValue) { _, _ in
            syncNotification(isEnabled: reminderEnabled)
        }
    }

    private var reminderTimeBinding: Binding<Date> {
        Binding {
            Calendar.current.date(
                bySettingHour: reminderMinutesAfterMidnight / 60,
                minute: reminderMinutesAfterMidnight % 60,
                second: 0,
                of: .now
            ) ?? .now
        } set: { newValue in
            let components = Calendar.current.dateComponents([.hour, .minute], from: newValue)
            reminderMinutesAfterMidnight = (components.hour ?? 9) * 60 + (components.minute ?? 0)
            syncNotification(isEnabled: reminderEnabled)
        }
    }

    private var deckImporterContentTypes: [UTType] {
        var types: [UTType] = [.json, .plainText, .text]
        if let csvType = UTType(filenameExtension: "csv") {
            types.append(csvType)
        }
        if let tsvType = UTType(filenameExtension: "tsv") {
            types.append(tsvType)
        }
        return types
    }

    private func syncNotification(isEnabled: Bool) {
        let selectedLanguage = notificationLanguage
        Task {
            do {
                try await LocalNotificationScheduler.syncDailyReminder(
                    isEnabled: isEnabled,
                    minutesAfterMidnight: reminderMinutesAfterMidnight,
                    language: selectedLanguage
                )
            } catch {
                await MainActor.run {
                    statusMessage = strings.text("Reminder could not be updated: \(error.localizedDescription)", "提醒无法更新：\(error.localizedDescription)")
                }
            }
        }
    }

    private func handleDeckImport(_ result: Result<[URL], Error>) {
        do {
            guard let sourceURL = try result.get().first else {
                statusMessage = strings.text("No deck package was selected.", "没有选择题库包。")
                return
            }

            let isSecurityScoped = sourceURL.startAccessingSecurityScopedResource()
            defer {
                if isSecurityScoped {
                    sourceURL.stopAccessingSecurityScopedResource()
                }
            }

            let importedDeck = try ImportedDeckStore.importAnyPackage(
                from: sourceURL,
                languageCode: language.rawValue
            )
            onProgressReset()
            statusMessage = strings.text("Imported deck: \(importedDeck.deck.title).", "已导入题库：\(importedDeck.deck.title)。")
        } catch {
            statusMessage = strings.text("Import failed: \(error.localizedDescription)", "导入失败：\(error.localizedDescription)")
        }
    }

    private func exportProgressBackup() {
        do {
            let data = try LearningDataBackupExporter.makeBackupData(context: modelContext)
            progressExportDocument = RecallKitJSONDocument(data: data)
            progressExporterIsPresented = true
        } catch {
            statusMessage = strings.text("Export failed: \(error.localizedDescription)", "导出失败：\(error.localizedDescription)")
        }
    }

    private func resetLocalProgress() {
        do {
            try LocalDataResetter.resetLearningData(context: modelContext)
            onProgressReset()
            statusMessage = strings.text("Local progress has been reset.", "本地进度已重置。")
        } catch {
            statusMessage = strings.text("Reset failed: \(error.localizedDescription)", "重置失败：\(error.localizedDescription)")
        }
    }
}

#Preview {
    NavigationStack {
        SettingsView()
    }
    .modelContainer(for: [CardProgressRecord.self, StudySessionRecord.self], inMemory: true)
}
