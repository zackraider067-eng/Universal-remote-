#!/usr/bin/env python3
"""Build an offline Flipper-IRDB archive and TSV index.

Only files whose latest Git change is after the repository's stated CC0 cutoff
are included. This is a conservative provenance filter, not a legal guarantee.
"""
from __future__ import annotations

import argparse
import csv
from pathlib import Path
import subprocess
import zipfile

CC0_CUTOFF = "2319685"


def git(source: Path, *args: str) -> str:
    return subprocess.check_output(
        ["git", "-C", str(source), *args], text=True, stderr=subprocess.DEVNULL
    ).strip()


def clean(value: str) -> str:
    return " ".join(value.replace("\t", " ").replace("\r", " ").replace("\n", " ").split())


def describe(relative: Path) -> tuple[str, str, str]:
    parts = relative.parts
    if parts and parts[0].lower() == "_converted_":
        source = parts[1].lower() if len(parts) > 1 else ""
        if source == "csv" and len(parts) >= 6:
            # CSV imports are grouped by initial, brand, device category, then model.
            category, brand = parts[-2], parts[-3]
            model_parts = (*parts[4:-2], relative.stem)
        elif source == "other" and len(parts) >= 5:
            # Some converted entries add a device category before the brand.
            category, brand = parts[-3], parts[-2]
            model_parts = (*parts[4:-1], relative.stem)
        elif source == "other" and len(parts) == 4:
            category, brand = "other", parts[-2]
            model_parts = (relative.stem,)
        elif source == "ir_plus" and len(parts) >= 4:
            category, brand = "other", parts[-2]
            model_parts = (*parts[3:-1], relative.stem)
        else:
            category, brand, model_parts = "other", "Generic", (relative.stem,)
    else:
        category = parts[0] if len(parts) >= 2 else "Miscellaneous"
        brand = parts[1] if len(parts) >= 3 else (
            relative.stem.split("_", 1)[0] if "_" in relative.stem else category
        )
        model_parts = (*parts[2:-1], relative.stem) if len(parts) >= 4 else (relative.stem,)
    model = " ".join(model_parts)
    return clean(category), clean(brand.replace("_", " ")), clean(model.replace("_", " "))


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", required=True, type=Path, help="Full clone of Flipper-IRDB")
    parser.add_argument("--output", required=True, type=Path, help="Destination ir_catalog assets directory")
    args = parser.parse_args()

    source = args.source.resolve()
    output = args.output.resolve()
    if not (source / ".git").is_dir():
        raise SystemExit("Source must be a full Git clone; history is required for the CC0 cutoff filter.")

    try:
        cutoff = git(source, "rev-parse", "--verify", f"{CC0_CUTOFF}^{{commit}}")
        head = git(source, "rev-parse", "HEAD")
        git(source, "merge-base", "--is-ancestor", cutoff, head)
    except subprocess.CalledProcessError as error:
        raise SystemExit("Could not verify upstream CC0 cutoff commit; refusing to bundle unverified files.") from error

    candidates = sorted(path for path in source.rglob("*.ir") if path.is_file() and ".git" not in path.parts)
    # A single history query replaces one or two Git subprocesses per file.
    # Any current file touched in cutoff..HEAD has a latest change after the cutoff.
    changed_paths = set(filter(None, git(
        source, "log", "--format=", "--name-only", f"{cutoff}..{head}", "--", "*.ir"
    ).splitlines()))
    eligible: list[Path] = []
    excluded = 0
    for file_path in candidates:
        relative = file_path.relative_to(source).as_posix()
        if relative in changed_paths:
            eligible.append(file_path)
        else:
            excluded += 1

    if not eligible:
        raise SystemExit("No .ir files passed the CC0 provenance filter; refusing to generate an empty catalog.")

    output.mkdir(parents=True, exist_ok=True)
    archive_path = output / "catalog.zip"
    index_path = output / "catalog.tsv"
    rows: list[tuple[str, str, str, str]] = []

    with zipfile.ZipFile(archive_path, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        for file_path in eligible:
            relative = file_path.relative_to(source)
            archive_name = relative.as_posix()
            category, brand, model = describe(relative)
            archive.write(file_path, archive_name)
            rows.append((archive_name, category, brand, model))

    with index_path.open("w", encoding="utf-8", newline="") as index_file:
        writer = csv.writer(index_file, delimiter="\t", lineterminator="\n")
        writer.writerow(("path", "category_directory", "brand", "model"))
        writer.writerows(rows)

    print(f"Eligible catalog files: {len(rows)}")
    print(f"Excluded before/without verified CC0 cutoff: {excluded}")
    print(f"Archive: {archive_path} ({archive_path.stat().st_size} bytes)")
    print(f"Index: {index_path} ({index_path.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
