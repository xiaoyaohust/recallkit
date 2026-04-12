# Local Import And Export

RecallKit stays offline-first. Local import/export is intentionally simple in the MVP:

- Import deck content as one JSON file named like `deck-package.json`.
- Export learning progress as a local JSON backup through the platform file picker.
- Do not use accounts, cloud storage, or a backend service.

## Deck Package Format

A deck package contains the same static models that bundled decks use:

```json
{
  "deck": {
    "id": "example-industry-deck",
    "title": "Example Industry Deck",
    "subtitle": "A short replacement deck",
    "category": "exam",
    "description": "Offline deck package for RecallKit.",
    "language": "zh-Hans",
    "version": "1.0.0",
    "cardCount": 1,
    "estimatedMinutes": 5,
    "icon": "book.closed",
    "accentColor": "#2A7F62",
    "tags": ["example"],
    "sortOrder": 50,
    "contentHash": "manual-v1"
  },
  "cards": {
    "deckId": "example-industry-deck",
    "version": "1.0.0",
    "cards": [
      {
        "id": "example-card-001",
        "deckId": "example-industry-deck",
        "front": "What should this card ask?",
        "back": "The answer goes here.",
        "hint": null,
        "explanation": "Optional explanation.",
        "tags": ["example"],
        "difficulty": 1,
        "examples": [],
        "mnemonic": null,
        "order": 1,
        "contentType": "text",
        "mediaRefs": [],
        "knowledgePointId": "example-001",
        "sourceRef": "manual"
      }
    ]
  }
}
```

The app validates the imported package before saving it locally:

- `cards.deckId` must match `deck.id`.
- `deck.cardCount` must match the cards array length.
- Card IDs must be unique.
- Every card must have the same `deckId`.
- `front` and `back` must not be blank.

If an imported deck uses the same `id` as a bundled deck, the imported local package wins. That makes local deck replacement and industry-specific deck updates straightforward without changing the app binary.

## Progress Backup

Progress backup exports a JSON file with:

- `version`
- `exportedAt`
- `progress`
- `sessions`

This MVP exports backups for user safety and inspection. Importing progress backups is intentionally not implemented yet, because merge and conflict rules need a little more product design before they are safe.
