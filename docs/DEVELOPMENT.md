# Android development environment

## Verified toolchain contract

| Component | Required value |
|---|---|
| Runner OS in CI | Ubuntu 24.04 |
| JDK | Temurin 17 |
| Gradle | 8.13, through the checked-in Wrapper only |
| Android compile SDK | API 35 |
| Android instrumentation emulator | API 34, x86_64, Pixel 2 profile |
| Android Build Tools | 35.0.0 |
| Android Platform Tools | Installed through SDK Manager |
| Android Emulator | Installed through SDK Manager |
| Android Gradle Plugin | 8.9.2 |
| Kotlin | 2.1.21 |
| KSP | 2.1.21-2.0.2 |
| Room | 2.7.2 |
| Application ID | com.aq.sanadat |
| Room database | aq_sanadat.db, schema version 2 |

The versions above are the repository contract. Do not use a globally installed Gradle version or silently upgrade the Android/Kotlin/Room toolchain during feature work. Change versions as a separate, tested dependency update.

## Required environment variables

Set both variables to the same Android SDK directory:

- `ANDROID_HOME`
- `ANDROID_SDK_ROOT`

Do not commit `local.properties`; it is machine-specific and ignored by Git.

## Persistent GitHub Codespaces environment

The repository includes a Dev Container under `.devcontainer/`. Create the Codespace from branch `rebuild/aqsmart-android-foundation` (do not choose `main` while this foundation is under validation):

1. Open the repository on GitHub.
2. Select **Code → Codespaces → Create codespace on rebuild/aqsmart-android-foundation**.
3. Wait for the container's post-create bootstrap to finish. It installs Android Command-line Tools, accepts SDK licenses, installs the pinned API 34/35 platforms, Build Tools 35.0.0, Platform Tools and Emulator, then runs the same environment verifier used by CI.
4. In the Codespace terminal, run:

   ```bash
   bash .github/scripts/verify-android-environment.sh
   ./gradlew :core:domain:test :core:database:testDebugUnitTest :app:testDebugUnitTest --stacktrace --no-daemon
   ./gradlew :app:assembleDebug --stacktrace --no-daemon
   ```

The Codespace is the persistent interactive development workspace; its home directory and Gradle caches persist across stop/start cycles. GitHub Actions remains the clean-room acceptance environment and runs emulator instrumentation on its hosted API 34 emulator. Do not assume a nested Android emulator will run inside every Codespace host: use CI's emulator job as the required device-test gate. A Codespace itself is not created by committing these configuration files; the repository owner/member must create it from the GitHub Codespaces UI, subject to account/org policy, availability and included usage.

To resume work, open the existing Codespace from **Code → Codespaces**. To change the machine size or rebuild the container, use the Codespace's configuration controls; avoid deleting the Codespace if its uncommitted workspace data is needed.

## Linux / macOS setup

1. Install JDK 17 (Temurin recommended).
2. Install Android SDK Command-line Tools.
3. Set `ANDROID_HOME` and `ANDROID_SDK_ROOT` to the SDK directory.
4. From the repository root, install and verify the required SDK packages:

   ```bash
   bash .github/scripts/install-android-sdk.sh
   bash .github/scripts/verify-android-environment.sh
   ```

5. Run the same gates used by CI:

   ```bash
   ./gradlew :core:domain:test :core:database:testDebugUnitTest :app:testDebugUnitTest --stacktrace --no-daemon
   ./gradlew :app:assembleDebug --stacktrace --no-daemon
   ./gradlew :app:connectedDebugAndroidTest --stacktrace --no-daemon
   ```

6. For instrumentation, create/start an API 34 x86_64 emulator and wait until `adb shell getprop sys.boot_completed` returns `1`.

## Windows setup

Install JDK 17, Android SDK Command-line Tools, and Git Bash. Set `ANDROID_HOME` and `ANDROID_SDK_ROOT` to the same SDK directory. Run the SDK installation and verification scripts from Git Bash, then run the Gradle Wrapper from PowerShell:

```powershell
.\gradlew.bat :core:domain:test :core:database:testDebugUnitTest :app:testDebugUnitTest --stacktrace --no-daemon
.\gradlew.bat :app:assembleDebug --stacktrace --no-daemon
.\gradlew.bat :app:connectedDebugAndroidTest --stacktrace --no-daemon
```

