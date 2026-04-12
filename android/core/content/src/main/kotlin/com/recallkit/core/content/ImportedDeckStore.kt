package com.recallkit.core.content

import android.content.Context
import com.recallkit.core.model.Card
import com.recallkit.core.model.CardCollection
import com.recallkit.core.model.Deck
import com.recallkit.core.model.DeckImportPackage
import com.recallkit.core.model.LoadedDeck
import java.io.File
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class ManualDeckDraft(
    val title: String,
    val description: String,
    val languageCode: String,
)

data class ManualCardDraft(
    val front: String,
    val back: String,
    val hint: String?,
    val explanation: String?,
    val tags: List<String>,
)

object ImportedDeckStore {
    const val ManualDeckIdPrefix = "custom-"

    private const val PackageFileName = "deck-package.json"

    fun isManualDeckId(deckId: String): Boolean {
        return deckId.startsWith(ManualDeckIdPrefix)
    }

    fun rootDir(context: Context): File {
        return File(context.filesDir, "imported-decks")
    }

    fun loadImportedDecks(
        rootDir: File,
        json: Json,
    ): List<LoadedDeck> {
        if (!rootDir.exists()) {
            return emptyList()
        }

        return rootDir
            .listFiles()
            .orEmpty()
            .map { File(it, PackageFileName) }
            .filter { it.isFile }
            .map { packageFile ->
                val rawJson = packageFile.readText()
                val deckPackage = json.decodeFromString<DeckImportPackage>(rawJson)
                validate(deckPackage)
                deckPackage.toLoadedDeck()
            }
    }

    fun importPackage(
        context: Context,
        rawJson: String,
        json: Json,
    ): LoadedDeck {
        val deckPackage = json.decodeFromString<DeckImportPackage>(rawJson)
        validate(deckPackage)

        val targetDirectory = File(rootDir(context), deckPackage.deck.id)
        targetDirectory.mkdirs()
        File(targetDirectory, PackageFileName).writeText(rawJson)

        return deckPackage.toLoadedDeck()
    }

    fun importAnyPackage(
        context: Context,
        rawContent: String,
        sourceName: String,
        languageCode: String,
        json: Json,
    ): LoadedDeck {
        val deckPackage = runCatching {
            json.decodeFromString<DeckImportPackage>(rawContent).also(::validate)
        }.getOrElse {
            BulkDeckTextImporter.makePackage(
                rawText = rawContent,
                options = BulkDeckTextImportOptions(
                    title = sourceName,
                    description = "Imported from CSV, TSV, plain text, clipboard, or shared text.",
                    languageCode = languageCode,
                ),
            )
        }

        writePackage(context, deckPackage, json)
        return deckPackage.toLoadedDeck()
    }

    fun importBulkText(
        context: Context,
        rawText: String,
        sourceName: String,
        languageCode: String,
        json: Json,
    ): LoadedDeck {
        val deckPackage = BulkDeckTextImporter.makePackage(
            rawText = rawText,
            options = BulkDeckTextImportOptions(
                title = sourceName,
                description = "Imported from CSV, TSV, plain text, clipboard, or shared text.",
                languageCode = languageCode,
            ),
        )

        writePackage(context, deckPackage, json)
        return deckPackage.toLoadedDeck()
    }

    fun createManualDeck(
        context: Context,
        draft: ManualDeckDraft,
        json: Json,
    ): LoadedDeck {
        val now = Instant.now()
        val deckId = "$ManualDeckIdPrefix${UUID.randomUUID().toString().lowercase()}"
        val title = draft.title.trim()
        val description = draft.description.trim()
        val deck = Deck(
            id = deckId,
            title = title,
            subtitle = "Custom deck",
            category = "custom",
            description = description.ifBlank { "A custom deck created on this device." },
            language = draft.languageCode,
            version = "1.0.0",
            cardCount = 0,
            estimatedMinutes = 1,
            icon = "square.and.pencil",
            accentColor = "#2F6B5F",
            tags = listOf("custom"),
            sortOrder = manualSortOrder(now),
            contentHash = manualContentHash(deckId, cardCount = 0, now = now),
        )
        val deckPackage = DeckImportPackage(
            deck = deck,
            cards = CardCollection(deckId = deck.id, version = deck.version, cards = emptyList()),
        )
        writePackage(context, deckPackage, json)
        return deckPackage.toLoadedDeck()
    }

