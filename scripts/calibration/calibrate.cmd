@echo off
rem Runs calibrate.ps1 (the calibration of ADR 0107) whatever the PowerShell execution policy; see README.md.
rem With no options it runs every step with the defaults; started from Explorer, the window stays open at the end.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0calibrate.ps1" %*
set status=%ERRORLEVEL%
echo %cmdcmdline% | find /i "%~0" >nul && pause
exit /b %status%
