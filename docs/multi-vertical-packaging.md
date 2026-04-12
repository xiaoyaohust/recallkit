# Multi-Vertical Packaging

RecallKit keeps UI and platform code shared inside this repo, while content and brand stay replaceable.

## Supported MVP Profiles

Brand profiles live in `shared-content/metadata/brands/`:

- `starter`
- `driving`
- `toefl`
- `securities`

Each profile defines app name, tagline, vertical id, bundle id suffix, and colors. The starter profile remains the default.

## Android

Android now has product flavors in `android/app/build.gradle.kts`:

- `starter`
- `driving`
- `toefl`
- `securities`

Example builds:

```bash
./gradlew :app:assembleStarterDebug
./gradlew :app:assembleDrivingDebug
./gradlew :app:assembleToeflDebug
./gradlew :app:assembleSecuritiesDebug
```

The code path is shared. In a production vertical package, replace `shared-content/catalog` and `shared-content/decks` before building the chosen flavor.

## iOS

iOS intentionally stays simpler in the MVP:

- Keep the same SwiftUI code target.
- Replace `shared-content/catalog`, `shared-content/decks`, and `shared-content/metadata/app-brand.json`.
- Use the matching profile from `shared-content/metadata/brands/` as the source for app naming and color decisions.
- When ready for App Store packaging, add Xcode schemes or targets per vertical, but keep the source files shared.

This avoids a heavy cross-platform build system while still making RecallKit Driving, RecallKit TOEFL, and RecallKit Securities straightforward to produce.
