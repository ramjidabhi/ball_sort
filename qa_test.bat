@echo off
setlocal enabledelayedexpansion
echo ============================================================
echo   COLOR FLOW: BALL SORT - QA ^& DEVELOPER TEST RUNNER
echo ============================================================

echo.
echo [1/3] Running JVM Unit ^& Integration Tests (Logic, Solver, Economy, 1000 Levels)...
call gradlew.bat testDebugUnitTest --stacktrace
if errorlevel 1 (
    echo [FAIL] Unit tests failed!
    exit /b 1
)

echo.
echo [2/3] Running Android Lint Checks (UI, Layouts, Resources, APIs)...
call gradlew.bat lintDebug
if errorlevel 1 (
    echo [WARN] Lint reported issues. Check app\build\reports\lint-results-debug.html
)

echo.
echo [3/3] Building Debug APK (Kotlin + Jetpack Compose compilation)...
call gradlew.bat assembleDebug
if errorlevel 1 (
    echo [FAIL] Debug APK build failed!
    exit /b 1
)

echo.
echo ============================================================
echo   ALL QA CHECKS PASSED!
echo   APK: app\build\outputs\apk\debug\app-debug.apk
echo   Test Report: app\build\reports\tests\testDebugUnitTest\index.html
echo ============================================================
endlocal
