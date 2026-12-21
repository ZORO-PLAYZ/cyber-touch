# Contributing to CYBER TOUCH

Thanks for taking the time to contribute. This project is a single-module
Android app written in Kotlin with Jetpack Compose and a small MVVM layer, so
most contributions are straightforward Kotlin changes.

## Ground rules

- **Stay honest about Android limits.** No fake toggles, no placeholder buttons
  and no actions that silently do nothing. If the platform blocks something,
  open the relevant system screen and say so in the UI.
- **Keep the network out.** The app ships without the `INTERNET` permission and
  must not read accessibility window content. Pull requests that add either will
  be declined unless they are discussed first.
- **Respect existing users' settings.** `AppSettings` is persisted as JSON in
  DataStore. New fields need defaults, and decoding must keep tolerating old
  documents (see `SettingsRepository`).
- **One concern per pull request.** Small, reviewable changes get merged faster.

## Development setup

Requirements: JDK 17, Android SDK Platform 35 and Build-Tools 35.0.0.
Android Studio Ladybug or newer is recommended.

```bash
git clone https://github.com/ZORO-PLAYZ/cyber-touch.git
cd REPO
./gradlew assembleDebug     # builds app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug      # installs on a connected device
```

`local.properties` is machine specific and ignored by git. Do not commit it.
See [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) for build variants, common
toolchain problems and the ARM64 container notes.

## Code style

- Kotlin official style, 4-space indentation, trailing commas enabled
  (see `.editorconfig`).
- Compose UI stays in `ui/`, platform plumbing in `service/` and `core/`,
  persisted models in `data/`. Keep new code in the matching package.
- State flows one way: settings live in `SettingsRepository`, the UI reads them
  through `MainViewModel`/`MenuViewModel`, and side effects go through
  `ActionDispatcher`.
- New user-facing strings belong in `res/values/strings.xml` where practical.
- Comments explain *why*, not *what*. Match the tone of the surrounding file.

## Commit messages

[Conventional Commits](https://www.conventionalcommits.org/) are preferred:

```
feat(menu): add per-action long-press shortcuts
fix(overlay): keep position after rotation
docs(readme): document brightness limitations
```

Keep the subject under 72 characters and describe the user-visible effect.

## Pull request checklist

- [ ] `./gradlew assembleDebug` succeeds locally.
- [ ] `./gradlew lintDebug` shows no new errors.
- [ ] The change was tried on a device or emulator (say which Android version
      and OEM), or the PR states clearly that it is compile-verified only.
- [ ] `CHANGELOG.md` has an entry under `Unreleased` for user-visible changes.
- [ ] No secrets, keystores, `local.properties`, SDK paths or build output are
      included in the diff.
- [ ] Documentation is updated when behaviour or permissions change.

## Reporting bugs and requesting features

Use the issue templates. For bugs, include the Android version, device model/OEM
skin, the exact steps, what you expected and what happened, plus a `logcat`
excerpt filtered to `com.cybertouch` if you can capture one.

Please do not open public issues for security problems — see [SECURITY.md](SECURITY.md).

## License

By contributing you agree that your contributions are licensed under the
Apache License 2.0, as described in [LICENSE](LICENSE).
