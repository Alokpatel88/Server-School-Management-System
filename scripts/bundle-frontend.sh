#!/usr/bin/env bash
set -euo pipefail

FRONTEND_DIST_PATH="${1:?Usage: ./scripts/bundle-frontend.sh <path-to-angular-dist-browser>}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
TARGET_DIR="${SCRIPT_DIR}/../src/main/resources/static"

if [ ! -d "$FRONTEND_DIST_PATH" ]; then
  echo "Error: Frontend dist path not found: $FRONTEND_DIST_PATH"
  exit 1
fi

find "$TARGET_DIR" -mindepth 1 ! -name '.gitkeep' -exec rm -rf {} +
cp -R "${FRONTEND_DIST_PATH}/." "$TARGET_DIR/"
echo "Done! Frontend bundled into src/main/resources/static/."
