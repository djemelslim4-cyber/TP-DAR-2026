@echo off
cd /d "%~dp0.."
if "%1"=="" (set HOST=localhost) else (set HOST=%1)
start "SmartRoom client" javaw -jar target\smartroom.jar client %HOST%
