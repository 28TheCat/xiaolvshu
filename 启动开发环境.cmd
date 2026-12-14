@echo off
chcp 65001 >nul
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dpn0.ps1" %*
set "result=%errorlevel%"
if not "%result%"=="0" echo 操作失败，请查看上方提示和 logs\dev 日志。
if "%~1"=="" pause
exit /b %result%
