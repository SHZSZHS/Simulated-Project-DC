@echo off
setlocal
pushd "%~dp0" || exit /b 1
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0gradle\build-bundle.ps1" %*
set "result=%errorlevel%"
popd
exit /b %result%
