@echo off
chcp 65001 >nul
title STO - Start Services
color 0B
setlocal
cd /d "%~dp0"

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0start-all.ps1" %*

endlocal
