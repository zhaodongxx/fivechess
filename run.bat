@echo off
setlocal
cd /d "%~dp0"
if exist "%JAVA_HOME%\bin\javac.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
if not exist target\app mkdir target\app
javac -encoding UTF-8 -d target\app src\fiveshess\*.java
if errorlevel 1 goto failed
jar cfe target\fivechess.jar fiveshess.ChessBoard -C target\app .
if errorlevel 1 goto failed
if /i "%~1"=="build" exit /b 0
start "" javaw -jar target\fivechess.jar
exit /b 0

:failed
echo Build failed. Please check that JDK 8 or newer is available.
if /i not "%~1"=="build" pause
exit /b 1
