import SwiftUI

struct ManualDeckEditorView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.recallKitLanguage) private var language
    @State private var title = ""
    @State private var description = ""

    let onSave: (ManualDeckDraft) -> Void

    private var strings: RecallKitStrings {
        RecallKitStrings(language)
    }

    private var canSave: Bool {
        !title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    var body: some View {
        NavigationStack {
            Form {
                Section(strings.text("Deck", "题库")) {
                    TextField(strings.text("Title", "标题"), text: $title)
                    TextField(
                        strings.text("Description", "描述"),
                        text: $description,
                        axis: .vertical
                    )
                    .lineLimit(3...5)
                }

                Section {
                    Text(strings.text(
                        "After creating the deck, open its detail page to add cards. Everything stays offline on this device.",
                        "创建题库后，进入题库详情页即可继续添加卡片。所有内容都会离线保存在本机。"
                    ))
                    .font(.system(.footnote, design: .rounded))
                    .foregroundStyle(Color.rkTextSecondary)
                }
            }
            .navigationTitle(strings.text("New custom deck", "新建自定义题库"))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(strings.text("Cancel", "取消")) {
                        dismiss()
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.text("Create", "创建")) {
                        onSave(
                            ManualDeckDraft(
                                title: title,
                                description: description,
                                languageCode: language.rawValue
                            )
                        )
                        dismiss()
                    }
                    .disabled(!canSave)
                }
            }
        }
    }
}

#Preview {
    ManualDeckEditorView { _ in }
        .environment(\.recallKitLanguage, .simplifiedChinese)
}
