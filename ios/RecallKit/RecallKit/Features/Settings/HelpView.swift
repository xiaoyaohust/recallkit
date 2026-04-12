import SwiftUI

struct HelpView: View {
    @Environment(\.recallKitLanguage) private var language

    private var strings: RecallKitStrings {
        RecallKitStrings(language)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.large) {
                Text(strings.text("RecallKit Help", "RecallKit 使用帮助"))
                    .font(.system(size: 32, weight: .bold, design: .rounded))
                    .foregroundStyle(Color.rkTextPrimary)

                Text(strings.text(
                    "If this is your first time using RecallKit, start with the flow below. This page explains the main features and the recommended study rhythm.",
                    "如果你第一次使用 RecallKit，可以按下面的顺序开始。这个页面只讲 App 的主要功能和推荐用法。"
                ))
                    .font(.system(.body, design: .rounded))
                    .foregroundStyle(Color.rkTextSecondary)

                helpSection(
                    title: strings.text("1. Start on Home each day", "1. 每天打开后先看首页"),
                    body: strings.text(
                        "Home tells you what to do next. If cards are due, review them first. If nothing is due today, learn a small batch of new cards. You can also jump to Decks, Stats, and Settings from Home.",
                        "首页会告诉你今天最应该做什么：如果有到期卡片，优先开始复习；如果今天没有待复习，就学习一小批新卡。你也可以从首页快速进入题库、统计和设置。"
                    )
                )

                helpSection(
                    title: strings.text("2. Choose what to study from Decks", "2. 在题库里选择学习内容"),
                    body: strings.text(
                        "The Decks list shows card count, new cards, due cards, and completion for each deck. You can create a custom deck, import JSON/CSV/TSV/TXT files, paste a bulk list from the clipboard, or open a deck detail page to learn, review, and review by tag.",
                        "题库列表会显示每个 deck 的卡片数量、新卡数量、待复习数量和完成度。你可以新建自定义题库、导入 JSON/CSV/TSV/TXT 文件、从剪贴板粘贴批量词表，也可以点进题库详情开始学习、复习或按标签复习。"
                    )
                )

                helpSection(
                    title: strings.text("3. How Learn works", "3. 学习新卡怎么用"),
                    body: strings.text(
                        "Learn shows the front of a card first. Try to answer in your head, then reveal the back. After reading the answer, choose Again, Hard, or Good. RecallKit saves your result locally and schedules future review.",
                        "学习模式会先显示卡片正面。先在心里回答，再点“显示答案”查看背面解释。看完后选择 Again / Hard / Good（中文界面为“不会 / 模糊 / 会了”）。RecallKit 会把你的选择保存到本地，并安排后续复习时间。"
                    )
                )

                helpSection(
                    title: strings.text("4. Review due cards", "4. 复习到期卡片"),
                    body: strings.text(
                        "Review only pulls cards that are due. After you grade a card, the next one appears immediately. If you choose Again, that card appears again later in the same round so you can reinforce it right away. A summary appears when the round ends.",
                        "复习模式只会取出已经到期的卡片。每张卡评价完成后会进入下一张；如果点“不会”，这张卡会在本轮稍后再出现一次，帮助你立刻补强。复习结束后会看到本轮总结。"
                    )
                )

                helpSection(
                    title: strings.text("5. Favorites and weak areas", "5. 收藏和难题"),
                    body: strings.text(
                        "Tap the star while learning or reviewing to favorite a card. Favorite cards can be reviewed from the deck detail page, which is useful before an exam. Stats also uses Again and Hard results to surface weak tags so you can see which topics need attention.",
                        "学习或复习时可以点星标收藏卡片。收藏卡片会出现在题库详情的“复习收藏卡片”入口里，适合考前重点过一遍。统计页也会根据“不会 / 模糊”的反馈整理薄弱标签，帮助你发现最容易错的知识点。"
                    )
                )

                helpSection(
                    title: strings.text("6. What to check in Stats", "6. 统计页看什么"),
                    body: strings.text(
                        "Stats shows cards learned today, cards reviewed today, streak, total introduced cards, deck progress, and weak tags. The MVP keeps charts simple so you can quickly tell whether you studied today and which deck still needs progress.",
                        "统计页会展示今天学习数、今天复习数、连续学习天数、总学习卡片数、各题库进度，以及薄弱标签。MVP 阶段不做复杂图表，重点是让你快速判断今天有没有坚持、哪个题库还需要推进。"
                    )
                )

                helpSection(
                    title: strings.text("7. Set reminders and daily goals", "7. 设置提醒和每日目标"),
                    body: strings.text(
                        "Settings lets you enable a daily reminder, adjust the reminder time, and set daily limits for new cards and reviews. A good starter goal is 10 new cards and 20 review cards per day. Consistency matters more than cramming.",
                        "在设置里可以开启每日学习提醒，调整提醒时间，也可以设置每天新卡数和复习上限。建议新手先保持小目标，比如每天 10 张新卡、20 张复习卡，稳定比一次刷太多更重要。"
                    )
                )

                helpSection(
                    title: strings.text("8. Offline data and backups", "8. 离线数据和备份"),
                    body: strings.text(
                        "RecallKit does not require login or network access. Progress and manual decks are stored on this device by default. You can create cards directly from Decks, import JSON/CSV/TSV/TXT files from Decks or Settings, paste a copied list from Decks, and export a progress backup from Settings. On iOS, the share extension copies shared text so you can return to RecallKit and use Paste.",
                        "RecallKit 不需要登录，也不依赖网络。学习进度和手动制作的题库默认只保存在本机。你可以从题库页直接制作卡片，也可以从题库页或设置页导入 JSON/CSV/TSV/TXT 文件，从题库页粘贴已复制的词表，并在设置里导出学习进度备份。iOS 分享扩展会把分享文本复制到剪贴板，你回到 RecallKit 后点“粘贴”即可导入。"
                    )
                )

                jsonExampleSection(
                    title: strings.text("9. Bulk import examples", "9. 批量导入示例"),
                    body: strings.text(
                        "For CSV/TSV/TXT, use one card per line. The first two columns are front and back; the third column can hold tags. Example: adapt<TAB>适应；调整<TAB>verb. JSON is still supported when you need full deck metadata. Make sure deck.id, cards.deckId, and every card.deckId match; cardCount must equal the number of cards.",
                        "CSV/TSV/TXT 可以一行一张卡。前两列是正面和背面，第三列可以写标签。例如：adapt<TAB>适应；调整<TAB>verb。需要完整题库信息时仍可使用 JSON。注意 deck.id、cards.deckId 和每张卡片的 deckId 必须一致；cardCount 必须等于卡片数量。"
                    ),
                    example: jsonImportExample
                )

                helpSection(
                    title: strings.text("10. Recommended rhythm", "10. 推荐使用节奏"),
                    body: strings.text(
                        "Review due cards first, then learn a small number of new cards. Do not be afraid to choose Hard or Again when you are unsure; that helps RecallKit bring the card back sooner. Long-term memory comes from steady re-exposure, not one big cram session.",
                        "每天先复习到期卡片，再学少量新卡；遇到不确定的卡片不要怕点“模糊”或“不会”，这样系统才会更快把它们安排回来。长期记忆靠稳定复现，不靠一次性硬背。"
                    )
                )
            }
            .padding(RecallKitTheme.Spacing.large)
        }
        .background(Color.rkBackground.ignoresSafeArea())
        .navigationTitle(strings.text("Help", "使用帮助"))
        .navigationBarTitleDisplayMode(.inline)
    }

    private func helpSection(title: String, body: String) -> some View {
        RecallKitPanel {
            Text(title)
                .font(.system(.headline, design: .rounded))
                .foregroundStyle(Color.rkTextPrimary)

            Text(body)
                .font(.system(.body, design: .rounded))
                .foregroundStyle(Color.rkTextSecondary)
        }
    }

    private func jsonExampleSection(title: String, body: String, example: String) -> some View {
        RecallKitPanel {
            Text(title)
                .font(.system(.headline, design: .rounded))
                .foregroundStyle(Color.rkTextPrimary)

            Text(body)
                .font(.system(.body, design: .rounded))
                .foregroundStyle(Color.rkTextSecondary)

            ScrollView(.horizontal, showsIndicators: true) {
                Text(example)
                    .font(.system(.caption, design: .monospaced))
                    .foregroundStyle(Color.rkTextPrimary)
                    .padding()
                    .background(Color.rkSurfaceSecondary)
                    .clipShape(RoundedRectangle(cornerRadius: RecallKitTheme.CornerRadius.medium, style: .continuous))
            }
        }
    }

    private var jsonImportExample: String {
        strings.text(
            """
            CSV / TSV / TXT:
            front<TAB>back<TAB>tags
            adapt<TAB>适应；调整<TAB>verb
            evidence<TAB>证据；根据<TAB>noun

            Full JSON:
            {
              "deck": {
                "id": "my-english-words",
                "title": "My English Words",
                "subtitle": "Imported vocabulary deck",
                "category": "language",
                "description": "English words with short definitions.",
                "language": "en-zh",
                "version": "1.0.0",
                "cardCount": 2,
                "estimatedMinutes": 2,
                "icon": "book.closed",
                "accentColor": "#2F6B5F",
                "tags": ["vocabulary", "exam"],
                "sortOrder": 100,
                "contentHash": "my-english-words-v1"
              },
              "cards": {
                "deckId": "my-english-words",
                "version": "1.0.0",
                "cards": [
                  {
                    "id": "my-english-words-001",
                    "deckId": "my-english-words",
                    "front": "adapt",
                    "back": "适应；调整",
                    "hint": "change to fit",
                    "explanation": "常用于描述适应新环境、规则或方法。",
                    "tags": ["vocabulary", "verb"],
                    "difficulty": 1,
                    "examples": ["It takes time to adapt to a new city."],
                    "mnemonic": null,
                    "order": 1,
                    "contentType": "text",
                    "mediaRefs": [],
                    "knowledgePointId": "vocab-adapt",
                    "sourceRef": "user-json-example"
                  },
                  {
                    "id": "my-english-words-002",
                    "deckId": "my-english-words",
                    "front": "evidence",
                    "back": "证据；根据",
                    "hint": null,
                    "explanation": "常用于论证、考试阅读和学术写作。",
                    "tags": ["vocabulary", "noun"],
                    "difficulty": 2,
                    "examples": [],
                    "mnemonic": null,
                    "order": 2,
                    "contentType": "text",
                    "mediaRefs": [],
                    "knowledgePointId": "vocab-evidence",
                    "sourceRef": "user-json-example"
                  }
                ]
              }
            }
            """,
            """
            CSV / TSV / TXT:
            正面<TAB>背面<TAB>标签
            adapt<TAB>适应；调整<TAB>verb
            evidence<TAB>证据；根据<TAB>noun

            完整 JSON:
            {
              "deck": {
                "id": "my-english-words",
                "title": "我的英语词汇题库",
                "subtitle": "批量导入词汇",
                "category": "language",
                "description": "英文单词 + 中文解释。",
                "language": "en-zh",
                "version": "1.0.0",
                "cardCount": 2,
                "estimatedMinutes": 2,
                "icon": "book.closed",
                "accentColor": "#2F6B5F",
                "tags": ["vocabulary", "exam"],
                "sortOrder": 100,
                "contentHash": "my-english-words-v1"
              },
              "cards": {
                "deckId": "my-english-words",
                "version": "1.0.0",
                "cards": [
                  {
                    "id": "my-english-words-001",
                    "deckId": "my-english-words",
                    "front": "adapt",
                    "back": "适应；调整",
                    "hint": "change to fit",
                    "explanation": "常用于描述适应新环境、规则或方法。",
                    "tags": ["vocabulary", "verb"],
                    "difficulty": 1,
                    "examples": ["It takes time to adapt to a new city."],
                    "mnemonic": null,
                    "order": 1,
                    "contentType": "text",
                    "mediaRefs": [],
                    "knowledgePointId": "vocab-adapt",
                    "sourceRef": "user-json-example"
                  },
                  {
                    "id": "my-english-words-002",
                    "deckId": "my-english-words",
                    "front": "evidence",
                    "back": "证据；根据",
                    "hint": null,
                    "explanation": "常用于论证、考试阅读和学术写作。",
                    "tags": ["vocabulary", "noun"],
                    "difficulty": 2,
                    "examples": [],
                    "mnemonic": null,
                    "order": 2,
                    "contentType": "text",
                    "mediaRefs": [],
                    "knowledgePointId": "vocab-evidence",
                    "sourceRef": "user-json-example"
                  }
                ]
              }
            }
            """
        )
    }
}

#Preview {
    NavigationStack {
        HelpView()
    }
}
