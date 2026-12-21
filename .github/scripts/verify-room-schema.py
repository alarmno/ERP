#!/usr/bin/env python3
"""Validate the checked-in Room v1 baseline and generated v2 schema."""
from __future__ import annotations

import json
import sys
from pathlib import Path


def read_schema(path: str, expected_version: int) -> dict:
    source = Path(path)
    if not source.is_file() or source.stat().st_size == 0:
        raise SystemExit(f"ERROR: missing or empty Room schema: {source}")
    try:
        payload = json.loads(source.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise SystemExit(f"ERROR: cannot parse Room schema {source}: {exc}") from exc

    database = payload.get("database", {})
    version = database.get("version")
    if version != expected_version:
        raise SystemExit(
            f"ERROR: {source} declares Room version {version}; expected {expected_version}"
        )
    return database


def main() -> None:
    if len(sys.argv) != 3:
        raise SystemExit("Usage: verify-room-schema.py <v1.json> <v2.json>")

    v1 = read_schema(sys.argv[1], 1)
    v2 = read_schema(sys.argv[2], 2)

    invoice_table = next(
        (item for item in v2.get("entities", []) if item.get("tableName") == "invoices"),
        None,
    )
    if invoice_table is None:
        raise SystemExit("ERROR: invoices table is absent from Room schema v2")

    updated_at = next(
        (item for item in invoice_table.get("fields", []) if item.get("columnName") == "updatedAt"),
        None,
    )
    if updated_at is None:
        raise SystemExit("ERROR: invoices.updatedAt is absent from Room schema v2")
    if updated_at.get("affinity") != "INTEGER" or updated_at.get("notNull") is not True:
        raise SystemExit("ERROR: invoices.updatedAt must be a non-null INTEGER")
    if updated_at.get("defaultValue") != "0":
        raise SystemExit(
            "ERROR: invoices.updatedAt default must be '0'; "
            f"found {updated_at.get('defaultValue')!r}"
        )

    print(
        "ROOM_SCHEMA_VERIFIED "
        f"baseline=v{v1['version']} target=v{v2['version']} "
        "invoices.updatedAt=INTEGER NOT NULL DEFAULT 0"
    )


if __name__ == "__main__":
    main()
