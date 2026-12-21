# Architecture

CYBER TOUCH is a single-module Android app. It is deliberately small: one
persisted settings document, one overlay service, one Compose activity for the
studio and one translucent activity for the control menu.

```
┌──────────────────────────────────────────────────────────────┐
│ Compose UI                                                   │
│  MainActivity ── Dashboard / Avatar / Menu / Motion /        │
│                  Theme / Permissions / Admin console         │
│  MenuActivity ── glass control centre over other apps        │
│         │                                                    │
│         ▼                                                    │
│  MainViewModel / MenuViewModel  (state + intent handling)    │
└─────────┬────────────────────────────────────────────────────┘
          │ Flow<AppSettings>          │ ActionDispatcher
          ▼                            ▼
┌────────────────────────┐   ┌─────────────────────────────────┐
│ SettingsRepository     │   │ Platform actions                │
│ DataStore + JSON       │   │  AccessibilityService global    │
│ (single source of      │   │  actions, torch, volume,        │
│  truth, sanitised)     │   │  brightness, MediaProjection,   │
└─────────┬──────────────┘   │  app launch, settings intents   │
          │ Flow<AppSettings>│                                 │
          ▼                  └─────────────────────────────────┘
┌──────────────────────────────────────────────────────────────┐
│ FloatingAvatarService (foreground service)                   │
│  window: TYPE_APPLICATION_OVERLAY + AvatarView               │
│  drag, edge snap, position ratios, gestures, shake sensor    │
│  AvatarView: Choreographer loop, glow/shadow, GIF frames     │
└──────────────────────────────────────────────────────────────┘
```

## Layers

| Layer | Package | Responsibility |
|---|---|---|
| Presentation | `ui/screens`, `ui/menu`, `ui/components`, `ui/theme` | Compose screens, glass components, theme resolution |
| State | `ui/MainViewModel.kt`, `ui/menu/MenuViewModel.kt` | Combine repository flows into UI state; translate UI intents into repository writes or dispatcher calls |
| Domain/actions | `service/ActionDispatcher.kt`, `ui/ActionVisuals.kt`, `ui/admin/VoiceCommand.kt` | Map an abstract action to a real Android API and return a human-readable `ActionOutcome` |
| Data | `data/Models.kt`, `data/SettingsRepository.kt`, `data/ThemePresets.kt` | Serializable config models, defaults, persistence and sanitisation |
| Platform | `service/*`, `overlay/AvatarView.kt`, `core/*` | Services, overlay rendering, media, notifications, permission probes |

Dependencies point downward only. The overlay service and the activities never
talk to each other directly; they both observe `SettingsRepository`, and the
menu communicates lifecycle events through a broadcast the overlay listens for
(`MenuActivity.closeIfOpen()` ↔ `FloatingAvatarService.toggleMenu()`).

## State and persistence

- `SettingsRepository` owns a single JSON document (`AppSettings`) stored under
  the `settings_json` key of a Preferences DataStore named
  `cyber_touch_settings`.
- Every read goes through `decode()` → `sanitize()`. Unknown keys are ignored
  (`ignoreUnknownKeys = true`), invalid enum values are coerced
  (`coerceInputValues = true`) and numeric ranges are clamped. A corrupt document
  falls back to defaults instead of crashing.
- Writes are transactional: `update { transform }` re-reads the current document
  inside `DataStore.edit`, applies the transform, sanitises and re-encodes. This
  keeps concurrent writers (studio, overlay, menu) from clobbering each other.
- Because the entire config is one document, adding a field is a one-line model
  change plus a default. The trade-off is that every write rewrites the whole
  document — negligible at this size (a few KB).

## Overlay service

`FloatingAvatarService` is a foreground service with `specialUse` type on
Android 14+.

- Adds one `AvatarView` to `WindowManager` with `TYPE_APPLICATION_OVERLAY`.
- `observeSettings()` collects the settings flow and re-applies size, opacity,
  shape, border, glow, shadow, image and animation config to the live view, so
  the studio preview and the overlay always agree.
- Position is stored as screen-relative ratios (`xRatio`, `yRatio`) and
  recomputed against real display bounds on rotation, insets changes and
  process restart, so the avatar stays on the same edge on any screen size.
- Drag, edge-snap animation and gesture disambiguation live in the service;
  `AvatarView` only reports raw touch events through its `Listener`.
- The accelerometer is registered only while admin mode, the shake toggle and
  the service are all active, and unregistered otherwise — no idle sensor drain.
- `onDestroy` removes the view, cancels the animation callback and unregisters
  receivers/sensors. `BootReceiver` restarts the service after boot or app update
  when the user left the overlay enabled.

## Rendering and frame pacing

`AvatarView` is a custom `View`:

- One `Choreographer` frame callback drives all procedural motion. No animator
  objects, no per-frame allocations in the draw path.
- Glow and shadow are stacked translucent shapes rather than `BlurMaskFilter` or
  `RenderEffect`, which are expensive on low-end GPUs.
- `DisplayUtils` reports the display refresh rate and the target frame rate:
  **90 FPS when the panel supports ≥ 90 Hz, otherwise 60 FPS**. Frame
  assignments use a remainder accumulator so a 90 Hz target is reachable on a
  120 Hz panel without rounding to 60. The window also requests a preferred
  refresh rate as a hint.
- The loop pauses on `ACTION_SCREEN_OFF` and resumes on `ACTION_SCREEN_ON`; GIF
  frames are advanced through `android-gif-drawable` and honour the same clock.

## Control menu

`MenuActivity` is a translucent, edge-to-edge Compose activity:

- `android:taskAffinity=""` plus `excludeFromRecents` keeps it out of the main
  app's task, so tapping the avatar shows only the menu over the current app.
- The menu is positioned against the same edge as the avatar.
- Actions are executed by `ActionDispatcher.execute()`; the returned
  `ActionOutcome` drives toasts, dialogs and the recording indicator.
- Tapping the avatar while the menu is open broadcasts a close request instead of
  opening a second menu, which is why tap-to-toggle works with any configured
  gesture.

## Permissions

Capabilities are requested lazily, at the moment the user asks for a feature that
needs them, and each one has an explanation dialog. See
[docs/PERMISSIONS.md](PERMISSIONS.md) for the full matrix and the honest
limitations. The app declares **no** `INTERNET` permission and sets
`canRetrieveWindowContent="false"` on the accessibility service.

## Admin mode

`AdminAuth` verifies a device-local salted SHA-256 hash and returns a boolean.
Admin mode is stored in `AppSettings.admin.mode`; when it is on, the theme
resolver swaps in the White Gold palette and the dashboard routes the admin icon
to the console. Sign-out restores the previously selected theme. This is a
personalisation lock, not a security boundary — see [SECURITY.md](../SECURITY.md).

## Where to add things

| I want to… | Touch |
|---|---|
| Add a menu action | `ActionType` in `data/Models.kt`, handle it in `ActionDispatcher.execute()`, add visuals in `ui/ActionVisuals.kt` |
| Add a voice phrase | `ui/admin/VoiceCommand.kt` (parser) and the reference list in `AdminPanelScreen.kt` |
| Add a setting | Field in the matching `*Config` model with a default; add a control in the relevant screen |
| Add a theme preset | `data/ThemePresets.kt` |
| Add a studio screen | New file in `ui/screens/`, route in `MainActivity.kt`, entry point on the dashboard |
| Change animation behaviour | `overlay/AvatarView.kt` (draw + clock) and `AnimationConfig` in `Models.kt` |
