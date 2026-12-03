@echo off
setlocal
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
    echo Java not found. Install JDK 21 and add it to PATH.
    pause
    exit /b 1
)
call gradlew.bat clean build --console=plain %*
if errorlevel 1 (
    echo Build failed. See the error above; no new JAR was produced.
    pause
    exit /b 1
)
echo.
echo Installable mod JAR: %CD%\build\distribution\
explorer "%CD%\build\distribution"
