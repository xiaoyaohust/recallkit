# Content Versioning

RecallKit identifies deck content with two fields:

- `version`: human-readable content release, for example `1.1.0`.
- `contentHash`: exact content identity for the deck payload.

The app stores the last seen `version` and `contentHash` per `deck.id` on-device. When bundled or imported content changes, the app marks that deck as updated in the deck detail page.

Learning progress is intentionally keyed by `deckId + cardId`, not by content hash. That means safe content upgrades should keep stable card IDs whenever the learning meaning of a card stays the same.

## Update Rules

- Keep `deck.id` stable for the same vertical deck.
- Keep `card.id` stable when editing wording, examples, explanations, tags, or media references.
- Create a new `card.id` when the answer or tested concept materially changes.
- Increment `version` for human-readable releases.
- Change `contentHash` whenever the deck content changes.
- Preserve local progress by default; do not reset progress just because `version` changed.

## Future Upgrade Hooks

The current MVP detects updates and preserves progress. The next advanced step is a deck migration manifest:

```json
{
  "fromContentHash": "old-hash",
  "toContentHash": "new-hash",
  "renamedCards": {
    "old-card-id": "new-card-id"
  },
  "removedCards": ["deprecated-card-id"]
}
```

That would allow RecallKit to move progress across renamed cards safely instead of relying only on stable IDs.
