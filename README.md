<div align="center">

<img src="assets/branding/banner.svg" alt="CYBER TOUCH — a neon glass AssistiveTouch alternative for Android" width="100%">

<br>

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.10.01-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Architecture](https://img.shields.io/badge/architecture-MVVM-7B6BFF)](docs/ARCHITECTURE.md)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)
[![Network](https://img.shields.io/badge/INTERNET%20permission-none-critical)](docs/PERMISSIONS.md)

[![CI](https://github.com/ZORO-PLAYZ/cyber-touch/actions/workflows/android-ci.yml/badge.svg)](https://github.com/ZORO-PLAYZ/cyber-touch/actions/workflows/android-ci.yml)
[![Version](https://img.shields.io/badge/version-1.0.1-informational)](CHANGELOG.md)
[![PRs](https://img.shields.io/badge/PRs-welcome-brightgreen)](CONTRIBUTING.md)

**A fully customisable floating avatar, a glass control centre, and a motion
engine — built with Kotlin, Jetpack Compose and MVVM.**

</div>

---

CYBER TOUCH puts a draggable, animated avatar on top of every app. One tap opens
a translucent control menu with real Android actions — navigation, screenshots,
screen recording, brightness, torch, volume, connectivity shortcuts and any app
you like. Everything about the avatar and the menu is tunable in the in-app
studio, from the glow colour to the frame rate.

It is an AssistiveTouch-style tool for Android 8.0 and newer, designed around
three rules:

1. **Real actions only.** No decorative buttons and no silent failures.
2. **Honest limits.** When Android forbids something, the app opens the correct
   system screen and says so.
3. **No network.** The app has no `INTERNET` permission and never reads other
   apps' window content.

---

## Table of contents

- [Project status](#project-status)
- [Features](#features)
- [Install](#install)
- [Build from source](#build-from-source)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [Project structure](#project-structure)
- [Permissions and privacy](#permissions-and-privacy)
- [Admin mode](#admin-mode)
- [Roadmap](#roadmap)
- [Documentation](#documentation)
- [Contributing](#contributing)
- [License](#license)

---

## Project status

> **v1.0.1 — debug builds compile and are installable, but this project has not
> yet been validated on a physical device from this repository.** The code uses
> documented Android APIs and degrades gracefully when a capability is missing,
> however OEM skins differ in torch, brightness, battery management and
> MediaProjection behaviour. See [docs/TESTING.md](docs/TESTING.md) for the
> on-device checklist.

| | |
|---|---|
| Version | `1.0.1` (`versionCode 2`) |
| Min / target SDK | 26 / 35 |
| Language / UI | Kotlin 2.0.21 · Jetpack Compose (BOM 2024.10.01) |
| Build verified with | Gradle 8.7 · AGP 8.5.2 · JDK 17 |
| Output | `app/build/outputs/apk/debug/app-debug.apk` |
| Release build | Configured with R8 + resource shrinking, **no signing config yet** |

## Features

### Floating avatar overlay

- Foreground service overlay (`TYPE_APPLICATION_OVERLAY`, `specialUse` FGS type on
  Android 14+) that survives app switches and reboots.
- Import **PNG, JPG, WEBP or animated GIF**; images are copied into app-private
  storage so the overlay keeps working after the picker closes.
- Size, opacity, shape (circle / rounded square / original), corner radius,
  gradient border, neon glow and drop shadow.
- Drag anywhere, then **snap to the nearest edge**; the position is stored as
  screen ratios and restored after rotation, restart and reboot.
- Configurable **tap, double-tap and long-press** actions (open menu, Home, Back,
  lock, hide avatar, nothing).

### Motion engine

- One `Choreographer` callback drives every procedural effect — no per-frame
  allocations, no blur layers.
- **90 FPS on 90 Hz+ panels, 60 FPS otherwise**, with a remainder accumulator so
  90 FPS is reachable on 120 Hz screens; the window also requests a preferred
  refresh rate.
- Idle float, blinking, breathing, touch squash, drag tilt, menu-open pulse rings,
  charging pulse and sleep mode.
- Presets: **Calm, Energetic, Minimal, Sleepy, Custom** plus a 0.2×–2.5× speed
  slider. The loop pauses while the screen is off.

### Glass control menu

- Translucent Compose activity that opens against the avatar's edge, **over the
  current app** — it uses an empty task affinity so the studio never jumps to the
  foreground.
- **Tap-to-toggle:** tap the avatar to open, tap it again to close.
- Grid (3–5 columns) or list layout, three icon styles, live status header and a
  recording indicator.
- Actions: Home, Back, Recents, Lock, Screenshot, Notifications, Quick Settings,
  Volume ±, Brightness, Flashlight, Record, Wi-Fi, Bluetooth, Mobile data,
  Airplane, app drawer, Hide avatar, Settings, plus unlimited app shortcuts.
- Menu Studio: add, remove, reorder, hide and reset actions; searchable app picker.

### Customisation studio

| Screen | What it does |
|---|---|
| **Dashboard** | Live avatar preview, start/stop overlay, permission hints, behaviour toggles, admin entry point |
| **Avatar Studio** | Image import, size, opacity, shape, border, glow, shadow, gesture mapping |
| **Menu Studio** | Layout, columns, action order/visibility, app shortcuts, reset |
| **Motion Engine** | Presets, effect toggles, float speed, live preview |
| **Theme Studio** | Six presets, custom swatches, glass opacity, corner radius, glow, icon style, saved profiles |
| **Permission Centre** | Live grant status and explanations for every capability |

### Admin console (optional, device-local)

Signing in as the owner (`Aizen`) switches the app to the **White Gold** theme and
unlocks a command deck with:

- **Voice automation** — the system `RecognizerIntent` plus an offline phrase
  parser, with a typed fallback. "Open youtube", "take a screenshot", "start
  recording", "turn on the flashlight", "go home"…
- **Spoken replies** via Android `TextToSpeech`, optional and on-device.
- **One-tap power grid** with live active states for recording and torch.
- **Shake to toggle** the control menu (accelerometer, only while enabled).
- **Live diagnostics** — measured UI FPS, display refresh rate, 90/60 target,
  overlay/accessibility/recording status, torch availability.

Signing out restores the previous theme. The credential is stored as a salted
SHA-256 hash in `AdminAuth.kt`; it is a personalisation lock, **not** a security
boundary — see [SECURITY.md](SECURITY.md).

## Install

### From CI (easiest)

1. Open the **Actions** tab and pick the latest green *Android CI* run.
2. Download the `cybertouch-debug-1.0.1` artifact.
3. Unzip, copy `app-debug.apk` to your phone, open it and allow installing from
   that source.

### From source

```bash
git clone https://github.com/ZORO-PLAYZ/cyber-touch.git
cd REPO
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### First run

1. Open **CYBER TOUCH** → **Launch floating avatar** → grant *Display over other
   apps*.
2. Grant the notification permission on Android 13+ (the overlay still works if
   you decline).
3. Open the **Permission Centre** for optional capabilities: accessibility
   navigation, device-admin lock fallback, brightness writes.
4. Tap the avatar, drag it to an edge, and start customising.

## Build from source

| Requirement | Version |
|---|---|
| JDK | 17 |
| Android SDK | Platform 35, Build-Tools 35.0.0 |
| Gradle | 8.7 (wrapper included) |
| Android Studio | Ladybug or newer (optional) |

```bash
./gradlew assembleDebug     # debug APK
./gradlew lintDebug         # lint report → app/build/reports/
./gradlew assembleRelease   # minified, needs a signing config
```

Toolchain problems, signing and CI details live in
[docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).

## Tech stack

- **Kotlin 2.0** with coroutines and `kotlinx.serialization`
- **Jetpack Compose** (Material 3, Navigation, Lifecycle) for the studio and menu
- **MVVM** with `StateFlow`, `ViewModel` and a single repository
- **Preferences DataStore** holding one JSON `AppSettings` document
- **Foreground services**, `WindowManager` overlay, `AccessibilityService`,
  `MediaProjection`, `CameraManager`, `SensorManager`
- **android-gif-drawable** for animated avatars
- No analytics, no ads, no network code

## Architecture

```
Compose UI (studio + menu)
      │  intents
      ▼
MainViewModel / MenuViewModel
      │  Flow<AppSettings>              │ ActionDispatcher
      ▼                                ▼
SettingsRepository (DataStore+JSON)   Android APIs (accessibility,
      │  Flow<AppSettings>            MediaProjection, torch, volume,
      ▼                                brightness, app launch, settings)
FloatingAvatarService → AvatarView (Choreographer, 90/60 FPS)
```

The repository is the single source of truth: the studio, the overlay service and
the menu all observe the same flow, so a change in the studio is reflected in the
live overlay immediately. Full details — including threading, persistence
guarantees and extension points — are in
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Project structure

```
app/src/main/java/com/cybertouch/
├── CyberTouchApp.kt                 Application, repository, notification channels
├── core/                            Display/FPS, images, media, notifications, permissions
├── data/                            Serializable models, DataStore repository, theme presets
├── overlay/AvatarView.kt            Avatar renderer, animation loop, touch reporting
├── service/                         Overlay FGS, action dispatcher, accessibility,
│                                    device admin, screen capture, boot receiver
└── ui/
    ├── MainActivity.kt              Compose host + bottom navigation
    ├── MainViewModel.kt             Studio state and actions
    ├── screens/                     Dashboard, Avatar, Menu, Motion, Theme, Permissions, Admin login
    ├── menu/                        Translucent control menu activity + view model
    ├── admin/                       Admin console and offline voice parser
    ├── components/                  Glass cards, sliders, pickers, dialogs, previews
    └── theme/                       Palette, typography, Material theme
```

## Permissions and privacy

| Capability | Used for | Without it |
|---|---|---|
| Display over other apps | The overlay itself | Explanation dialog + system settings |
| Accessibility service | Home/Back/Recents/Notifications/Quick Settings/Lock, API 30+ screenshots | Affected actions explain and link to settings |
| Device admin (optional) | Lock fallback on Android 8 | Setup dialog offering accessibility instead |
| Foreground service | Keeping the overlay alive | — |
| Modify system settings (optional) | Brightness writes | Dialog + settings screen |
| MediaProjection consent | Recording, legacy screenshots | Clear "not granted" feedback |
| Storage (Android 8–9 only) | Saving screenshots/recordings | Requested before capture |

**No `INTERNET` permission. No accessibility window content
(`canRetrieveWindowContent="false"`). Nothing leaves the device.**

Android does not let third-party apps toggle Wi-Fi, Bluetooth, mobile data or
airplane mode, so those menu actions open the matching system settings screen.
The full matrix, including the brightness, recording and OEM caveats, is in
[docs/PERMISSIONS.md](docs/PERMISSIONS.md).

## Admin mode

Admin mode is optional and entirely local. It exists to keep the advanced console
out of the way for everyday use: the owner signs in from the dashboard header,
the app switches to the White Gold theme, and the console unlocks voice
automation, diagnostics and the shake gesture. Normal users never need it.

## Roadmap

- [ ] On-device validation pass for every item in [docs/TESTING.md](docs/TESTING.md)
- [ ] Signed release pipeline (AAB) and a store-ready signing config
- [ ] Profile export/import as JSON
- [ ] Per-action long-press shortcuts in the menu
- [ ] Optional haptic vocabulary per gesture
- [ ] Tablet/foldable layout tuning

Have an idea that does not need root, `INTERNET` or window-content access? Open a
feature request.

## Documentation

| Document | Contents |
|---|---|
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Layers, state flow, rendering, services, extension points |
| [docs/PERMISSIONS.md](docs/PERMISSIONS.md) | Capability matrix, OS restrictions, privacy summary |
| [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) | Toolchain, signing, troubleshooting, CI |
| [docs/TESTING.md](docs/TESTING.md) | Device matrix and full manual test checklist |
| [CHANGELOG.md](CHANGELOG.md) | Version history |
| [SECURITY.md](SECURITY.md) | Reporting and design boundaries |

## Contributing

Pull requests are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) and the
[Code of Conduct](CODE_OF_CONDUCT.md) first. Good first contributions: OEM
compatibility fixes, extra theme presets, documentation and translations.

```bash
./gradlew assembleDebug && ./gradlew lintDebug
```

## License

```
Copyright 2026 The CYBER TOUCH Project

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    https://www.apache.org/licenses/LICENSE-2.0
```

See [LICENSE](LICENSE) and [NOTICE](NOTICE) for the full text and third-party
attributions. Android is a trademark of Google LLC; this project is not affiliated
with Google or Apple Inc.
