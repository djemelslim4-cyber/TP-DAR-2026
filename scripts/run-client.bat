@echo off
cd /d "%~dp0.."
call "%~dp0env.bat"
if "%1"=="" (set HOST=localhost) else (set HOST=%1)
start "SmartRoom client" "%JAVA_HOME%\bin\javaw.exe" -jar target\smartroom.jar client %HOST%
