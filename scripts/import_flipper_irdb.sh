#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK="${RUNNER_TEMP:-/tmp}/flipper-irdb-source"
DEST="$ROOT/app/src/main/assets/ir_catalog"

rm -rf "$WORK" "$DEST"
mkdir -p "$DEST"

# Keep full history: the catalog builder verifies the upstream CC0 cutoff commit.
git clone --branch main https://github.com/Lucaslhm/Flipper-IRDB.git "$WORK"

python3 "$ROOT/scripts/build_ir_catalog.py" --source "$WORK" --output "$DEST"

if [[ -f "$WORK/LICENSE" ]]; then
  cp "$WORK/LICENSE" "$DEST/UPSTREAM_LICENSE.txt"
fi

cat > "$DEST/SOURCE.txt" <<'EOF'
Bundled offline IR signals from Lucaslhm/Flipper-IRDB, branch main.
Only files passing the repository's CC0 provenance cutoff check are included.
Upstream license: CC0-1.0. See UPSTREAM_LICENSE.txt.
The upstream dataset changes over time; this catalog is a build-time snapshot.
EOF
