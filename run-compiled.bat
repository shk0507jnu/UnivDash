@echo off
cd /d "%~dp0"
java -cp "bin;lib/*" univdash.Main %*
if errorlevel 1 pause
