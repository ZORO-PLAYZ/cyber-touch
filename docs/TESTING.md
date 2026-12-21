# Testing checklist

The build in this repository is **compile-verified only** in the environment where
it was produced (no device or emulator was available). Everything below must be
run on a real phone before calling a release stable.

## Suggested device matrix

| Android | Why |
|---|---|
| 8.0 / 8.1 (API 26/27) | Oldest supported; device-admin lock fallback, legacy storage permission, MediaProjection screenshots |
| 10 (API 29) | Scoped storage transition, MediaProjection screenshot path |
| 11–12 (API 30/31) | Accessibility screenshot API, Quick Settings global action |
| 13 (API 33) | Notification permission, `POST_NOTIFICATIONS` flow |
| 14–15 (API 34/35) | `specialUse` foreground service type, FGS start restrictions, predictive back |

Add at least one aggressive OEM skin (Xiaomi/HyperOS, Samsung One UI, Oppo/vivo)
because background-kill behaviour differs.

## Smoke test

- [ ] Fresh install, open the app: dashboard renders, no crash, version shown.
- [ ] Tap **Launch floating avatar** → overlay permission dialog → grant → Launch.
- [ ] Avatar appears, is draggable, snaps to an edge on release.
- [ ] Tap the avatar: the control menu opens over the current app, on the same side.
- [ ] Tap the avatar again: the menu closes and you stay in the previous app.
- [ ] Tap outside / press Back: menu closes.
- [ ] Stop the avatar from the dashboard: overlay and notification disappear.

## Overlay and gestures

- [ ] Drag → snap to nearest edge; rotate the device → avatar stays on a sensible edge and inside the screen.
- [ ] Kill the app process, relaunch → position is remembered.
- [ ] Enable **Start on boot**, reboot → avatar returns (and does not return when the toggle is off).
- [ ] Configure single tap / double tap / long press actions and verify each fires exactly once.
- [ ] With a double-tap action configured, a single tap still waits for the double-tap timeout and then fires once.
- [ ] Hide avatar action works and the overlay can be restored.

## Avatar customisation

- [ ] Import PNG, JPG, WEBP and an animated GIF; overlay matches the preview.
- [ ] Size, opacity, shape, corner radius, border width/colour, glow and shadow all update the live overlay.
- [ ] GIF animation respects the animation master switch and pauses when the screen turns off.
- [ ] Remove image → fallback avatar renders.

## Motion engine

- [ ] Each preset (Calm, Energetic, Minimal, Sleepy) looks different and stable.
- [ ] Speed slider range behaves; no visual jitter at high speed.
- [ ] Touch squash, drag tilt, menu-open pulse and charging pulse all trigger.
- [ ] On a 90 Hz+ panel the avatar runs at ~90 FPS; on 60 Hz panels it stays at 60 FPS. Verify with Developer options → *Profile HWUI rendering* or the admin console FPS meter.
- [ ] Screen off/on does not leave the animation stuck or drain battery while off.

## Control menu actions

- [ ] Home, Back, Recents, Notifications, Quick Settings (12+), Lock (9+ / Device Admin fallback).
- [ ] Volume +/−, flashlight, brightness dialog (with and without `WRITE_SETTINGS`).
- [ ] Screenshot: Android 11+ without a dialog when accessibility is connected; Android 8–10 with the projection dialog; cancelling shows a clear message.
- [ ] Screen recording: consent → REC pill → stop from menu and from the notification → MP4 in `Movies/CyberTouch`, video-only.
- [ ] Wi-Fi, Bluetooth, mobile data and airplane mode open the matching system settings screens.
- [ ] App drawer lists installed apps and launches them.
- [ ] Grid/list layout, column count, icon style and theme all apply to the menu.
- [ ] Hidden actions stay hidden; reordering persists; reset restores defaults.

## Studio and persistence

- [ ] Every toggle visibly changes its row (active fill/border + `ON`/`OFF`).
- [ ] All settings survive a process kill and a reboot.
- [ ] Six theme presets and custom swatches apply to both studio and menu.
- [ ] Profiles save, apply and delete; applying a profile restores avatar + theme + motion + menu.
- [ ] Permission Centre shows live status and refreshes after returning from system settings.

## Admin mode

- [ ] Wrong password is rejected; `Aizen` with the owner password signs in.
- [ ] White Gold theme applies across studio, menu and console; signing out restores the previous theme.
- [ ] Admin console power grid reflects recording/torch state.
- [ ] Voice commands: speak and typed fallback for navigation, screenshot, recording, flashlight, brightness, "open <app>" and settings.
- [ ] Missing capability → explanation dialog, not a silent failure.
- [ ] Spoken replies on/off; no audio when disabled.
- [ ] Shake to toggle works only while admin mode + toggle + overlay are enabled, and stops when any is disabled.
- [ ] Live FPS and refresh-rate diagnostics update.

## Regression checks

- [ ] The control menu never brings the main app to the foreground.
- [ ] No crash when the accessibility service is disabled mid-session.
- [ ] No crash when the overlay permission is revoked while the service runs.
- [ ] `adb logcat` shows no repeated exceptions during a 10-minute idle run.

## Capturing evidence

```bash
adb logcat -c
# reproduce the issue
adb logcat -d -s com.cybertouch:V AndroidRuntime:E > cybertouch-log.txt
adb shell dumpsys activity services com.cybertouch > services.txt
```

Attach the filtered log to the bug report and state the device, OEM skin and
Android version.
