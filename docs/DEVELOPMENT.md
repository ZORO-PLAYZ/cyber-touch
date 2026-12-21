# Development guide

## Toolchain

| Component | Version |
|---|---|
| JDK | 17 |
| Gradle | 8.7 (wrapper) |
| Android Gradle Plugin | 8.5.2 |
| Kotlin | 2.0.21 |
| Compose BOM | 2024.10.01 |
| compileSdk / targetSdk | 35 |
| minSdk | 26 |
| Build-Tools | 35.0.0 |

`gradle.properties` caps Gradle at 2 workers and disables parallel builds so the
project stays buildable on low-memory machines and phones running a Linux
container.

## Common commands

```bash
./gradlew assembleDebug          # debug APK
./gradlew installDebug           # install on the connected device
./gradlew lintDebug              # Android Lint report
./gradlew assembleRelease        # minified release (needs a signing config)
./gradlew clean
```

Output paths:

```
app/build/outputs/apk/debug/app-debug.apk
app/build/reports/lint-results-debug.html
```

Install and watch logs:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -s com.cybertouch:V AndroidRuntime:E
```

## Android Studio

1. **File → Open** the repository folder.
2. Let Gradle sync; Studio writes `local.properties` with your SDK path.
3. Select the `debug` variant and run on a device.

`local.properties` is git-ignored and must never be committed.

## Signing a release build

The release build type enables R8 and resource shrinking. To install it you need
a signing config. Create `keystore.properties` **outside version control** (or use
environment variables in CI):

```properties
storeFile=/absolute/path/to/release.jks
storePassword=…
keyAlias=cybertouch
keyPassword=…
```

Then add the config to `app/build.gradle.kts` and reference it from
`signingConfigs`. Keep the keystore and passwords out of the repository — the
included CI workflow only publishes debug-signed artifacts.

## Troubleshooting

**`SDK location not found`** — create `local.properties` with
`sdk.dir=/path/to/Android/Sdk`, or set `ANDROID_HOME`.

**`Unsupported class file major version` / Kotlin daemon errors** — the build
requires JDK 17. Check with `./gradlew -version` and point `JAVA_HOME` at a JDK 17
installation.

**`aapt2` fails to execute on an ARM64 Linux host** — the AAPT2 binary published
to Maven is x86-64. On ARM64 you can point Gradle at a native or emulated binary
through the user-level property:

```properties
# ~/.gradle/gradle.properties  (not part of the repository)
android.aapt2FromMavenOverride=/path/to/aapt2
```

Use the same mechanism if you build inside an Android/Linux container without
x86-64 emulation.

**Out-of-memory during builds** — lower `org.gradle.workers.max` or raise
`org.gradle.jvmargs` in `gradle.properties` depending on available RAM.

**Gradle wrapper cannot download** — the wrapper pins Gradle 8.7 from
`services.gradle.org`. Behind a restricted network, install Gradle 8.7 locally
and run `gradle assembleDebug` instead.

**Overlay does not appear after install** — grant *Display over other apps* in
system settings; the dashboard explains and links to it. On some OEM skins
(Xiaomi, Oppo, vivo, Samsung) also allow autostart/background activity for the app
or the service may be killed when the screen is off.

## Continuous integration

`.github/workflows/android-ci.yml` builds the debug APK on every push and pull
request, runs lint (report only, since the project intentionally sets
`abortOnError = false`) and uploads the APK plus the lint HTML report as
artifacts.

`.github/workflows/release.yml` runs on `v*` tags and publishes a draft GitHub
release containing the debug APK and its SHA-256 checksum. Tagging is therefore
the way to cut a build for testers:

```bash
git tag -a v1.0.1 -m "CYBER TOUCH 1.0.1"
git push origin v1.0.1
```
