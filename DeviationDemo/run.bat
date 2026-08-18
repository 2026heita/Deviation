@echo off
REM === Deviation Demo - Compile & Run Script ===
REM Builds the whole src/main/java from a clean checkout and starts deviation.Main.
REM Requires: Java 11+ and JavaFX SDK at ..\javafx-sdk-17.0.6\lib (relative to this script).

REM Make paths resolve relative to this script's own location, regardless of cwd.
cd /d "%~dp0"

REM JFX_PATH is resolved relative to this script's own location, so the
REM project can be cloned/moved anywhere without hardcoding a local drive.
set "JFX_PATH=%~dp0..\javafx-sdk-17.0.6\lib"

if not exist "%JFX_PATH%\javafx.controls.jar" (
    echo JavaFX SDK not found at %JFX_PATH%
    echo Download from https://gluonhq.com/products/javafx/
    pause
    exit /b 1
)

if not exist "target\classes" mkdir "target\classes"

echo Collecting source files...
dir /s /b "src\main\java\*.java" > "target\_sources.txt"

echo Compiling all sources...
javac --module-path "%JFX_PATH%" --add-modules javafx.controls -encoding UTF-8 -d "target\classes" @"target\_sources.txt"

if %ERRORLEVEL% NEQ 0 (
    echo Compilation failed.
    pause
    exit /b 1
)

echo Starting Deviation Demo...
java --module-path "%JFX_PATH%" --add-modules javafx.controls -cp "target\classes" deviation.Main
pause