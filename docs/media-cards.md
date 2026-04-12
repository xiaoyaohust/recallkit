# Media Cards

RecallKit card JSON already includes media-ready fields:

- `contentType`
- `mediaRefs`

The third-priority MVP keeps media rendering as an explicit placeholder in study, review, and search screens. This lets the pure text learning loop stay stable while making content authors safe to start adding metadata for future vertical decks.

Recommended `contentType` values:

- `text`
- `image`
- `audio`
- `mixed`

Recommended `mediaRefs` values are local paths relative to a future shared-content media directory, for example:

```json
{
  "contentType": "image",
  "mediaRefs": ["images/driving/sign-stop.png"]
}
```

Next implementation step:

- iOS: add local image rendering with SwiftUI `Image` from bundled/imported resources, then audio with `AVAudioPlayer`.
- Android: add local image rendering through Compose image resources or decoded local files, then audio with `MediaPlayer` or ExoPlayer only if it becomes justified.
