@echo off
REM ---------------------------------------------------------------------------
REM  Swapience: starts the website on http://localhost:8080
REM
REM  Double click this file. Java 17 or newer is the only requirement; the
REM  program has no third party dependency, so Maven and an internet connection
REM  are not needed to run it.
REM ---------------------------------------------------------------------------
setlocal
cd /d "%~dp0"

java -version >nul 2>&1
if errorlevel 1 (
  echo Java was not found on this computer.
  echo Install Java 17 or newer, then run this file again.
  pause
  exit /b 1
)

if exist "target\swapience-1.0.0.jar" (
  echo Starting Swapience. Open http://localhost:8080 in your browser.
  java -jar "target\swapience-1.0.0.jar" %*
  pause
  exit /b 0
)

echo Building Swapience. This happens once and takes about half a minute.
if not exist "build\classes" mkdir "build\classes"
dir /s /b "src\main\java\*.java" > "build\sources.txt"
javac -d "build\classes" "@build\sources.txt"
if errorlevel 1 (
  echo The build failed. Open the folder in IntelliJ IDEA and run WebMain instead.
  pause
  exit /b 1
)
xcopy "src\main\resources\*" "build\classes\" /e /i /y >nul

echo Starting Swapience. Open http://localhost:8080 in your browser.
java -cp "build\classes" com.swapience.WebMain %*
pause
