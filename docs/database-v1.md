# AQ Sanadat — database design v1

## Identity and lifecycle

- Android `namespace` and `applicationId`: `com.aq.sanadat`.
- Room database: `aq_sanadat.db`, schema version `1`.
- This is a clean database for the rebuilt application. It does not open, overwrite, or silently migrate `smart_accountant.db` from the legacy app.
- The old application used a different application ID. Android therefore keeps its private app data separate. The legacy installation and its files are not deleted by installing this application.
- Demo users are not imported. A future first-run bootstrap must create a company owner using a secure password-hashing flow; no plaintext password is persisted.
- Destructive Room migrations are prohibited. Every future schema change must ship an explicit migration and a migration test.

## Tables and ownership

| Area | Tables | Purpose |
|---|---|---|
| Tenant and access | `companies`, `roles`, `app_users`, `role_permissions` | Company ownership, users, roles and permission grants |
| Parties | `parties` | Customers, suppliers and combined parties with typed classification |
| General ledger | `accounts`, `fiscal_periods`, `journal_entries`, `journal_lines` | Hierarchical chart, periods, journal headers and normalized debit/credit lines |
| Currency | `currencies`, `exchange_rates` | Currency metadata and dated exchange rates |
| Inventory | `warehouses`, `products`, `product_units`, `inventory_balances`, `inventory_movements` | Per-warehouse balances and immutable movement history |
| Sales and purchasing | `invoices`, `invoice_lines`, `payments`, `tax_codes`, `document_sequences` | Typed documents, normalized lines, settlement, taxes and numbering |
| Treasury | `cash_accounts` | Cash/bank accounts linked to GL accounts |
| Governance | `audit_events`, `app_settings`, `backup_records` | Audit trail, settings and backup metadata |

All monetary and quantity values are stored as canonical decimal strings, not binary floating-point values. Arithmetic and validation use `BigDecimal` in the domain layer.

## Invariants implemented in the foundation

1. A journal entry starts as `DRAFT` and can transition to `POSTED` only after its lines are validated in one Room transaction.
2. Every journal line must have exactly one positive side (debit or credit); total debits must equal total credits exactly.
3. SQLite triggers prevent updating or deleting a posted journal header and inserting, updating or deleting its posted lines. Corrections must use a separate reversal entry.
4. Invoice headers and lines are inserted atomically. An invoice must start as a draft and have at least one line.
5. Inventory issue validation reads the `(productId, warehouseId)` balance. It never checks a sum across warehouses.
6. Inventory movements and posted journal entries are the source records; balances are derived/materialized projections that must be updated in the same transaction as their movement.
7. Foreign keys use restrictive deletes for financial master data and cascade only for owned draft detail rows or permission rows.

## Remaining work before production use

- Complete account-tree validation, period-lock enforcement, currency/base-currency posting and FX gain/loss workflows.
- Add atomic document-posting orchestration joining invoice, inventory, receivable/payable, cash and journal records.
- Add idempotency keys, reversal linkage and immutable audit hash-chain verification.
- Add explicit backup encryption/key lifecycle and restore verification.
- Add schema export review and migration tests for every subsequent version.
- Add repository APIs for each feature and test complete business scenarios, not only table/DAO behavior.
