@echo off
cd /d "%~dp0"
java -cp dist\UnivDash.jar univdash.ShareServer %*
if errorlevel 1 pause
