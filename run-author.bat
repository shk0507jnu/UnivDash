@echo off
cd /d "%~dp0"
java -jar dist\UnivDash.jar --data data\author.xml %*
if errorlevel 1 pause
