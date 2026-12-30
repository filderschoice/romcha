@echo off
rem Batch file that builds the signed Romcha release APK (BL-063).
rem The work is done by release-build.ps1 (PowerShell). See docs/RELEASE.md.
rem pwsh (PowerShell 7) is preferred when available, because Windows PowerShell 5.1
rem can have trouble with the Japanese text in the script.
rem Example: scripts\release-build.bat
rem Example: scripts\release-build.bat -VersionName 1.0.1
rem Example: scripts\release-build.bat -SkipChecks -AllowUnsigned
rem Output is UTF-8 so Japanese text is not garbled in UTF-8 hosts (Claude Code, VS Code, Windows Terminal).
rem Lines after chcp must stay ASCII (cmd re-reads this file under the new code page).
for /f "tokens=2 delims=:" %%a in ('chcp') do set "OLDCP=%%a"
set "OLDCP=%OLDCP: =%"
chcp 65001 >nul
where pwsh >nul 2>nul
if %errorlevel%==0 (
    pwsh -NoProfile -ExecutionPolicy Bypass -File "%~dp0release-build.ps1" %*
) else (
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0release-build.ps1" %*
)
set "RC=%errorlevel%"
if defined OLDCP chcp %OLDCP% >nul
exit /b %RC%
