@echo off
chcp 65001 >nul
title STO - Stop Services
color 0B
setlocal
cd /d "%~dp0"

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0stop-ports.ps1" %*

endlocal
