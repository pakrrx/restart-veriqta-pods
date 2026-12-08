#!/usr/bin/env bash
# Rebuild parking.war from index.html (the WAR is a zip containing index.html).
set -euo pipefail
cd "$(dirname "$0")"
python3 - <<'PY'
import zipfile
with open('index.html', 'rb') as f:
    src = f.read()
with zipfile.ZipFile('parking.war', 'w', zipfile.ZIP_DEFLATED) as z:
    zi = zipfile.ZipInfo('index.html', date_time=(2026, 11, 24, 15, 32, 0))
    zi.compress_type = zipfile.ZIP_DEFLATED
    z.writestr(zi, src)
PY
echo "built parking.war ($(stat -c%s parking.war) bytes)"
