# RecallKit Architecture

RecallKit is a single-repo, dual-native mobile app. The repo shares content and product semantics, not UI code.

## Product Shape

The MVP information architecture is:

- Home: today's recommendation, due count, learning entry, review entry, quick navigation.
- Decks: local deck list, card count, due count, new count, completion.
- Learn: new-card queue, reveal answer, grade with `again`, `hard`, or `good`.
- Review: due-card queue based on local `nextReviewAt`, reveal answer, grade and reschedule.
- Stats: today's learned/reviewed cards, total introduced cards, streak, deck progress.
- Settings: reminder toggle/time, reset local progress, privacy, about.

## Shared vs Platform-Owned

Shared content and semantics:

- Deck JSON format.
- Card JSON format.
- Catalog format.
- Scheduler cases/spec.
- Progress status names: `new`, `learning`, `review`, `mastered`.
- Study feedback names: `again`, `hard`, `good`.
- Mode names: `learn`, `review`.

Platform-owned implementation:

- iOS SwiftUI UI and navigation.
- Android Jetpack Compose UI and navigation.
- SwiftData and Room persistence.
- Local notification APIs.
- Platform-specific app lifecycle and permissions.

This keeps the project lightweight and avoids creating a custom cross-platform build system.

## iOS Modules

The iOS app is under `ios/RecallKit/RecallKit/`.

- `App/`: app entry, root tab navigation, root content loading.
- `Content/`: bundle deck loading and preview content.
- `DesignSystem/`: colors, panel component, theme tokens.
- `Domain/Models/`: deck, card, progress, and session semantics.
- `Domain/Study/`: spaced-repetition scheduling rules.
- `Features/Home/`: dashboard UI.
- `Features/Decks/`: deck list UI.
- `Features/Study/`: learn mode UI and ViewModel.
- `Features/Review/`: review mode UI and ViewModel.
- `Features/Stats/`: stats UI and ViewModel.
- `Features/Settings/`: reminder settings, reset flow, local notifications.
- `Persistence/`: SwiftData records and stores.

## Android Modules

The Android app is under `android/`.

- `app`: MainActivity, top-level navigation, app-level deck loading state.
- `core:model`: shared semantic models and scheduler implementation.
- `core:content`: asset-based deck loader.
- `core:database`: Room database, DAOs, entities, mappers.
- `core:designsystem`: Compose theme and shared UI primitives.
- `feature-home`: home screen.
- `feature-decks`: deck list screen.
- `feature-study`: learn mode.
- `feature-review`: review mode.
- `feature-progress`: stats page.
- `feature-settings`: DataStore settings, reset flow, local notifications.

## Data Flow

Deck content:

1. App loads `shared-content/catalog/deck-catalog.json`.
2. Each catalog entry points to a deck folder.
3. The platform loader reads `deck.json` and `cards.json`.
4. UI builds deck summaries from static content plus local progress.

Learning and review:

1. Learn mode filters cards that do not have non-new local progress.
2. Review mode filters cards whose `nextReviewAt <= now`.
3. User grades a card with `again`, `hard`, or `good`.
4. Platform scheduler returns the next progress state.
5. Platform store writes progress locally.
6. When a session completes, the app writes a local study session record.

Stats:

1. Load static decks.
2. Load local card progress.
3. Load local study sessions.
4. Derive today's counts, streak, total introduced cards, and deck progress.

## Persistence Decisions

iOS uses SwiftData because the MVP targets modern iOS, the model graph is small, and SwiftData keeps the code straightforward for SwiftUI previews and app state. Core Data remains a viable future fallback if advanced migrations or older OS support become important.

Android uses Room for structured learning state and sessions because progress queries need stable local persistence and schema migration. It uses DataStore for settings because reminder preferences are small key-value data and do not belong in the relational database.

## Scheduler

Both platforms implement the same lightweight SM-2 inspired policy:

- `again` lowers easiness, resets repetition count, increases lapse count.
- `hard` slightly lowers easiness and uses a short interval.
- `good` increases easiness and grows the interval.
- `learn` mode uses intentionally short first intervals.
- `review` mode schedules `again` for tomorrow in the MVP, because the current review queue does not reinsert failed cards within the same round.

The source of truth for cases is in `shared-content/rules/`.

## Consistency Strategy

The two native apps stay consistent by keeping the following stable:

- Field names and enum strings in `shared-content`.
- Scheduler behavior documented in `shared-content/rules/`.
- Identical starter deck content.
- Matching information architecture.
- Matching user-facing semantics for learn/review/stats/settings.

They can differ where platform conventions matter:

- SwiftUI TabView vs Compose NavigationBar.
- iOS DatePicker vs Android MVP time stepper.
- SwiftData vs Room/DataStore.
- UserNotifications vs AlarmManager/BroadcastReceiver.
