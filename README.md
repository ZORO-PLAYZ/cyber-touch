# CYBER TOUCH

A neon, glassmorphism AssistiveTouch alternative for Android, built with **Kotlin + Jetpack Compose + MVVM** (`minSdk 26`, `targetSdk 35`).

The app puts a fully customisable floating avatar on top of other apps. Tap it to open a translucent control centre with real system actions, then tune the avatar, motion engine, menu, theme and profiles from the in-app studio.

---

## Project status

- **Debug APK compiled successfully** with Gradle 8.7 / AGP 8.5.2 / Kotlin 2.0.0 / JDK 17 (see `app/build/outputs/apk/debug/app-debug.apk`).
- **Not tested on a physical device or emulator in this build environment** — no usable `adb` device connection was available here. Everything below marked "test on device" should be verified on your phone. The code uses only documented Android APIs and handles missing permissions/capabilities with dialogs rather than silent failures, but real-device behaviour (OEM battery managers, torch, brightness writes, MediaProjection) can vary by manufacturer.
- No release APK was produced; the release build is configured with R8 (`isMinifyEnabled = true`) but only the debug variant was built and verified to compile.

---

## Feature overview

### Floating avatar overlay
- Drawn in a lightweight foreground service (`FloatingAvatarService`, `TYPE_APPLICATION_OVERLAY` + `specialUse` FGS type on Android 14+).
- Import **PNG, JPG, WEBP or animated GIF** through the Android photo picker. Files are copied into app-private storage so the overlay keeps working after the picker closes.
- Custom size (40–120 dp), opacity (20–100%), shape (**Circle / Rounded square / Original**), corner radius, gradient border width and colour, neon glow (colour + intensity) and drop shadow.
- Draggable anywhere; **snaps to the nearest screen edge** after release; position is stored as screen-relative ratios and restored after rotation, app restart and reboot.
- Touch gestures: **single tap**, **double tap** and **long press**, each configurable (open menu / Home / Back / lock screen / hide avatar / do nothing). When a double-tap action is set, single tap waits for Android's double-tap timeout so both gestures coexist.
- Drag + edge-snap handled in the window service; the avatar view itself only reports touches.

### Motion engine (`AvatarView`, `Choreographer`)
- Procedural animation driven by a single `Choreographer` frame callback (no per-frame object allocation for glow/shadow; glow and shadow are stacked translucent shapes rather than blur layers).
- **Frame-rate targeting:** runs at **90 FPS when the display supports 90 Hz or more, otherwise 60 FPS** (assignments use a remainder accumulator, so 90 FPS is also reachable on 120 Hz panels without rounding down to 60). The overlay window also requests a 90 Hz preferred refresh rate as a hint to the system.
- Effects: idle float/bobbing, blinking, breathing scale, touch squash/bounce, drag tilt, menu-open pulse rings, charging glow pulse, sleeping mode.
- **Animation presets:** Calm, Energetic, Minimal, Sleepy, Custom. Speed slider (0.2×–2.5×).
- Loop **pauses automatically when the screen turns off** and resumes on wake, and stops when the overlay is detached/hidden.
- Animated GIFs play frame-by-frame through `android-gif-drawable` and respect the animation master switch, touch and charging reactions.

### Glass control menu (`MenuActivity`)
- Translucent edge-to-edge Compose `Activity` opened by the avatar, positioned against the left or right screen edge depending on where the avatar is.
- The menu activity has an empty task affinity, so tapping the avatar opens **only the quick menu over your current app** and never pulls the Cyber Touch main app to the foreground; dismissing the menu returns you to what you were doing.
- **Tap-to-toggle:** tap the avatar once to open the menu; tap the same avatar again to close it. This works in normal and admin mode (single tap, double tap and long press menu actions all toggle instead of stacking menus).
- Live header with mini avatar preview, navigation status and a recording indicator.
- **Grid mode** (3–5 columns) or **list mode**; three icon styles (**Glass / Solid / Minimal**).
- Default actions: Home, Back, Recents, Lock, Screenshot, Notifications, Quick Settings, Volume +/−, Brightness, Flashlight, Record, Wi‑Fi, Bluetooth, Mobile Data, Airplane, Apps (in-menu app drawer), Hide Avatar, Settings, plus any number of **custom app shortcuts**.
- Menu Studio lets you add/remove actions, reorder them, hide individual actions without deleting them, reset to defaults, and add apps from a searchable app picker (loaded live from the launcher query).