## CI execution

The Android CI workflow has two isolated jobs:

1. `unit-and-build`: installs the SDK packages, verifies JDK/Gradle/SDK, runs Domain and Android Debug-variant unit-test tasks, assembles the Debug APK, validates the checked-in Room schema v1 and v2, and uploads the schema plus APK. Schema files are committed inputs; CI does not push generated files.
2. `database-instrumentation`: installs and verifies the emulator toolchain, boots API 34 x86_64, runs app-targeted Room instrumentation tests, validates the generated JUnit XML, and uploads test reports and diagnostics. GitHub-hosted Ubuntu runners may not expose KVM; the emulator is explicitly configured to use TCG software CPU emulation through `ANDROID_I_WANT_MY_TCG=yes` when hardware acceleration is disabled.

The Room schema check requires both the checked-in v1 baseline and generated v2 schema. CI runs only Debug KSP tasks in a single variant path; do not use the aggregate `test` task here because it can schedule Debug and Release KSP schema writers concurrently against the same schema directory. It verifies that v2 declares `invoices.updatedAt` as `INTEGER NOT NULL DEFAULT 0`.

## Acceptance gates

- Environment verification passes before Gradle tasks.
- `:core:domain:test`, `:core:database:testDebugUnitTest`, and `:app:testDebugUnitTest` pass.
- `:app:assembleDebug` passes and the APK artifact is present.
- `:app:connectedDebugAndroidTest` passes on the API 34 emulator.
- Instrumentation XML must exist and show `tests > 0`, `failures=0`, and `errors=0`.
- Both Room schema v1 and v2 must be present; v2 must pass the schema validator.
- A failed gate blocks phase progression. Diagnose the actual failing step, fix it, and rerun; do not infer success from a compile-only result.

## Troubleshooting

- **SDK Manager missing:** install Android SDK Command-line Tools and confirm that an executable `sdkmanager` exists under `$ANDROID_HOME/cmdline-tools`.
- **License failure:** rerun `bash .github/scripts/install-android-sdk.sh` and inspect the SDK Manager output.
- **Wrong Java/Gradle:** use JDK 17 and `./gradlew`; the verification script enforces Gradle 8.13.
- **Emulator/ADB startup:** inspect the emulator-runner section of the failed job log first. The emulator action must successfully boot before the Room test script and its diagnostic trap can run; therefore a boot failure may not produce the test-results artifact. On hosted Ubuntu without KVM, keep `ANDROID_I_WANT_MY_TCG=yes` with `disable-linux-hw-accel: true` so current Emulator versions permit TCG software emulation. Once booted, inspect the `aq-sanadat-room-test-results` artifact for ADB state, logcat, test XML, and UTP logs.
- **Room schema mismatch:** inspect the KSP-generated `2.json`, run `python3 .github/scripts/verify-room-schema.py <v1.json> <v2.json>`, and do not edit the historical v1 schema.


## Latest verified CI baseline

Run [51119105447](https://github.com/alarmno/ERP/actions/runs/51119105447) completed successfully on 2026-12-22 for commit `a9111c39aa76de6e7f66ebc61b88404901ba27b0` on `rebuild/aqsmart-android-foundation`.

- Environment verifier: `ENVIRONMENT_VERIFIED java=17 gradle=8.13 android_api=34,35 build_tools=35.0.0 emulator=present adb=present`.
- Unit-test and Debug APK job: successful; `:app:assembleDebug` and Room schema v1→v2 validation passed.
- Emulator: API 34 x86_64 booted successfully; Room instrumentation reported `tests=7, failures=0, errors=0`.
- Artifacts: `aq-sanadat-debug-apk` (9,419,235 bytes), `aq-sanadat-room-schema-v2`, and `aq-sanadat-room-test-results` uploaded.
- KSP version in the current root build configuration is `2.1.21-2.0.2`.

This certifies the hosted CI build/test path for the current branch revision. It does not install Android Studio or the SDK on a developer's personal workstation, and it does not yet certify release signing, Play publishing, or complete end-to-end coverage of every application screen.
