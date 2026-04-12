# Shared Content Guide

RecallKit shares static learning content through JSON files in `shared-content/`. Both native apps load these resources locally and never call a remote API.

## Current Structure

```text
shared-content/
  catalog/
    deck-catalog.json
  decks/
    starter/
      basic-english/
        deck.json
        cards.json
  metadata/
    app-brand.json
  rules/
    scheduler-spec.md
    scheduler-cases.json
  schemas/
    deck-catalog.schema.json
    deck.schema.json
    cards.schema.json
    scheduler-cases.schema.json
```

## Deck Folder Contract

Every deck folder should contain:

- `deck.json`: deck metadata, title, category, language, estimated minutes, visual hints.
- `cards.json`: card list for that deck.

The catalog points to the folder:

```json
{
  "id": "starter-basic-english",
  "path": "decks/starter/basic-english",
  "title": "Basic English Starter"
}
```

## Card Contract

Each card should be understandable by a non-programmer editor:

- `front`: prompt, question, term, or stem.
- `back`: answer, definition, or correct option.
- `hint`: optional clue shown before reveal.
- `explanation`: optional deeper explanation shown after reveal.
- `tags`: topic, exam section, grammar type, or knowledge category.
- `difficulty`: 1 to 5.
- `examples`: optional usage examples.
- `mnemonic`: optional memory hook.
- `knowledgePointId`: stable ID for future analytics or cross-deck linking.
- `sourceRef`: source or internal reference.

## Add a New Vertical Deck

1. Create a folder under `shared-content/decks/<vertical>/<deck-id>/`.
2. Add `deck.json`.
3. Add `cards.json`.
4. Add the deck entry to `shared-content/catalog/deck-catalog.json`.
5. Ensure `deck.cardCount` matches `cards.length`.
6. Run both apps and confirm the deck appears in Home, Decks, Learn, Review, and Stats.

Example paths:

```text
shared-content/decks/driving/us-road-signs/
shared-content/decks/language/toefl-core-vocab/
shared-content/decks/finance/securities-foundation/
shared-content/decks/medical/nursing-fundamentals/
```

## Verticalization Examples

Driving:

- `front`: "What does a flashing red traffic light mean?"
- `back`: "Stop completely, then proceed when safe."
- `tags`: `["traffic-signal", "right-of-way"]`
- `sourceRef`: local DMV section or internal source code.

Language:

- `front`: "ubiquitous"
- `back`: "present or found everywhere"
- `examples`: `["Smartphones are ubiquitous in modern cities."]`
- `mnemonic`: optional user-friendly memory hook.

Finance:

- `front`: "What is duration in bond investing?"
- `back`: "A measure of price sensitivity to interest-rate changes."
- `tags`: `["bonds", "risk"]`

Nursing:

- `front`: "What is the first action for suspected airway obstruction?"
- `back`: "Assess airway and breathing, then follow local emergency protocol."
- `tags`: `["airway", "assessment"]`

## Reserved Fields Worth Keeping

Keep these fields even if the MVP does not fully use them yet:

- `version`: content migration and release tracking.
- `contentHash`: future deck update detection.
- `knowledgePointId`: analytics, deduplication, and cross-linking.
- `sourceRef`: auditability for exam prep content.
- `mediaRefs`: images/audio/video later.
- `category`: packaging vertical versions.
- `tags`: filters, weak-area stats, and review slicing.

## Replacement Strategy

To ship a vertical version, replace the starter deck with a domain-specific deck and keep the schema stable. For example:

- Use the same app code.
- Change `deck-catalog.json` to list only the vertical decks.
- Replace `metadata/app-brand.json` if the vertical product needs a different display tone.
- Keep scheduler rules unchanged unless the learning domain has a clear reason to tune intervals.

This gives us a low-friction path to apps such as RecallKit Driving, RecallKit TOEFL, RecallKit Securities, or RecallKit Nursing.
