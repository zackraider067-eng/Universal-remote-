#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK="${RUNNER_TEMP:-/tmp}/flipper-irdb-source"
DEST="$ROOT/app/src/main/assets/ir_catalog"

rm -rf "$WORK" "$DEST"
mkdir -p "$DEST"

git clone --depth 1 --filter=blob:none --sparse --branch dev \
  https://github.com/flipperdevices/IRDB.git "$WORK"
git -C "$WORK" sparse-checkout set database/categories

python3 - "$WORK" "$DEST" <<'PY'
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import sys

source = Path(sys.argv[1])
destination = Path(sys.argv[2])
catalog = source / "database" / "categories"
index = destination / "catalog.tsv"
archive_path = destination / "catalog.zip"
count = 0
total_bytes = 0

with index.open("w", encoding="utf-8", newline="\n") as output, \
     ZipFile(archive_path, "w", compression=ZIP_DEFLATED, compresslevel=9) as archive:
    output.write("path\tcategory\tbrand\tmodel\n")
    for item in sorted(catalog.rglob("*.ir")):
        relative = item.relative_to(source).as_posix()
        parts = relative.split("/")
        if len(parts) != 6:
            continue
        category, brand, model = parts[2], parts[3], parts[4]
        archive.write(item, arcname=relative)
        output.write(f"{relative}\t{category}\t{brand}\t{model}\n")
        count += 1
        total_bytes += item.stat().st_size

license_file = source / "LICENSE"
if license_file.exists():
    (destination / "UPSTREAM_LICENSE.txt").write_text(
        license_file.read_text(encoding="utf-8"), encoding="utf-8"
    )

(destination / "SOURCE.txt").write_text(
    "Bundled offline IR signals from flipperdevices/IRDB, branch dev.\n"
    "Upstream license: MIT. See UPSTREAM_LICENSE.txt.\n"
    "The upstream dataset changes over time; this catalog is a build-time snapshot.\n",
    encoding="utf-8"
)
print(f"Bundled {count} IR files ({total_bytes} source bytes) into {archive_path}")
if count == 0:
    raise SystemExit("No .ir files were found; refusing to build an empty catalog.")
PY
