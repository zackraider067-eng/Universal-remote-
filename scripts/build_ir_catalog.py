#!/usr/bin/env python3
"""Build the compressed offline Flipper-IRDB catalog and its TSV search index."""
from __future__ import annotations

import argparse
import csv
from pathlib import Path
import zipfile


def clean(value: str) -> str:
    return " ".join(value.replace("\t", " ").replace("\r", " ").replace("\n", " ").split())


def describe(relative: Path) -> tuple[str, str, str]:
    parts = relative.parts
    category = parts[0] if len(parts) >= 2 else "Miscellaneous"
    if len(parts) >= 3:
        brand = parts[1]
    else:
        stem = relative.stem
        brand = stem.split("_", 1)[0] if "_" in stem else category
    model = relative.stem
    return clean(category), clean(brand.replace("_", " ")), clean(model.replace("_", " "))


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", required=True, type=Path, help="Path to cloned Flipper-IRDB repository")
    parser.add_argument("--output", required=True, type=Path, help="Destination ir_catalog assets directory")
    args = parser.parse_args()

    source = args.source.resolve()
    output = args.output.resolve()
    if not source.is_dir():
        raise SystemExit(f"Source directory does not exist: {source}")

    files = sorted(path for path in source.rglob("*.ir") if path.is_file())
    if not files:
        raise SystemExit("No .ir files found; refusing to generate an empty catalog.")

    output.mkdir(parents=True, exist_ok=True)
    archive_path = output / "catalog.zip"
    index_path = output / "catalog.tsv"
    rows: list[tuple[str, str, str, str]] = []

    with zipfile.ZipFile(archive_path, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        for file_path in files:
            relative = file_path.relative_to(source)
            archive_name = relative.as_posix()
            category, brand, model = describe(relative)
            archive.write(file_path, archive_name)
            rows.append((archive_name, category, brand, model))

    with index_path.open("w", encoding="utf-8", newline="") as index_file:
        writer = csv.writer(index_file, delimiter="\t", lineterminator="\n")
        writer.writerow(("path", "category_directory", "brand", "model"))
        writer.writerows(rows)

    print(f"Catalog files: {len(rows)}")
    print(f"Archive: {archive_path} ({archive_path.stat().st_size} bytes)")
    print(f"Index: {index_path} ({index_path.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
