import SwiftUI

struct ManualCardEditorView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.recallKitLanguage) private var language
    @State private var front = ""
    @State private var back = ""
    @State private var hint = ""
    @State private var explanation = ""
    @State private var tags = ""

    let deckTitle: String
    let onSave: (ManualCardDraft) -> Void

    private var strings: RecallKitStrings {
        RecallKitStrings(language)
    }

    private var canSave: Bool {
        !front.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty &&
            !back.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    var body: some View {
        NavigationStack {
            Form {
                Section(deckTitle) {
                    TextField(strings.text("Front", "正面"), text: $front, axis: .vertical)
                        .lineLimit(2...6)
                    TextField(strings.text("Back", "背面"), text: $back, axis: .vertical)
                        .lineLimit(2...8)
                }

                Section(strings.text("Optional details", "可选信息")) {
                    TextField(strings.text("Hint", "提示"), text: $hint, axis: .vertical)
                        .lineLimit(1...3)
                    TextField(strings.text("Explanation", "解释"), text: $explanation, axis: .vertical)
                        .lineLimit(2...6)
                    TextField(strings.text("Tags, separated by commas", "标签，用逗号分隔"), text: $tags)
                }

                Section {
                    Text(strings.text(
                        "Manual cards use the same spaced repetition flow as imported and bundled cards.",
                        "手动卡片会使用和导入题库、内置题库相同的间隔重复学习流程。"
                    ))
                    .font(.system(.footnote, design: .rounded))
                    .foregroundStyle(Color.rkTextSecondary)
                }
            }
            .navigationTitle(strings.text("Add card", "添加卡片"))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(strings.text("Cancel", "取消")) {
                        dismiss()
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.text("Save", "保存")) {
                        onSave(
                            ManualCardDraft(
                                front: front,
                                back: back,
                                hint: hint,
                                explanation: explanation,
                                tags: parsedTags
                            )
                        )
                        dismiss()
                    }
                    .disabled(!canSave)
                }
            }
        }
    }

    private var parsedTags: [String] {
        tags
            .components(separatedBy: CharacterSet(charactersIn: ",，;；"))
            .flatMap { value in
                value.split(separator: " ").map(String.init)
            }
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty }
    }
}

#Preview {
    ManualCardEditorView(deckTitle: "My deck") { _ in }
        .environment(\.recallKitLanguage, .simplifiedChinese)
}
