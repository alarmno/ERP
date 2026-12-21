# سندات — AQ Sanadat

Rebuilt Android accounting foundation using the approved technical identity `com.aq.sanadat`.

## Architecture

- `:app` — Jetpack Compose Android application shell.
- `:core:domain` — exact-decimal money and accounting invariants, independent of Android.
- `:core:database` — Room schema, DAOs, migrations, transaction boundaries and SQLite invariants.

The design is a modular monolith. Feature modules and repositories will be added after the database and domain contracts are validated.

## Database policy

The new app uses `aq_sanadat.db` (Room schema version 2) and does not import the legacy `smart_accountant.db`. Demo user accounts are intentionally not migrated. The old app's private data remains isolated under its old application ID; this rebuild does not delete it. See [database-v1.md](docs/database-v1.md) for the original schema baseline and [DEVELOPMENT.md](docs/DEVELOPMENT.md) for the current environment and migration workflow.

## Build and test

Requires JDK 17, Android SDK Platforms 34 and 35, and Android Build Tools 35.0.0. Use the checked-in Gradle Wrapper (8.13); do not use a global Gradle installation.

```bash
bash .github/scripts/install-android-sdk.sh
bash .github/scripts/verify-android-environment.sh
./gradlew :core:domain:test :core:database:testDebugUnitTest :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:connectedDebugAndroidTest
```

The instrumentation suite uses an API 34 x86_64 emulator. A successful compile alone does not certify accounting correctness; see [DEVELOPMENT.md](docs/DEVELOPMENT.md) for the complete acceptance gates.
