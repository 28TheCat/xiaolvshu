@echo off
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0启动开发环境.ps1"
if errorlevel 1 (
    echo.
    echo 启动失败，请检查 Docker Desktop 是否已运行。
    pause
    exit /b 1
)
echo.
echo 启动完成。按任意键关闭窗口。
pause >nul
