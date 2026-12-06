@echo off
rem Builds AccountingSystem.jar (your code + the sqlite driver inside one file).
rem Project layout: this .bat sits in the project folder, next to the "src" and "lib" folders.
rem Needs a JDK (17 or newer) on THIS computer. The sqlite-jdbc jar (and slf4j, if you use it) go in "lib".
cd /d "%~dp0"

if not exist lib\*.jar (
  echo No jar found in the lib folder. Put sqlite-jdbc-....jar in lib and try again.
  goto :fail
)
if not exist src\*.java (
  echo No .java files found in the src folder.
  goto :fail
)

if exist build rmdir /s /q build
mkdir build\classes

echo Compiling...
rem -encoding UTF-8 keeps the symbols (heart, peso sign, etc.) correct on Windows.
rem --release 17 makes the jar run on Java 17 or newer, even if your JDK is newer.
javac --release 17 -encoding UTF-8 -cp "lib\*" -d build\classes src\*.java
if errorlevel 1 goto :fail

echo Adding the libraries...
for %%J in (lib\*.jar) do (
  pushd build\classes
  jar xf "..\..\%%J"
  popd
)
if exist build\classes\META-INF\MANIFEST.MF del build\classes\META-INF\MANIFEST.MF
del /q build\classes\META-INF\*.SF build\classes\META-INF\*.RSA build\classes\META-INF\*.DSA 2>nul

echo Making AccountingSystem.jar...
jar cfe AccountingSystem.jar Main -C build\classes .
if errorlevel 1 goto :fail

rmdir /s /q build
echo.
echo Done! AccountingSystem.jar is ready. Upload it on GitHub under Releases.
pause
exit /b 0

:fail
echo.
echo Build failed. Read the message above.
pause
exit /b 1
