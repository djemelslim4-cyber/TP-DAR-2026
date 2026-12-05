@echo off
rem Lance un client SmartRoom a partir des classes compilees par IntelliJ (sans jar).
setlocal enabledelayedexpansion
set "R=%USERPROFILE%\.m2\repository"
set "CP=%~dp0..\target\classes"
for %%D in (org\apache\activemq\activemq-client org\apache\geronimo\specs\geronimo-jms_1.1_spec org\apache\geronimo\specs\geronimo-j2ee-management_1.1_spec org\fusesource\hawtbuf\hawtbuf org\slf4j\slf4j-api org\slf4j\slf4j-simple) do call :add "%R%\%%D"
set "JAVA=javaw"
for /d %%J in ("%USERPROFILE%\.jdks\*") do if exist "%%J\bin\javaw.exe" set "JAVA=%%J\bin\javaw.exe"
start "SmartRoom client" "!JAVA!" -cp "!CP!" com.fss.smartroom.client.ClientMain %1
goto :eof

:add
for /r %1 %%J in (*.jar) do set "CP=!CP!;%%J"
goto :eof