### Customisation studio
- **Dashboard:** live avatar preview, overlay start/stop, missing-permission hint card, studio shortcuts, behaviour toggles (start on boot, haptics), and a small admin icon for optional owner login.
- **Clear on/off feedback:** every switch row changes its tint/background and border when active and shows an `ON` / `OFF` label (active rows use the theme's active fill and border), so enabled options are visibly distinct from disabled ones.
- **Avatar Studio:** live `AvatarView` preview, image picker/removal, size, opacity, shape, border, glow, shadow, touch gesture assignments, snap toggle.
- **Menu Studio:** layout, columns, action list with reorder/show/hide/remove, add action, add app shortcut, reset.
- **Motion Engine:** live preview, presets, all animation toggles, float speed.
- **Theme Studio:** 6 built-in presets (**Cyber Neon, Aurora, Ember, Midnight, Matrix, Solar**), accent/secondary/background swatches, glass opacity, corner radius, glow intensity, icon style, live menu preview, and **saved profiles** (name + apply + delete) that bundle avatar, theme, animation and menu.
- **Permission Centre:** explains each capability before sending you to the relevant system screen, with live granted/not-set status that refreshes whenever you return to the app.

### Admin mode (optional, device-local)
- A login page is reachable from the admin icon in the dashboard header. Normal users never need to sign in.
- Signing in with the owner account (`Aizen`) switches the whole app and control menu to the **White Gold** theme (light cream-white surfaces, deep-gold text/borders, gold accents) and restores the previous theme when signing out.
- After login the admin icon opens the full **Admin Console** (below) instead of the login page.
- The credential is stored locally only as a salted SHA-256 hash (`AdminAuth.kt`); there is no server or network call. The credential check is an on-device personalisation lock, not a cryptographic security boundary.

### Admin Console (owner-only)
The admin panel is a separate command deck with real tools, not placeholder buttons:
- **Voice automation** — tap **Speak a command** to launch the phone's speech recognizer, or type a command if no recognizer is installed. Natural phrases are matched offline by `VoiceCommandParser` and executed through the same `ActionDispatcher` as the control menu: Home, Back, Recents, Notifications, Quick Settings, Lock, Screenshot, Record/Stop, Flashlight, Volume ±, Brightness, Wi-Fi/Bluetooth/Mobile data/Airplane settings, Hide/Show avatar, open the control menu, open system settings, and **open any installed app by name** (e.g. "open youtube").
- **Spoken replies** — optional Android `TextToSpeech` feedback reads command results aloud. TTS is on-device and no audio is stored.
- **One-tap power grid** — 15 live action tiles with active-state highlighting (recording, torch) and the same permission/projection/brightness handling as the menu.
- **Shake to toggle menu** — admin-only accelerometer gesture: shake the phone to open or close the floating control menu while the avatar service is running.
- **Live diagnostics** — real measured UI frame rate, display refresh rate, 90/60 FPS target, overlay/accessibility/recording status, flashlight availability and device/Android version.
- **Voice command reference** — the complete phrase list is shown in the panel so commands are discoverable.
- No microphone permission is requested: voice input is delegated to the system recognizer activity, which owns the microphone and its privacy disclosure. The app still has **no `INTERNET` permission**; some speech recognizers may themselves use the network or need a downloaded offline language pack.

### Persistence
- All settings are stored as a single JSON document in **Preferences DataStore** (`kotlinx-serialization`).
- Decoding ignores unknown keys, coerces invalid enum values to defaults and sanitises numeric ranges, so future fields won't break existing installs. Profiles are stored in the same document.

---

## Permissions and capabilities (honest behaviour)

Cyber Touch **has no `INTERNET` permission** and never requests accessibility window content (`canRetrieveWindowContent="false"`). Nothing leaves the device.

| Capability | Why / how it is used | Behaviour if not granted |
|---|---|---|
| **Display over other apps** (`SYSTEM_ALERT_WINDOW`) | Required to draw the floating avatar above other apps | Dashboard shows an explanation dialog with a button to open the system overlay settings; Launch is not attempted until granted |
| **Accessibility service** (`Cyber Touch Navigation`) | Home, Back, Recents, Notification shade, Quick Settings (Android 12+), Lock screen (Android 9+), and system screenshots (Android 11+) via `AccessibilityService` global actions / `takeScreenshot` | Menu actions needing it show an explanation dialog and open accessibility settings; the overlay, volume, torch, projection capture, app shortcuts and settings shortcuts still work |
| **Device administrator** (optional) | Fallback lock-screen mechanism on Android 8 (and if accessibility is not enabled) using the standard force-lock policy | Lock action shows a setup dialog offering Accessibility (Android 9+) or Device Admin |
| **Foreground service + notifications** | Keeps the overlay alive with an ongoing status notification; shows screenshot/recording progress | Android 13+ asks for notification permission when you first launch the avatar (denying it does not prevent the overlay from running; the FGS notification may then only appear in the system task manager) |
| **Camera torch** (no camera permission needed) | Flashlight action through `CameraManager.setTorchMode` | If the device has no flash unit or the camera is in use, a toast reports that the flashlight is unavailable |
| **Modify system settings** (`WRITE_SETTINGS`, optional) | Brightness slider writes `Settings.System.SCREEN_BRIGHTNESS` / manual mode | Brightness action shows a dialog explaining the permission and opens its settings screen |
| **MediaProjection consent** (per session) | Screen recording, and screenshots on Android 8–10 (system dialog every time) | Consent is requested from `MenuActivity`; cancelling shows "Screen capture permission was not granted". Tokens are used once per session |
| **Storage** (`WRITE_EXTERNAL_STORAGE`, Android 8–9 only) | Writes screenshots to `Pictures/CyberTouch`; recordings on 8–9 go to the app's external Movies folder | On Android 8–9 the menu requests it before capture; Android 10+ uses scoped MediaStore and needs no storage permission |
| **Battery optimisation** (optional) | Exemption helps keep the overlay alive on aggressive OEM firmware | Button opens the system battery optimisation list; never required |
| **Boot completed** | Restores the avatar after reboot / app update when it was left enabled and "Start on boot" is on | — |

### OS restrictions that cannot be bypassed
- **Wi‑Fi, Bluetooth, Mobile Data, Airplane Mode:** Android does not allow third-party apps to toggle these directly. Their menu actions **open the matching system settings screen** (or the closest available screen on the current Android version) instead of pretending to switch them.
- **Quick Settings:** `GLOBAL_ACTION_QUICK_SETTINGS` exists on Android 12+; on older versions the action opens the notification shade and tells the user Quick Settings needs Android 12+.
- **Lock screen:** uses accessibility lock on Android 9+, otherwise Device Admin `lockNow()`.
- **Screen recording:** **video-only H.264 MP4 at 30 fps** into `Movies/CyberTouch`. No audio is recorded because Android's MediaProjection API does not offer direct internal-audio capture without extra playback-capture configuration/permissions, and microphone wasn't requested.
- **Screenshots:** Android 11+ uses the Accessibility screenshot API when the service is connected (no dialog). Otherwise it falls back to the MediaProjection consent dialog.
- Direct **brightness writes** depend on the system honouring `SCREEN_BRIGHTNESS` from an app with `WRITE_SETTINGS`; some OEM skins only reflect this on the next screen update or restrict it further. The Brightness dialog sets manual mode and writes the value; this is the standard public API available without being a system app.

---

## Project structure

```
app/src/main/java/com/cybertouch/
├── CyberTouchApp.kt                  Application, DataStore repo, notification channels
├── core/
│   ├── AppShortcutLoader.kt          Launcher query + launch app
│   ├── DisplayUtils.kt               60/90 FPS refresh-rate targeting
│   ├── ImageStore.kt                 Copy picked image/GIF into private storage
│   ├── MediaStoreUtils.kt            Save screenshots, prepare/finalize recordings
│   ├── NotificationHelper.kt         Channels + overlay/capture notifications
│   └── PermissionUtils.kt            Permission probes + settings intents + device admin
├── data/
│   ├── Models.kt                     All serializable config models + default menu
│   ├── SettingsRepository.kt         DataStore JSON persistence + sanitisation
│   └── ThemePresets.kt               Theme swatches/presets and swatch palettes
├── overlay/AvatarView.kt             Avatar renderer + procedural animation + touch
├── service/
│   ├── ActionDispatcher.kt           Maps menu items to real Android APIs
│   ├── BootReceiver.kt               Restores overlay after boot/update
│   ├── CyberAccessibilityService.kt  Global actions + accessibility screenshots
│   ├── CyberDeviceAdminReceiver.kt   Device admin receiver
│   ├── FloatingAvatarService.kt      Overlay FGS, drag/snap, settings sync
│   └── ScreenCaptureService.kt       MediaProjection screenshots/recording FGS
└── ui/
    ├── MainActivity.kt               Edge-to-edge Compose host + bottom navigation
    ├── MainViewModel.kt              MVVM state/actions for the studio
    ├── ActionVisuals.kt              Action icons + mechanism notes
    ├── AdminAuth.kt                  Salted SHA-256 owner credential check
    ├── PermissionState.kt            Live permission reader (refreshes on resume)
    ├── UiUtils.kt                    Toast helper
    ├── theme/                        Colors, typography, Material theme, LocalThemeConfig
    ├── components/                   Glass cards, sliders, pickers, dialogs, AvatarPreview
    ├── screens/                      Dashboard, Avatar, MenuEditor, Animation, Theme, Permissions, AdminLogin
    ├── admin/                        Admin Console + offline voice command parser
    └── menu/
        ├── MenuActivity.kt           Translucent menu activity + outcome handling
        ├── MenuViewModel.kt          Settings + installed apps state
        └── MenuScreen.kt             Glass control centre UI, app drawer, brightness dialog
```

`app/src/main/res/xml/accessibility_service_config.xml` declares `canRetrieveWindowContent="false"` and `canTakeScreenshot="true"`. The manifest contains no `INTERNET` permission.

---

## Setup and build

### Requirements
- Android Studio Ladybug (or newer) **or** Gradle 8.7 + JDK 17
- Android SDK Platform 35, Build-Tools 35.0.0 (Android Studio will install these automatically)
- A physical Android 8.0+ device (recommended) or emulator

### Open in Android Studio
1. Open the `Assistive-touch` folder.
2. Let Gradle sync. `local.properties` currently points to `/root/Android/Sdk` (this build environment); on your machine Android Studio rewrites or you set `sdk.dir` to your own SDK path.
3. Select the **debug** build variant and Run ▶ on your device.

### Build from the command line
```bash
cd /root/projects/Assistive-touch

# In this environment Gradle 8.7 is installed at /opt/gradle/gradle-8.7 and the SDK at /root/Android/Sdk
export ANDROID_HOME=/root/Android/Sdk
/opt/gradle/gradle-8.7/bin/gradle assembleDebug --no-daemon

# Or, on a normal machine (Gradle wrapper downloads Gradle 8.7):
./gradlew assembleDebug
```
The debug APK is written to:
```
app/build/outputs/apk/debug/app-debug.apk
```
Install it with `adb install -r app/build/outputs/apk/debug/app-debug.apk` or copy it to the phone and open it (allow installing unknown apps for the file manager).

### Note for this ARM64 container only
The Android SDK downloaded into `/root/Android/Sdk` contains x86‑64 `aapt2`, which cannot execute natively on this ARM64 Android host. The build here used an existing qemu-wrapped `aapt2` via the user-level Gradle property:
```
# /root/.gradle/gradle.properties
android.aapt2FromMavenOverride=/root/android-sdk/aapt2
```
This property is **outside the project** and is not needed on a normal x86‑64 development machine or inside Android Studio. `./gradlew` can also be used here if services.gradle.org is reachable to download the Gradle 8.7 distribution; otherwise use the installed `/opt/gradle/gradle-8.7/bin/gradle`.

### Release build (not verified here)
```bash
./gradlew assembleRelease
```
You will need to configure a signing config to install the release APK. R8 minification and resource shrinking are enabled; `proguard-rules.pro` keeps the serialization models.

---

## First-run setup on the device
1. Open **Cyber Touch**.
2. Tap **Launch floating avatar** → allow **Display over other apps** in system settings (the app explains why and opens the correct screen) → return and tap Launch again.
3. Grant the notification permission if asked (Android 13+). The avatar appears on top of other apps with an ongoing notification.
4. Open **Permission Centre** (shield icon on the dashboard) to enable the optional capabilities you want:
   - **Accessibility navigation** — needed for Home/Back/Recents/Notifications/Quick Settings/Lock (Android 9+) and modern screenshots.
   - **Device administrator** — only needed as a lock-screen fallback on Android 8.
   - **Modify system settings** — for the brightness slider.
   - **Allow storage** — only offered on Android 8–9.
5. Tap the avatar to open the control menu; drag it to edges and try double-tap/long-press gestures (configure them in **Avatar Studio**).
6. Customise the menu in **Menu Studio**, the theme in **Theme Studio**, motion in **Motion Engine**, and save complete looks as **Profiles**.

---

## Testing checklist (real device)
- [ ] Overlay permission flow from dashboard; launch/hide avatar; avatar persists across app switch and reboot (with Start on boot).
- [ ] Drag avatar, release → snaps to nearest edge; rotate phone → position stays sensible; remember position after killing/reopening app.
- [ ] Tap avatar → translucent menu appears on the avatar's side; tap outside/back closes it; menu reflects custom columns/layout/icon style/theme.
- [ ] Home, Back, Recents, Notifications, Quick Settings (12+), Lock (9+ / Device Admin fallback), volume +/−, flashlight, brightness slider.
- [ ] Screenshots: Android 11+ with accessibility connected saves without dialog; cancel projection dialog gives clear feedback; Android 10 and below shows consent dialog.
- [ ] Screen recording: consent dialog → REC pill in menu → Stop from menu or notification → MP4 saved to `Movies/CyberTouch`; video-only.
- [ ] Import PNG/JPG/WEBP and an animated GIF in Avatar Studio; resize, shape, border, glow, shadow; preview matches overlay.
- [ ] Motion presets and toggles; confirm animation stops when screen is off (check via battery/visual after wake). On a 90 Hz+ panel check the avatar stays smooth at ~90 FPS (Developer options → Profile HWUI rendering / GPU rendering profile if available to inspect).
- [ ] Open the admin page from the dashboard header, sign in as `Aizen`, confirm the White Gold theme applies across the studio, admin console and menu, then sign out and confirm the previous theme returns.
- [ ] In the Admin Console, run voice commands (speak and typed fallback) for navigation, screenshot, recording, flashlight, brightness, app launch and settings; confirm permission dialogs appear honestly when a capability is missing.
- [ ] Enable **Spoken replies** and confirm TTS reads results; disable it and confirm silence. Enable **Shake to toggle menu** and confirm shaking opens/closes the menu only while admin mode and the overlay are active.
- [ ] Confirm the live FPS meter and display refresh diagnostics update, and the power-grid tiles reflect recording/torch active states.
- [ ] Toggling any switch visibly changes its row fill/border and shows `ON`/`OFF`; verify each toggle persists after killing and reopening the app.
- [ ] Tap the avatar from another app: only the control menu should appear over that app — the Cyber Touch main app must not open; dismissing the menu returns to the previous app. Tap the avatar again while the menu is open and confirm it closes (test with the default single-tap action and with a configured double-tap action).
- [ ] Menu Studio: add/remove/reorder/hide actions, add custom app shortcut, reset defaults; hidden actions stay hidden in the menu.
- [ ] Theme presets + custom colours + profiles save/apply/delete.
- [ ] Wi‑Fi/Bluetooth/Mobile data/Airplane actions open the corresponding system settings screens (documented OS restriction).
- [ ] Accessibility config: service never reads screen content; disabling it causes graceful "Accessibility needed" dialogs.

---

## Known limitations
- No audio in screen recordings (video-only by design).
- Wi‑Fi/Bluetooth/mobile data/airplane mode cannot be toggled directly by third-party apps; actions open settings.
- Brightness changes rely on `WRITE_SETTINGS` and may behave differently on some OEM skins.
- GIF/animation smoothness and FPS depend on device GPU/CPU; animation loop is a single Choreographer callback and pauses when the screen is off.
- No cloud sync/export of profiles; everything stays on-device.
- Release build and device runtime testing are still to be done (only debug compile verified here).
