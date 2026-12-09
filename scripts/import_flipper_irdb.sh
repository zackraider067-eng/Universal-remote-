#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK="${RUNNER_TEMP:-/tmp}/flipper-irdb-source"
DEST="$ROOT/app/src/main/assets/ir_catalog"

rm -rf "$WORK" "$DEST"
mkdir -p "$DEST"

git clone --depth 1 --branch main https://github.com/Lucaslhm/Flipper-IRDB.git "$WORK"

python3 - "$WORK" "$DEST" <<'PY'
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import sys

source = Path(sys.argv[1])
destination = Path(sys.argv[2])
index = destination / "catalog.tsv"
archive_path = destination / "catalog.zip"
count = 0
total_bytes = 0
categories = set()

with index.open("w", encoding="utf-8", newline="\n") as output, \
     ZipFile(archive_path, "w", compression=ZIP_DEFLATED, compresslevel=6) as archive:
    output.write("path\tcategory\tbrand\tmodel\n")
    for item in sorted(source.rglob("*.ir")):
        if ".git" in item.parts:
            continue
        relative = item.relative_to(source).as_posix()
        parts = relative.split("/")
        if len(parts) < 2:
            continue
        if parts[0] == "_Converted_" and len(parts) >= 5:
            if parts[1] == "CSV" and len(parts) >= 6:
                category = parts[4]
                brand = parts[3]
                model = f"{parts[4]}_{item.stem}"
            elif parts[1] == "Pronto":
                category = "other"
                brand = parts[3]
                model = item.stem
            else:
                category = "other"
                brand = parts[1]
                model = item.stem
        else:
            category = parts[0]
            brand = parts[1] if len(parts) > 2 else "Generic"
            model = item.stem
        archive.write(item, arcname=relative)
        output.write(f"{relative}\t{category}\t{brand}\t{model}\n")
        categories.add(category)
        count += 1
        total_bytes += item.stat().st_size

license_file = source / "LICENSE"
if license_file.exists():
    (destination / "UPSTREAM_LICENSE.txt").write_text(
        license_file.read_text(encoding="utf-8"), encoding="utf-8"
    )

(destination / "SOURCE.txt").write_text(
    "Bundled offline IR signals from Lucaslhm/Flipper-IRDB, branch main.\n"
    "Upstream license: CC0-1.0. See UPSTREAM_LICENSE.txt.\n"
    "The upstream dataset changes over time; this catalog is a build-time snapshot.\n",
    encoding="utf-8"
)
print(f"Bundled {count} IR files across {len(categories)} categories ({total_bytes} source bytes) into {archive_path}")
if count == 0:
    raise SystemExit("No .ir files were found; refusing to build an empty catalog.")
PY
