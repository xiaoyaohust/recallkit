package com.recallkit.core.content

import android.content.Context
import android.content.res.AssetManager
import com.recallkit.core.model.CardCollection
import com.recallkit.core.model.Deck
import com.recallkit.core.model.DeckCatalog
import com.recallkit.core.model.LoadedDeck
import java.io.File
import kotlinx.serialization.json.Json

class DeckContentLoader(
    private val assets: AssetManager,
    private val importedDeckRoot: File? = null,
) {
    constructor(context: Context) : this(
        assets = context.assets,
        importedDeckRoot = ImportedDeckStore.rootDir(context),
    )

    private val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
    }

    fun loadLibrary(): List<LoadedDeck> {
        val catalog = decode<DeckCatalog>(SharedContentPaths.DeckCatalog)

        val bundledDecks = catalog.decks
            .sortedBy { it.sortOrder }
            .map { entry ->
                val deck = decode<Deck>(SharedContentPaths.deckMetadata(entry.path))
                val cards = decode<CardCollection>(SharedContentPaths.deckCards(entry.path))
                LoadedDeck(
                    deck = deck,
                    cards = cards.cards.sortedBy { it.order },
                )
            }
        val importedDecks = importedDeckRoot
            ?.let { ImportedDeckStore.loadImportedDecks(it, json) }
            .orEmpty()

        return mergeDecks(
            bundledDecks = bundledDecks,
            importedDecks = importedDecks,
        )
    }

    fun loadDeck(id: String): LoadedDeck {
        return loadLibrary().first { it.deck.id == id }
    }

    private inline fun <reified T> decode(path: String): T {
        val rawJson = assets.open(path).bufferedReader().use { it.readText() }
        return json.decodeFromString(rawJson)
    }

    private fun mergeDecks(
        bundledDecks: List<LoadedDeck>,
        importedDecks: List<LoadedDeck>,
    ): List<LoadedDeck> {
        return (bundledDecks + importedDecks)
            .associateBy { it.deck.id }
            .values
            .sortedWith(compareBy<LoadedDeck> { it.deck.sortOrder }.thenBy { it.deck.title })
    }
}
