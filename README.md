# سندات — AQ Sanadat

Rebuilt Android accounting foundation using the approved technical identity `com.aq.sanadat`.

## Architecture

- `:app` — Jetpack Compose Android application shell.
- `:core:domain` — exact-decimal money and accounting invariants, independent of Android.
- `:core:database` — Room schema, DAOs, transaction boundaries and SQLite invariants.

The design is a modular monolith. Feature modules and repositories will be added after the database and domain contracts are validated.

## Database policy

The new app uses `aq_sanadat.db` (Room v1) and does not import the legacy `smart_accountant.db`. Demo user accounts are intentionally not migrated. The old app's private data remains isolated under its old application ID; this rebuild does not delete it. See [database-v1.md](docs/database-v1.md).

## Build

Requires JDK 17 and Android SDK Platform 35. CI installs Gradle 8.13.

```bash
```

The emulator instrumentation task requires an Android emulator/API 35 environment. A successful compile alone does not certify accounting correctness.
