# AQSMART Archive Reference & Initial Audit

**Status:** Baseline established; audit is static and not yet a release/security certification.  
**Reference archive:** `aqsmart-processed.zip`  
**SHA-256:** `beb6f9fe9e6263b44ba8ba7f556dcef63ca4ccfc090ffb4ffbb98ef8fad54181`  
**Extracted review path:** `/mnt/data/aqsmart-processed`  
**Implementation branch:** `rebuild/aqsmart-android-foundation`  
**Branch head reviewed:** `df08e7a1b72edfe78f290741f32a763ff2a70238`

## 1. Reference decision

The archive is the **functional and behavioral reference** for rebuilding AQSMART. Its workflows, screens, accounting rules, data fields, reports, import/export behavior, and backup/restore semantics must be inventoried and preserved unless a documented defect requires a deliberate correction.

The GitHub branch remains the implementation and CI history. Do not replace the branch wholesale with the archive or copy its application/database identifiers without a migration decision. Port capabilities into the current `com.aq.sanadat` architecture incrementally, with traceable parity tests.

## 2. Archive inventory

Static inventory of the extracted archive:

- 217 files in the extracted project tree.
- 167 Kotlin source/test files.
- 127 production Kotlin files.
- 40 test Kotlin files: 38 under `src/test`, 2 under `src/androidTest`.
- 38 Compose screen source files.
- 24 Room entities and 9 DAO source files.
- Room database version 8, with migration objects 1→2 through 7→8.
- Major functional areas include dashboard, invoices, quotations, customers/suppliers, products, warehouses/transfers, POS, cash boxes, expenses/cash flow, payroll, accounting compliance, reports, currencies, user management, security, trash, backup/restore, and Excel import/export.

## 3. Identity and architecture differences

| Concern | Archive reference | Current implementation branch |
|---|---|---|
| Android namespace | `com.example` | `com.aq.sanadat` |
| Application ID | `com.aistudio.smartaccountant.mkyztp` | `com.aq.sanadat` |
| Room database | `smart_accountant.db` | `aq_sanadat.db` |
| Room schema version | 8 | 2 |
| Architecture | Single `:app` module, broad ViewModel/repository | `:app` plus `:core:database` and `:core:domain` |
| Feature coverage | Full accounting application | Foundation slice; archive feature parity not yet established |

These are incompatible identities and schema histories. A Room v8 database must **not** be treated as equivalent to the current branch's Room v2 database. Before any data migration or package migration, define a canonical identity, explicit entity mapping, and tested upgrade/rollback strategy. Preserve existing user data.

## 4. Initial confirmed findings

### P1 — Backup import has no enforced input-size limit

- `RealBackupManager.restoreFullBackup()` calls `file.readBytes()` and decrypts/parses the entire input in memory.
- The README describes rejecting files larger than 1 GiB, but the inspected restore implementation does not enforce that limit before reading.
- A crafted or unexpectedly large backup can cause excessive memory use or process termination.
- Required correction: enforce a conservative configurable size limit before reading; validate the encrypted header and payload size; bound JSON parsing and collection counts; reject unsupported schema versions before any database mutation.

### P1 — Backup export is not a consistent database snapshot

- Export reads tables in multiple independent paged DAO calls before writing the backup.
- Those reads are not enclosed in one read transaction.
- Concurrent invoice, inventory, payment, or accounting changes can produce a backup whose related tables reflect different points in time.
- Required correction: collect the backup payload from one consistent Room transaction/snapshot and test concurrent-write behavior.

### P1 — Backup file write is not atomic

- `writeSnapshotToFile()` writes encrypted bytes directly to the destination with `File.writeBytes()`.
- An interruption or storage failure can leave a truncated file at the final backup name.
- Required correction: write to a temporary file in the same directory, flush/sync, verify the completed payload, then atomically rename; clean up temporary files on failure and preserve the previous valid backup.

### P1 — Backup schema version is inconsistent with the Room database version

