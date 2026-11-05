@echo off
cd /d "%~dp0"
java -cp dist\UnivDash-0.4.3-beta.jar univdash.ShareServer %*
if errorlevel 1 pause
