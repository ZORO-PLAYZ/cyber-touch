# Security policy

## Supported versions

| Version | Supported |
|---------|-----------|
| 1.0.x   | ✅        |
| < 1.0   | ❌        |

CYBER TOUCH is an overlay/accessibility utility, so security reports are taken
seriously even though the app has no backend.

## Reporting a vulnerability

Please **do not** open a public issue. Use GitHub's private reporting flow:

1. Open the repository on GitHub.
2. Go to **Security** → **Report a vulnerability**.
3. Describe the issue, the affected version, the Android version/device and the
   steps to reproduce.

You can expect an acknowledgement within a few days. If the report is accepted,
a fix will be prepared and a coordinated disclosure date agreed before any
public write-up.

## Scope and design boundaries

These are intentional design decisions, not vulnerabilities:

- **No network access.** The app does not declare the `INTERNET` permission and
  sends nothing off the device. Voice input is delegated to the system speech
  recognizer activity, which may itself use the network; that is outside this
  app's control and is disclosed in the README.
- **No accessibility window content.** `accessibility_service_config.xml` sets
  `canRetrieveWindowContent="false"`. The service only performs global actions
  and API 30+ screenshots.
- **Device-local admin login.** The `Aizen` credential is stored as a salted
  SHA-256 hash in `AdminAuth.kt`. It is a personalisation lock that switches the
  app to the White Gold theme and unlocks the admin console; it is **not** a
  cryptographic security boundary and must not be used to protect sensitive data.
- **Overlay and accessibility permissions are user-granted OS capabilities.**
  The app cannot grant them to itself, and removing them disables the
  corresponding features gracefully.
- **Screenshots and recordings** are written to public media collections only
  when the user explicitly triggers the action, and require a MediaProjection
  consent dialog (or the accessibility screenshot API on Android 11+).

## Hardening tips for users

- Only install builds you produced yourself or that came from this repository.
- Review enabled accessibility services in Android settings and disable any you
  no longer use.
- Revoke "Display over other apps" for apps you do not trust.
