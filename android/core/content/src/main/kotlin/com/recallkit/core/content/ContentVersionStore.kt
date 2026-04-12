package com.recallkit.core.content

import android.content.Context
import com.recallkit.core.model.DeckContentState
import com.recallkit.core.model.DeckContentStatus
import com.recallkit.core.model.LoadedDeck
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ContentVersionStore(
    context: Context,
) {
    private val preferences = context.getSharedPreferences("recallkit_content_versions", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun statesFor(loadedDecks: List<LoadedDeck>): Map<String, DeckContentState> {
        val snapshots = loadSnapshots()

        return loadedDecks.associate { loadedDeck ->
            val deck = loadedDeck.deck
            val previous = snapshots[deck.id]
            val state = if (previous != null && (previous.version != deck.version || previous.contentHash != deck.contentHash)) {
                DeckContentState(
                    status = DeckContentStatus.UPDATED,
                    previousVersion = previous.version,
                    previousContentHash = previous.contentHash,
                )
            } else {
                DeckContentState()
            }

            deck.id to state
        }
    }

    fun markSeen(loadedDecks: List<LoadedDeck>) {
        val snapshots = loadSnapshots().toMutableMap()

        loadedDecks.forEach { loadedDeck ->
            snapshots[loadedDeck.deck.id] = DeckContentSnapshot(
                version = loadedDeck.deck.version,
                contentHash = loadedDeck.deck.contentHash,
            )
        }

        preferences.edit()
            .putString(SnapshotsKey, json.encodeToString(snapshots))
            .apply()
    }

    private fun loadSnapshots(): Map<String, DeckContentSnapshot> {
        val rawJson = preferences.getString(SnapshotsKey, null) ?: return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, DeckContentSnapshot>>(rawJson)
        }.getOrDefault(emptyMap())
    }

    private companion object {
        const val SnapshotsKey = "deck_snapshots"
    }
}

@Serializable
private data class DeckContentSnapshot(
    val version: String,
    val contentHash: String,
)
