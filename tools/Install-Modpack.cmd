@echo off
setlocal
pushd "%~dp0"
rem Execution policy applies only to this installer process; no machine policy is changed.
powershell.exe -NoProfile -STA -ExecutionPolicy Bypass -File "%~dp0Install-Modpack.ps1" %*
set "PACK_EXIT=%ERRORLEVEL%"
if not "%PACK_EXIT%"=="0" echo Installation failed. Please keep the error message above.
pause
popd
exit /b %PACK_EXIT%
