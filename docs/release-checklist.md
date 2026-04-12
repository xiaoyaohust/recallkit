# Release Checklist

This checklist is for an MVP internal build or TestFlight/closed-track candidate.

## Build Checks

iOS:

```sh
cd ios/RecallKit
xcodegen generate
```

Then open `RecallKit.xcodeproj` in full Xcode and run the `RecallKit` scheme on a simulator and one physical device.

Android:

```sh
cd android
./gradlew :app:compileStarterDebugKotlin
./gradlew :core:model:test
```

Optional vertical flavor checks:

```sh
./gradlew :app:compileDrivingDebugKotlin :app:compileToeflDebugKotlin :app:compileSecuritiesDebugKotlin
```

Shared content:

```sh
python3 tools/validate_shared_content.py
```

Then run the `app` configuration from Android Studio on an emulator and one physical device.

## Content Checks

- `deck-catalog.json` loads without errors.
- Each listed deck folder exists.
- Each deck has `deck.json` and `cards.json`.
- `deck.cardCount` matches the number of cards.
- Card IDs are unique within a deck.
- Card `deckId` values match the parent deck ID.
- No cards have empty `front` or `back`.
- `python3 tools/validate_shared_content.py` passes.

## Smoke Tests

- First launch shows Home without network access.
- Decks tab lists the starter deck.
- Learn opens a new-card queue.
- Tapping/revealing a card shows back/explanation/example data.
- `不会`, `模糊`, and `会了` save progress.
- Review shows due cards after at least one due card exists.
- Completing a Learn session updates Stats.
- Completing a Review session updates Stats.
- Reset local progress clears deck progress and stats.
- Reminder setting persists after app restart.
- Notification permission denial does not crash the app.
- App still launches in airplane mode.

## Privacy Checks

- No login or account prompt appears.
- No remote API is called.
- No cloud database SDK is included.
- Privacy copy says learning data stays local by default.
- Reset removes local progress and study session history.

## Known MVP Limitations

- iOS command-line `xcodebuild` has not been run in this environment because full Xcode is not selected.
- Android reminder scheduling uses AlarmManager with a simple repeating alarm, not an exact alarm policy.
- Android MVP time editing uses 15-minute step buttons rather than a full time picker.
- Progress backup export is implemented, but backup import/merge is not implemented yet.
- Media cards currently show local media placeholders; image/audio rendering is intentionally deferred.
- There is no cloud sync, account system, or cross-device restore.
- Scheduler tuning is intentionally simple and should be tested with real learners before heavy optimization.

## Release Gate

Do not ship a public build until:

- iOS builds in full Xcode.
- Android installs and launches from Android Studio.
- Both apps pass the smoke tests above.
- App icons, display names, privacy text, and notification copy are reviewed.
- Starter content is either approved for release or replaced by a real vertical deck.
