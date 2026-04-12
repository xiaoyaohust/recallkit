# RecallKit

RecallKit is an offline-first, dual-native spaced-repetition flashcard app.

The repo intentionally keeps iOS and Android native and independent:

- iOS: Swift, SwiftUI, MVVM, SwiftData, local notifications.
- Android: Kotlin, Jetpack Compose, MVVM, Room, DataStore, local notifications.
- Shared layer: deck/card JSON, JSON schemas, scheduler spec, content organization, and product semantics.
- Not included in the MVP: accounts, remote APIs, cloud sync, payments, paid SDKs, or shared UI code.

## Repo Layout

```text
recallkit/
  README.md
  docs/
  shared-content/
    catalog/
    decks/
    metadata/
    rules/
    schemas/
  ios/
    RecallKit/
  android/
    app/
    core/
    feature-*/
```

## What Works Now

- Home dashboard from bundled local deck content.
- Deck list from `shared-content`.
- Learn mode for new cards.
- Review mode for due cards.
- Lightweight SM-2 style scheduling with `again`, `hard`, and `good`.
- Local progress persistence.
- Local study session history.
- Stats page with today's learning/reviewing, streak, and deck progress.
- Settings page with reminder settings, local notifications, reset progress, privacy/about copy.
- Starter deck with 30 English vocabulary cards.

## iOS Run

Requirements:

- Xcode 15+ with iOS 17 SDK.
- XcodeGen installed.

Generate the project:

```sh
cd ios/RecallKit
xcodegen generate
open RecallKit.xcodeproj
```

Then run the `RecallKit` scheme from Xcode.

Notes:

- `shared-content` is bundled into the iOS target as a folder resource from `project.yml`.
- SwiftData stores `CardProgressRecord` and `StudySessionRecord` locally on the device.
- This workstation currently has Command Line Tools selected rather than full Xcode, so local validation has used `xcodegen generate` rather than `xcodebuild`.

## Android Run

Requirements:

- Android Studio.
- Android SDK installed.
- JDK 17+.

Build from the command line:

```sh
cd android
./gradlew :app:compileStarterDebugKotlin
```

Open the `android/` directory in Android Studio and run the `app` configuration.

Notes:

- `shared-content` is included as Android assets.
- Room stores card progress and study sessions.
- DataStore stores reminder settings.
- Android product flavors are available for `starter`, `driving`, `toefl`, and `securities`.
- AlarmManager and a BroadcastReceiver handle the MVP daily local reminder.

## Shared Content

The current starter deck lives at:

```text
shared-content/decks/starter/basic-english/
  deck.json
  cards.json
```

The catalog entry lives in:

```text
shared-content/catalog/deck-catalog.json
```

Both apps load the catalog first, then read each deck's `deck.json` and `cards.json`.

See [Shared Content Guide](docs/shared-content-guide.md) for adding vertical decks such as driving, TOEFL, securities exams, or nursing exams.

## Useful Docs

- [Architecture](docs/architecture.md)
- [Content Versioning](docs/content-versioning.md)
- [Local Import And Export](docs/local-import-export.md)
- [Media Cards](docs/media-cards.md)
- [Multi-Vertical Packaging](docs/multi-vertical-packaging.md)
- [Shared Content Guide](docs/shared-content-guide.md)
- [Release Checklist](docs/release-checklist.md)
- [Roadmap](docs/roadmap.md)

## Validation

Current validation commands:

```sh
cd android
./gradlew :app:compileStarterDebugKotlin :core:model:test
```

```sh
cd ios/RecallKit
xcodegen generate
```

Before a real release, also run the iOS app from full Xcode and perform the smoke tests in [Release Checklist](docs/release-checklist.md).

Validate bundled decks:

```sh
python3 tools/validate_shared_content.py
```

Run Android scheduler tests against the shared cases:

```sh
cd android
./gradlew :core:model:test
```
