# Roadmap

RecallKit should stay offline-first and vertical-content friendly. The next work should improve product quality without prematurely adding backend complexity.

## Near-Term Product Hardening

- Add a dedicated Android time picker and an iOS notification permission explanation.
- Add per-deck action buttons from the deck list.
- Add better empty states after reset and after finishing all new cards.
- Add import/export of local progress as a user-controlled file.

Completed hardening:

- Android scheduler tests read `shared-content/rules/scheduler-cases.json`.
- iOS has a `RecallKitTests` target with scheduler-case tests for full Xcode.
- Shared content validation script checks deck count, card IDs, empty prompts, and deck ID consistency.
- Deck list can start Learn/Review for each individual deck.
- Review mode requeues a card graded `again` once later in the same round.

## Vertical Deck Expansion

Good next verticals:

- Driving exam: road signs, right-of-way rules, penalties, safe driving.
- TOEFL or IELTS vocabulary: core words, example sentences, collocations.
- Securities exam: definitions, regulation points, calculations.
- Nursing fundamentals: assessment, procedures, safety, terminology.

Each vertical should start as bundled content under `shared-content/decks/` before any remote delivery system is considered.

## Advanced Learning Features

- Weak-tag review queue.
- Deck-specific daily limits.
- Better lapse handling with same-session requeue.
- Custom review intervals.
- Media support for image/audio cards.
- Search within deck.
- Filter by tag or difficulty.
- Per-card notes.
- Export/import progress backups.

## Subscription Ideas Not Implemented Yet

If the product later adds monetization, keep the MVP free of payment code until the learning loop is proven.

Potential subscription value:

- Premium vertical deck packs.
- Advanced analytics by tag and knowledge point.
- Custom study plans.
- Offline media packs.
- Cross-device encrypted sync.
- Progress export history.
- Exam-date based review planning.

Do not add subscriptions before:

- Content quality is high.
- Retention is measurable.
- Local-only privacy positioning is clear.
- Restore purchases and platform policies are planned.

## What Should Stay Shared

- JSON schemas.
- Deck and card semantics.
- Scheduler test cases and rule documentation.
- Content packaging conventions.
- Product vocabulary for statuses, modes, and feedback.

## What Should Stay Platform Native

- UI code.
- Navigation.
- Persistence framework usage.
- Notification permission flows.
- Platform-specific settings controls.
- Accessibility and system integration.

The useful boundary is: share content and meaning, not screens.
