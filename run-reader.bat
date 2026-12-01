@echo off
cd /d "%~dp0"
java -jar dist\UnivDash.jar --data data\reader.xml %*
if errorlevel 1 pause
