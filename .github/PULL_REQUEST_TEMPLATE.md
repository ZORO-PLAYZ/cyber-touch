## Summary

<!-- What does this change do, and why? -->

## Type of change

- [ ] Bug fix
- [ ] New feature
- [ ] UI / theme change
- [ ] Refactor (no behaviour change)
- [ ] Documentation / tooling

## Related issues

<!-- Closes #123 -->

## How was it tested?

- [ ] `./gradlew assembleDebug`
- [ ] `./gradlew lintDebug` (no new errors)
- [ ] Installed on a device/emulator — device, Android version and OEM:
- [ ] Compile-verified only (explain why)

## Checklist

- [ ] Settings remain backwards compatible (`AppSettings` defaults + tolerant decoding).
- [ ] No `INTERNET` permission and no accessibility window-content retrieval added.
- [ ] No fake or placeholder actions: blocked platform features open system settings and say so.
- [ ] `CHANGELOG.md` updated under `Unreleased` for user-visible changes.
- [ ] No secrets, keystores, `local.properties` or build output in the diff.
