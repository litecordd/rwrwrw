#!/bin/sh
set -eu
cd -- "$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
command -v python3 >/dev/null 2>&1 || { echo "Install Python 3.10+ for your Linux distribution." >&2; exit 1; }
exec python3 -X utf8 ./tools/reallyworld.py start
