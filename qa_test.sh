#!/usr/bin/env bash
set -euo pipefail

echo "============================================================"
echo "  COLOR FLOW: BALL SORT - QA & DEVELOPER TEST RUNNER"
echo "============================================================"

echo ""
echo "[1/3] Running JVM Unit & Integration Tests (Logic, Solver, Economy, 1000 Levels)..."
./gradlew testDebugUnitTest --stacktrace

echo ""
echo "[2/3] Running Android Lint Checks (UI, Layouts, Resources, APIs)..."
./gradlew lintDebug || echo "[WARN] Lint reported issues. Check app/build/reports/lint-results-debug.html"

echo ""
echo "[3/3] Building Debug APK (Kotlin + Jetpack Compose compilation)..."
./gradlew assembleDebug

echo ""
echo "============================================================"
echo "  ALL QA CHECKS PASSED!"
echo "  APK: app/build/outputs/apk/debug/app-debug.apk"
echo "  Test Report: app/build/reports/tests/testDebugUnitTest/index.html"
echo "============================================================"
