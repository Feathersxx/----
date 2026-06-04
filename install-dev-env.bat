@echo off
setlocal

set "SCRIPT_DIR=%~dp0"
set "PS_SCRIPT=%SCRIPT_DIR%scripts\bootstrap-dev-env.ps1"

if not exist "%PS_SCRIPT%" (
  echo [ERR] Missing script: %PS_SCRIPT%
  exit /b 1
)

powershell -NoProfile -ExecutionPolicy Bypass -File "%PS_SCRIPT%" -ProjectRoot "%SCRIPT_DIR%"
set "EXIT_CODE=%ERRORLEVEL%"

if not "%EXIT_CODE%"=="0" (
  echo.
  echo [ERR] Bootstrap failed with exit code %EXIT_CODE%.
  echo [ERR] Please read the message above, fix the network or permission issue, then rerun this file.
)

pause
exit /b %EXIT_CODE%