- Archive Room database version is 8.
- `FullDatabaseBackupPayload.schemaVersion` defaults to 7.
- Restore currently deserializes the payload without validating its schema version.
- Required correction: define a separate, explicit backup-format version policy; validate supported versions and add compatibility tests for each supported legacy format. Do not assume the Room version and backup format version are interchangeable.

### P2 — Backup record count is incomplete

- `recordsCount` counts only customers, products, invoices, payments, expenses, journal entries, and employees.
- Other exported collections (for example transfers, cash boxes, warehouses, periods, payroll, trash, alerts, users, ledger postings, and audit logs) are omitted.
- Required correction: count every persisted collection consistently and test the reported total.

### P2 — Historical Room migration fixtures are incomplete in the archive

- The archive exports schema history but the checked-in `app/schemas` directory contains only `3.json`.
- The source database declares version 8 and migration paths through 7→8.
- Required correction: restore and commit the complete historical schema set, then run migration tests for every supported starting version, checking row counts, foreign keys, indexes, defaults, and decimal precision.

### P2 — Restore contains a duplicate delete operation

- `restorePayloadToDb()` calls `trashItemDao().clearAll()` twice in the same transaction.
- This is not currently evidence of data corruption, but it is a confirmed redundant operation that should be removed with restore tests retained.

## 5. Security controls observed (positive evidence, not certification)

- Manifest sets `android:allowBackup="false"`.
- FileProvider is non-exported and grants URI permissions.
- No hard-coded API keys or obvious plaintext credentials were found in the scanned source/config files.
- Backup encryption uses AES-256-GCM with PBKDF2-derived keys, a random salt, and a random IV.
- Local password hashes use PBKDF2 with random salts and constant-time digest comparison.
- PIN lockout is implemented with a bounded number of failed attempts.

Remaining security review must examine authorization at every sensitive ViewModel/repository operation, PIN/biometric threat model, local data-at-rest exposure, file-provider path scope, import parser limits, logging of personal/financial data, and release signing/secret handling. Static text search is not proof that the application is free of vulnerabilities.

## 6. CI evidence and current blocker

Workflow run [50891912749](https://github.com/alarmno/ERP/actions/runs/50891912749):

- Android SDK installation and environment verification passed.
- Unit tests and debug APK build passed in the build job.
- Room instrumentation ran 7 tests: 6 passed, 1 failed.
- The failing migration test could not find `com.aq.sanadat.database.SanadatDatabase/2.json` in the Android test assets.
- The schema-export job generated a schema commit but its push was rejected as non-fast-forward because the branch had moved.
- The uploaded artifact contains Room test reports/diagnostics; this run is **not an accepted CI pass**.

Required correction: commit schema fixtures before instrumentation starts; remove the workflow's concurrent auto-push race; make schema validation fail early with a clear message; then rerun the full workflow and verify test XML, APK, and schema artifacts.

## 7. Remediation sequence and acceptance gates

1. **Baseline parity:** map every archive screen, action, DAO/entity, and business workflow to its current branch destination. No feature is considered ported based only on a screen stub.
2. **Data contract:** reconcile identity, entities, relations, indexes, decimal representation, and Room migration history. Produce explicit archive-to-current mapping.
3. **P1 data safety:** fix backup input bounds, consistent snapshot export, atomic file writes, backup version validation, and full restore validation.
4. **Accounting correctness:** verify double-entry posting, idempotency, fiscal-period locks, inventory valuation, selected-warehouse balances, and rollback behavior.
5. **Authorization/security:** verify every sensitive operation is permission-gated below the UI layer; add negative tests for employee roles and local data exposure.
6. **Feature parity:** port each functional area in vertical slices with Compose → ViewModel → Repository → DAO tests.
7. **Release readiness:** require unit tests, migration tests, emulator instrumentation, static analysis, APK artifact, schema artifacts, and a documented clean CI run.

No phase is accepted until its stated tests pass and its artifacts are inspectable. Do not merge to `main` without explicit approval.
