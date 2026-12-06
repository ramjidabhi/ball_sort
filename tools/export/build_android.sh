#!/usr/bin/env bash
set -euo pipefail

GODOT_BIN="${GODOT_BIN:-godot}"
PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
mkdir -p "${PROJECT_DIR}/builds"

echo "1/3 Running unit & integration tests..."
"${GODOT_BIN}" --headless --path "${PROJECT_DIR}" res://tests/test_runner.tscn

echo "2/3 Validating all 1,000 levels..."
"${GODOT_BIN}" --headless --path "${PROJECT_DIR}" --script res://tools/level_validator/validate_levels.gd

echo "3/3 Exporting Android Debug APK..."
"${GODOT_BIN}" --headless --path "${PROJECT_DIR}" --export-debug "Android Debug APK" "${PROJECT_DIR}/builds/color_flow_debug.apk"
echo "Done: ${PROJECT_DIR}/builds/color_flow_debug.apk"
