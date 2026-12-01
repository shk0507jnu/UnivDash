@echo off
cd /d "%~dp0"
java -jar dist\UnivDash.jar %*
if errorlevel 1 pause