    fun addManualCard(
        context: Context,
        deckId: String,
        draft: ManualCardDraft,
        json: Json,
    ): LoadedDeck {
        require(isManualDeckId(deckId)) {
            "Deck $deckId is bundled content and cannot be edited."
        }

        val packageFile = File(File(rootDir(context), deckId), PackageFileName)
        require(packageFile.isFile) {
            "Manual deck $deckId could not be found."
        }

        val deckPackage = json.decodeFromString<DeckImportPackage>(packageFile.readText())
        validate(deckPackage)

        val nextOrder = deckPackage.cards.cards.maxOfOrNull { it.order }?.plus(1) ?: 1
        val cardId = "$deckId-card-${UUID.randomUUID().toString().lowercase()}"
        val card = Card(
            id = cardId,
            deckId = deckId,
            front = draft.front.trim(),
            back = draft.back.trim(),
            hint = draft.hint?.trim()?.ifBlank { null },
            explanation = draft.explanation?.trim()?.ifBlank { null },
            tags = draft.tags,
            difficulty = 1,
            examples = emptyList(),
            mnemonic = null,
            order = nextOrder,
            contentType = "text",
            mediaRefs = emptyList(),
            knowledgePointId = cardId,
            sourceRef = "manual",
        )
        val cards = deckPackage.cards.cards + card
        val updatedDeck = deckPackage.deck.copy(
            cardCount = cards.size,
            estimatedMinutes = maxOf(1, (cards.size + 2) / 3),
            tags = (cards.flatMap { it.tags } + "custom").distinct().sorted(),
            contentHash = manualContentHash(deckId, cardCount = cards.size, now = Instant.now()),
        )
        val updatedPackage = DeckImportPackage(
            deck = updatedDeck,
            cards = CardCollection(deckId = deckId, version = updatedDeck.version, cards = cards),
        )

        writePackage(context, updatedPackage, json)
        return updatedPackage.toLoadedDeck()
    }

    private fun validate(deckPackage: DeckImportPackage) {
        val deck = deckPackage.deck
        val cards = deckPackage.cards.cards

        require(deckPackage.cards.deckId == deck.id) {
            "Imported cards deckId does not match the deck id."
        }
        require(deck.cardCount == cards.size) {
            "Imported deck cardCount does not match the number of cards."
        }
        require(cards.map { it.id }.distinct().size == cards.size) {
            "Imported deck contains duplicate card ids."
        }

        cards.forEach { card ->
            require(card.deckId == deck.id) {
                "Imported card ${card.id} has a mismatched deckId."
            }
            require(card.front.isNotBlank() && card.back.isNotBlank()) {
                "Imported card ${card.id} has an empty front or back."
            }
        }
    }

    private fun DeckImportPackage.toLoadedDeck(): LoadedDeck {
        return LoadedDeck(
            deck = deck,
            cards = cards.cards.sortedBy { it.order },
        )
    }

    private fun writePackage(
        context: Context,
        deckPackage: DeckImportPackage,
        json: Json,
    ) {
        validate(deckPackage)

        val targetDirectory = File(rootDir(context), deckPackage.deck.id)
        targetDirectory.mkdirs()
        File(targetDirectory, PackageFileName).writeText(json.encodeToString(deckPackage))
    }

    private fun manualSortOrder(now: Instant): Int {
        return 10_000 + (now.epochSecond % 100_000).toInt()
    }

    private fun manualContentHash(
        deckId: String,
        cardCount: Int,
        now: Instant,
    ): String {
        return "$deckId-manual-$cardCount-${now.epochSecond}"
    }
}
