@echo off
title STO - Start Services
color 0B
setlocal
cd /d "%~dp0"

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0start-all.ps1" %*
if errorlevel 1 (
    echo.
    echo [X] 启动失败，请查看上方红色报错。
    echo.
    pause
)

endlocal
