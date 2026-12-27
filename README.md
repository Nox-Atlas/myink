<img src="docs/icon.svg" alt="" width="96">

# MyInk

[Français](README.fr.md)

A note-taking app for Android tablets with a stylus: pressure-sensitive ink, PDF markup, forms, tasks. No ads, no account required, and your notebooks stay on the tablet. The interface is in French only for now.

| | |
|---|---|
| ![Editor, light theme](docs/screenshots/editeur-clair.png) | ![Editor, dark theme](docs/screenshots/editeur-sombre.png) |

## Features

- **Pens**: seven types, favourite pens, adjustable pressure sensitivity, pencil grain.
- **Notebooks**: pages or infinite canvas, shapes, tables, sticky notes, ruler, lasso, laser pointer, form pages.
- **PDF**: import and markup; export to PDF, PNG and an Obsidian folder.
- **Organising**: folders, tags, graph of linked notes, tasks with reminders (Todoist optional), focus timer.
- **Optional, off by default**: Google Drive sync, handwriting recognition and search, AI summaries on the tablet or with your own Claude or Gemini key.

## Install

Android 10 or later, ARM tablet.

- **With F-Droid** (offers updates automatically): add this repository, shared with Séance and Nexora:
  `https://nox-atlas.github.io/seance/fdroid/repo?fingerprint=9A15E0437E1156695D478CC96E68B553828CAB6632FB873A2C129A531F002107`
- **Manually**: download the APK from the [latest release](https://github.com/nox-atlas/myink/releases/latest).

Always install over the current version: uninstalling deletes the notes on the tablet.

SHA-256 fingerprint of the app certificate:

```
0f30ec66cb0b8b741c8f57c6c03949b83266e1e40c5ca93189a3a84f2204be1a
```

## Google components

Handwriting recognition uses ML Kit and Drive sync uses Google Play services. Both are proprietary, so MyInk is not in the official F-Droid catalogue. Everything else works without them.

Details: [privacy policy](PRIVACY.md).

## Known limits

- Tested on one tablet only (Samsung SM-X520, Android 17).
- Export anything important: sync is not a guaranteed backup.

## Build

You need JDK 17 and Android SDK 35.

```
./gradlew testReleaseUnitTest assembleRelease
```

Without a `keystore.properties` file the APK comes out unsigned. In a build you sign yourself, Drive works only after you create an Android OAuth client in your own Google Cloud project (package name, SHA-1 of your key, Drive API enabled). No secret goes in the code.

## License and credits

[GPL-3.0](LICENSE). MyInk is a modified version of [Openink](https://github.com/Parth-Kinkar/openink) 2.7.2 by Parth Kinkar, changed since December 2026; see the [changelog](CHANGELOG.md). It is not affiliated with Openink, Google, Obsidian, Todoist or Anthropic.
