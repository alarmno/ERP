# Android development environment

## Pinned toolchain

| Component | Required version |
|---|---|
| JDK | 17 (Temurin recommended) |
| Gradle | 8.13 via the checked-in Gradle Wrapper |
| Android compile SDK | API 35 |
| Android platform for instrumentation | API 34 |
| Android Build Tools | 35.0.0 |
| Emulator | API 34, x86_64 (CI profile: Pixel 2) |

Use the repository wrapper as the source of truth; do not build with a different globally installed Gradle version.

## Linux / macOS setup

1. Install JDK 17 and Android command-line tools.
2. Set `ANDROID_HOME` to the SDK directory (and optionally `ANDROID_SDK_ROOT` to the same path).
3. Install and verify the pinned SDK/toolchain:

   ```bash
   bash .github/scripts/install-android-sdk.sh
   bash .github/scripts/verify-android-environment.sh
   ```

4. Run the CI build gates:

   ```bash
   ./gradlew :core:domain:test
   ./gradlew :app:assembleDebug
   ```

5. Start an API 34 emulator, wait for Android boot completion, then run:

   ```bash
   ./gradlew :app:connectedDebugAndroidTest
   ```

## Windows setup

Install JDK 17, Android command-line tools, and Git Bash. Set `ANDROID_HOME` to the SDK directory. Run the two `.github/scripts/*.sh` setup scripts from Git Bash, then use PowerShell:

```powershell
.\gradlew.bat :core:domain:test
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

## Acceptance gates

- Environment verification must pass before Gradle tasks.
- Domain tests and debug APK assembly must both pass.
- Room instrumentation is accepted only with valid JUnit XML showing `tests > 0`, `failures=0`, and `errors=0`.
- A failed gate blocks phase progression. Fix the cause and rerun the affected gate; never infer success from compilation alone.
