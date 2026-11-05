@echo off
cd /d "%~dp0"
java -jar dist\UnivDash-0.4.3-beta.jar %*
if errorlevel 1 pause
