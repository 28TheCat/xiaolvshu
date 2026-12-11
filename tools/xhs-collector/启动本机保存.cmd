@echo off
cd /d "%~dp0"
py -3 save_to_plugin.py
if errorlevel 1 pause
