@echo off
cd /d "%~dp0.."
if not exist target\smartroom.jar (
  echo Compilation du projet...
  call mvn -q clean package
)
java -jar target\smartroom.jar server %1
pause
