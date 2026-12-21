# Changelog

All notable changes to CYBER TOUCH are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed
- Toolchain maintenance: Kotlin 2.0.21, android-gif-drawable 1.2.33 and
  GitHub Actions workflow updates (`setup-java` v6, `upload-artifact` v7,
  `gradle/actions` v6).
- CI now retries the debug build on transient Maven Central `429` responses and
  Dependabot is limited to patch-level Gradle updates for the pinned toolchain.

### Planned
- Real-device validation pass for every row of the [testing checklist](docs/TESTING.md).
- Release signing configuration and a signed APK/AAB pipeline.
- Export/import of profiles as JSON.

## [1.0.1] - 2026-12-21

### Added
- **Admin Console** for the owner account: one-tap power grid, live diagnostics
  (measured UI FPS, display refresh rate, overlay/accessibility/recording status),
  and a discoverable voice-command reference.
- **Voice automation** built on the system `RecognizerIntent` plus an offline
  phrase parser, with a typed fallback when no recognizer is installed.
- **Spoken replies** through Android `TextToSpeech`, optional and on-device only.
- **Shake to toggle** gesture (accelerometer), active only while admin mode,
  the toggle and the overlay service are all enabled.
- Tap-to-toggle behaviour for the control menu: tapping the avatar again closes
  an open menu instead of stacking another one.

### Changed
- Version bumped to `1.0.1` (`versionCode 2`).
- README expanded with the admin console, voice reference and test checklist.

## [1.0.0] - 2026-12-20

### Added
- Floating avatar overlay foreground service with drag, edge snap and
  position persistence.
- Custom avatar pipeline: PNG/JPG/WEBP/animated GIF import, size, opacity,
  shape, border, glow and shadow controls.
- Choreographer-driven motion engine with presets, touch reactions, charging
  pulse, sleep mode and a 90 FPS target on high-refresh displays (60 FPS fallback).
- Translucent glass control menu with real Android actions: navigation,
  lock, screenshot, notifications, quick settings, volume, brightness,
  flashlight, screen recording, connectivity shortcuts and an app drawer.
- Customisation studio: Dashboard, Avatar, Menu, Motion, Theme and
  Permission screens backed by a single DataStore JSON document.
- Six theme presets, accent/secondary/background swatches, glass opacity,
  corner radius, icon styles and saveable profiles.
- Optional device-local admin login (`Aizen`) that switches the app to the
  White Gold theme and restores the previous theme on sign-out.
- Accessibility service for global actions and API 30+ screenshots,
  optional device administrator lock fallback, MediaProjection capture service.

### Fixed
- The control menu no longer pulls the main app to the foreground:
  `MenuActivity` declares an empty `taskAffinity`.
- Toggle rows now show an active fill/border and an `ON`/`OFF` label so
  enabled options are visually distinct from disabled ones.

### Security
- No `INTERNET` permission. No accessibility window-content retrieval.
  All settings, images and profiles stay in app-private storage.

[Unreleased]: https://github.com/ZORO-PLAYZ/cyber-touch/compare/v1.0.1...HEAD
[1.0.1]: https://github.com/ZORO-PLAYZ/cyber-touch/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/ZORO-PLAYZ/cyber-touch/releases/tag/v1.0.0
