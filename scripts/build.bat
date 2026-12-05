@echo off
cd /d "%~dp0.."
call "%~dp0env.bat"
echo Compilation de SmartRoom (Maven)...
call "%MVN%" -B clean package > build.log 2>&1
if errorlevel 1 (
  echo ECHEC de la compilation : voir build.log
  echo BUILD-ECHEC>> build.log
  pause
  exit /b 1
)
echo BUILD-OK>> build.log
echo OK : target\smartroom.jar
timeout /t 3 >nul
