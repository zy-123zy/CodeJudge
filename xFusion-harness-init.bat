@echo off
cd /d "%~dp0"
powershell -ExecutionPolicy Bypass -File "%~dp0xFusion-harness-init.ps1" %*
pause
