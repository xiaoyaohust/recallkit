package com.recallkit.core.content

import com.recallkit.core.model.Card
import com.recallkit.core.model.CardCollection
import com.recallkit.core.model.Deck
import com.recallkit.core.model.DeckImportPackage
import java.time.Instant
import java.util.UUID

data class BulkDeckTextImportOptions(
    val title: String,
    val description: String,
    val languageCode: String,
)

object BulkDeckTextImporter {
    fun makePackage(
        rawText: String,
        options: BulkDeckTextImportOptions,
    ): DeckImportPackage {
        val rows = parseRows(rawText)
        require(rows.isNotEmpty()) {
            "The selected text did not contain any importable cards."
        }

        val now = Instant.now()
        val safeTitle = options.title.trim().ifBlank { "Imported Deck" }
        val deckId = "imported-${slug(safeTitle)}-${UUID.randomUUID().toString().lowercase()}"
        val cards = rows.mapIndexed { index, row ->
            Card(
                id = "$deckId-${(index + 1).toString().padStart(3, '0')}",
                deckId = deckId,
                front = row.front,
                back = row.back,
                hint = row.hint?.trim()?.ifBlank { null },
                explanation = row.explanation?.trim()?.ifBlank { null },
                tags = row.tags.ifEmpty { listOf("imported") },
                difficulty = 1,
                examples = emptyList(),
                mnemonic = null,
                order = index + 1,
                contentType = "text",
                mediaRefs = emptyList(),
                knowledgePointId = "$deckId-kp-${(index + 1).toString().padStart(3, '0')}",
                sourceRef = "bulk-text-import",
            )
        }
        val deckTags = (cards.flatMap { it.tags } + "imported").distinct().sorted()
        val deck = Deck(
            id = deckId,
            title = safeTitle,
            subtitle = "Imported from text",
            category = "custom",
            description = options.description.trim().ifBlank { "A deck imported from CSV, TSV, or plain text." },
            language = options.languageCode,
            version = "1.0.0",
            cardCount = cards.size,
            estimatedMinutes = maxOf(1, (cards.size + 2) / 3),
            icon = "tray.and.arrow.down",
            accentColor = "#2F6B5F",
            tags = deckTags,
            sortOrder = 10_000 + (now.epochSecond % 100_000).toInt(),
            contentHash = "$deckId-bulk-${cards.size}-${now.epochSecond}",
        )

        return DeckImportPackage(
            deck = deck,
            cards = CardCollection(deckId = deckId, version = deck.version, cards = cards),
        )
    }

    private fun parseRows(rawText: String): List<ParsedBulkRow> {
        return rawText
            .lineSequence()
            .mapIndexedNotNull { index, rawLine ->
                val lineNumber = index + 1
                val line = rawLine.trim()
                if (line.isBlank() || line.startsWith("#")) {
                    return@mapIndexedNotNull null
                }

                val columns = parseColumns(line)
                if (isHeader(columns)) {
                    return@mapIndexedNotNull null
                }

                require(columns.size >= 2) {
                    "Line $lineNumber must include at least a front and back value."
                }

                val front = columns[0].trim()
                val back = columns[1].trim()
                require(front.isNotBlank() && back.isNotBlank()) {
                    "Line $lineNumber must include non-empty front and back values."
                }

                ParsedBulkRow(
                    front = front,
                    back = back,
                    tags = parseTags(columns.getOrNull(2)),
                    hint = columns.getOrNull(3),
                    explanation = columns.getOrNull(4),
                )
            }
            .toList()
    }

    private fun parseColumns(line: String): List<String> {
        if (line.contains("\t")) {
            return line.split("\t")
        }

        val csvColumns = parseCsvLine(line)
        if (csvColumns.size >= 2) {
            return csvColumns
        }

        listOf(" - ", "：", ":").forEach { separator ->
            if (line.contains(separator)) {
                val pieces = line.split(separator, limit = 2)
                if (pieces.size >= 2) {
                    return pieces
                }
            }
        }

        return listOf(line)
    }

    private fun parseCsvLine(line: String): List<String> {
        val columns = mutableListOf<String>()
        val current = StringBuilder()
        var insideQuotes = false
        var index = 0

        while (index < line.length) {
            val character = line[index]
            when {
                character == '"' && insideQuotes && index + 1 < line.length && line[index + 1] == '"' -> {
                    current.append('"')
                    index += 1
                }
                character == '"' -> insideQuotes = !insideQuotes
                character == ',' && !insideQuotes -> {
                    columns += current.toString()
                    current.clear()
                }
                else -> current.append(character)
            }
            index += 1
        }

        columns += current.toString()
        return columns
    }

    private fun isHeader(columns: List<String>): Boolean {
        if (columns.size < 2) {
            return false
        }

        val first = columns[0].trim().lowercase()
        val second = columns[1].trim().lowercase()
        return first in setOf("front", "question", "term", "word", "正面", "单词") &&
            second in setOf("back", "answer", "definition", "meaning", "背面", "释义")
    }

    private fun parseTags(rawTags: String?): List<String> {
        if (rawTags == null) {
            return emptyList()
        }

        return rawTags
            .split("|", ";", "；", "，", ",", " ")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    private fun slug(value: String): String {
        val slug = value
            .lowercase()
            .map { if (it.isLetterOrDigit()) it else '-' }
            .joinToString("")
            .split("-")
            .filter { it.isNotBlank() }
            .joinToString("-")
        return slug.ifBlank { "deck" }
    }
}

private data class ParsedBulkRow(
    val front: String,
    val back: String,
    val tags: List<String>,
    val hint: String?,
    val explanation: String?,
)
