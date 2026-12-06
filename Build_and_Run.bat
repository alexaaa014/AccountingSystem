@echo off
cd /d "%~dp0"
if not exist out mkdir out
javac -cp lib\sqlite-jdbc.jar -d out src\*.java
if errorlevel 1 (
  echo.
  echo Build failed. Make sure the JDK 17 or newer is installed ^(not just the JRE^).
  pause
  exit /b 1
)
java -cp "out;lib\sqlite-jdbc.jar" Main
