@echo off
cd /d "%~dp0.."
call "%~dp0env.bat"
if not exist target\smartroom.jar call "%~dp0build.bat"
title Serveur SmartRoom
"%JAVA_HOME%\bin\java.exe" -jar target\smartroom.jar server %*
pause
