@echo off
rem Detection du JDK (dossier .jdks d'IntelliJ) et du Maven integre a IntelliJ.
if not defined JAVA_HOME for /d %%J in ("%USERPROFILE%\.jdks\temurin-1.8*") do set "JAVA_HOME=%%J"
if not defined JAVA_HOME for /d %%J in ("%USERPROFILE%\.jdks\*") do if exist "%%J\bin\java.exe" set "JAVA_HOME=%%J"
set "MVN=mvn"
for /d %%I in ("C:\Program Files\JetBrains\IntelliJ IDEA*") do (
  if exist "%%I\plugins\maven\lib\maven3\bin\mvn.cmd" set "MVN=%%I\plugins\maven\lib\maven3\bin\mvn.cmd"
  if exist "%%I\plugins\maven-plugin\lib\maven3\bin\mvn.cmd" set "MVN=%%I\plugins\maven-plugin\lib\maven3\bin\mvn.cmd"
)
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
echo JAVA_HOME=%JAVA_HOME%
echo MVN=%MVN%
