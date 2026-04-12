import Foundation

struct BulkDeckTextImportOptions: Hashable {
    let title: String
    let description: String
    let languageCode: String
}

enum BulkDeckTextImporterError: LocalizedError {
    case emptyInput
    case invalidRow(Int)

    var errorDescription: String? {
        switch self {
        case .emptyInput:
            return "The selected text did not contain any importable cards."
        case let .invalidRow(lineNumber):
            return "Line \(lineNumber) must include at least a front and back value."
        }
    }
}

enum BulkDeckTextImporter {
    static func makePackage(
        rawText: String,
        options: BulkDeckTextImportOptions
    ) throws -> DeckImportPackage {
        let rows = try parseRows(rawText)
        guard !rows.isEmpty else {
            throw BulkDeckTextImporterError.emptyInput
        }

        let now = Date()
        let deckID = "imported-\(slug(options.title))-\(UUID().uuidString.lowercased())"
        let cards = rows.enumerated().map { index, row in
            Card(
                id: "\(deckID)-\(String(format: "%03d", index + 1))",
                deckId: deckID,
                front: row.front,
                back: row.back,
                hint: nilIfBlank(row.hint),
                explanation: nilIfBlank(row.explanation),
                tags: row.tags.isEmpty ? ["imported"] : row.tags,
                difficulty: 1,
                examples: [],
                mnemonic: nil,
                order: index + 1,
                contentType: "text",
                mediaRefs: [],
                knowledgePointId: "\(deckID)-kp-\(String(format: "%03d", index + 1))",
                sourceRef: "bulk-text-import"
            )
        }
        let tags = Array(Set(cards.flatMap(\.tags) + ["imported"])).sorted()
        let title = options.title.trimmingCharacters(in: .whitespacesAndNewlines)
        let description = options.description.trimmingCharacters(in: .whitespacesAndNewlines)
        let deck = Deck(
            id: deckID,
            title: title.isEmpty ? "Imported Deck" : title,
            subtitle: "Imported from text",
            category: "custom",
            description: description.isEmpty ? "A deck imported from CSV, TSV, or plain text." : description,
            language: options.languageCode,
            version: "1.0.0",
            cardCount: cards.count,
            estimatedMinutes: max(1, (cards.count + 2) / 3),
            icon: "tray.and.arrow.down",
            accentColor: "#2F6B5F",
            tags: tags,
            sortOrder: 10_000 + Int(now.timeIntervalSince1970.truncatingRemainder(dividingBy: 100_000)),
            contentHash: "\(deckID)-bulk-\(cards.count)-\(Int(now.timeIntervalSince1970))"
        )

        return DeckImportPackage(
            deck: deck,
            cards: CardCollection(deckId: deckID, version: deck.version, cards: cards)
        )
    }

    private static func parseRows(_ rawText: String) throws -> [ParsedBulkRow] {
        var rows: [ParsedBulkRow] = []

        for (zeroBasedIndex, rawLine) in rawText.components(separatedBy: .newlines).enumerated() {
            let lineNumber = zeroBasedIndex + 1
            let line = rawLine.trimmingCharacters(in: .whitespacesAndNewlines)
            guard !line.isEmpty, !line.hasPrefix("#") else {
                continue
            }

            let columns = parseColumns(line)
            if isHeader(columns) {
                continue
            }

            guard columns.count >= 2 else {
                throw BulkDeckTextImporterError.invalidRow(lineNumber)
            }

            let front = columns[0].trimmingCharacters(in: .whitespacesAndNewlines)
            let back = columns[1].trimmingCharacters(in: .whitespacesAndNewlines)
            guard !front.isEmpty, !back.isEmpty else {
                throw BulkDeckTextImporterError.invalidRow(lineNumber)
            }

            rows.append(
                ParsedBulkRow(
                    front: front,
                    back: back,
                    tags: parseTags(columns[safe: 2]),
                    hint: columns[safe: 3],
                    explanation: columns[safe: 4]
                )
            )
        }

        return rows
    }

    private static func parseColumns(_ line: String) -> [String] {
        if line.contains("\t") {
            return line.components(separatedBy: "\t")
        }

        let csvColumns = parseCSVLine(line)
        if csvColumns.count >= 2 {
            return csvColumns
        }

        for separator in [" - ", "：", ":"] where line.contains(separator) {
            let parts = line.components(separatedBy: separator)
            if parts.count >= 2 {
                return [parts[0], parts.dropFirst().joined(separator: separator)]
            }
        }

        return [line]
    }

    private static func parseCSVLine(_ line: String) -> [String] {
        var columns: [String] = []
        var current = ""
        var isInsideQuotes = false
        var iterator = line.makeIterator()

        while let character = iterator.next() {
            if character == "\"" {
                if isInsideQuotes, let next = iterator.next() {
                    if next == "\"" {
                        current.append(next)
                    } else {
                        isInsideQuotes = false
                        if next == "," {
                            columns.append(current)
                            current = ""
                        } else {
                            current.append(next)
                        }
                    }
                } else {
                    isInsideQuotes.toggle()
                }
            } else if character == ",", !isInsideQuotes {
                columns.append(current)
                current = ""
            } else {
                current.append(character)
            }
        }

        columns.append(current)
        return columns
    }

    private static func isHeader(_ columns: [String]) -> Bool {
        guard columns.count >= 2 else {
            return false
        }

        let first = columns[0].trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let second = columns[1].trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        return ["front", "question", "term", "word", "正面", "单词"].contains(first) &&
            ["back", "answer", "definition", "meaning", "背面", "释义"].contains(second)
    }

    private static func parseTags(_ rawTags: String?) -> [String] {
        guard let rawTags else {
            return []
        }

        return rawTags
            .components(separatedBy: CharacterSet(charactersIn: "|;；，,"))
            .flatMap { value in
                value.split(separator: " ").map(String.init)
            }
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty }
    }

    private static func slug(_ value: String) -> String {
        let allowed = CharacterSet.alphanumerics
        let pieces = value
            .lowercased()
            .unicodeScalars
            .map { allowed.contains($0) ? String($0) : "-" }
            .joined()
        let slug = pieces
            .split(separator: "-")
            .joined(separator: "-")
        return slug.isEmpty ? "deck" : slug
    }

    private static func nilIfBlank(_ value: String?) -> String? {
        guard let trimmed = value?.trimmingCharacters(in: .whitespacesAndNewlines),
              !trimmed.isEmpty else {
            return nil
        }

        return trimmed
    }
}

private struct ParsedBulkRow: Hashable {
    let front: String
    let back: String
    let tags: [String]
    let hint: String?
    let explanation: String?
}

private extension Array {
    subscript(safe index: Int) -> Element? {
        indices.contains(index) ? self[index] : nil
    }
}
