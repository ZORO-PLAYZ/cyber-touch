# Permissions and platform limits

CYBER TOUCH requests capabilities lazily, explains each one before sending you to
the matching system screen, and never pretends an action worked when Android
blocked it.

The app declares **no `INTERNET` permission** and the accessibility service is
configured with `canRetrieveWindowContent="false"`. Nothing leaves the device.

## Capability matrix

| Capability | Declared as | Used for | If not granted |
|---|---|---|---|
| Display over other apps | `SYSTEM_ALERT_WINDOW` | Drawing the floating avatar above other apps | Dashboard shows an explanation dialog and a button to the system overlay settings; Launch is not attempted |
| Accessibility service | `BIND_ACCESSIBILITY_SERVICE` (`Cyber Touch Navigation`) | Home, Back, Recents, notification shade, Quick Settings (12+), Lock (9+), screenshots (11+) | Actions that need it show an explanation dialog and open accessibility settings; volume, torch, MediaProjection capture, app shortcuts and settings shortcuts still work |
| Device administrator | `BIND_DEVICE_ADMIN` (optional) | Lock-screen fallback on Android 8 and when accessibility is off | Lock action offers a setup dialog: Accessibility (9+) or Device Admin |
| Foreground service + notification | `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS` (13+) | Keeps the overlay alive; shows capture progress | Overlay still runs; the FGS notification may only appear in the system task manager |
| Camera torch | none — `CameraManager.setTorchMode` | Flashlight action | Toast explains the flashlight is unavailable (no flash unit or camera busy) |
| Modify system settings | `WRITE_SETTINGS` (optional) | Brightness slider | Dialog explains the permission and opens its settings screen |
| MediaProjection consent | per-session system dialog | Screen recording; screenshots on Android 8–10 | Cancelling reports "Screen capture permission was not granted"; tokens are single-use |
| Storage | `WRITE_EXTERNAL_STORAGE` (Android 8–9 only) | Screenshots in `Pictures/CyberTouch`, recordings in the app's Movies folder | Requested before capture on 8–9; Android 10+ uses scoped MediaStore and needs no permission |
| Battery optimisation exemption | optional | Keeps the overlay alive on aggressive OEM firmware | Button opens the system battery optimisation list; never required |
| Boot completed | `RECEIVE_BOOT_COMPLETED` | Restores the avatar after reboot or app update when it was left enabled | — |

## Limits that cannot be bypassed without root or a system app

- **Wi-Fi, Bluetooth, mobile data, airplane mode** — third-party apps cannot
  toggle these. The actions open the corresponding system settings screen and the
  UI says so. No silent failures.
- **Quick Settings** — `GLOBAL_ACTION_QUICK_SETTINGS` exists on Android 12+; on
  older versions the action opens the notification shade and explains the
  requirement.
- **Lock screen** — accessibility lock on Android 9+, otherwise Device Admin
  `lockNow()`.
- **Screen recording** — video-only H.264 MP4 at 30 fps in `Movies/CyberTouch`.
  Android's MediaProjection API does not expose internal audio without extra
  playback-capture configuration and the app does not request the microphone.
- **Screenshots** — accessibility screenshot API on Android 11+ when the service
  is connected (no dialog); otherwise the MediaProjection consent dialog.
- **Brightness** — depends on the system honouring `SCREEN_BRIGHTNESS` writes from
  an app holding `WRITE_SETTINGS`; some OEM skins apply the change on the next
  screen update or restrict it further.
- **Background limits** — the overlay runs as a foreground service, which is the
  supported mechanism. OEM battery managers can still kill it; the dashboard
  links to the battery optimisation list.

## Privacy summary

| Data | Where it lives |
|---|---|
| Settings, profiles, admin flag | App-private DataStore (`cyber_touch_settings`) |
| Imported avatar images/GIFs | App-private files directory |
| Screenshots / recordings | Public media collections, only when you trigger the action |
| Voice commands | Handled by the system speech recognizer activity; nothing is stored by this app |
| Spoken replies | Android `TextToSpeech`, on-device engine |
| Analytics / telemetry | None — the app has no network permission |
