@echo off
setlocal
cd /d "%~dp0"
if exist "%JAVA_HOME%\bin\javac.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
if not exist target\tests mkdir target\tests
javac -encoding UTF-8 -d target\tests src\fiveshess\*.java test\fiveshess\*.java
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp target\tests fiveshess.Regression
if errorlevel 1 exit /b 1
if /i not "%~1"=="bench" exit /b 0
java -cp target\tests fiveshess.Benchmark
if errorlevel 1 exit /b 1
java -cp target\tests fiveshess.DefenseBenchmark
exit /b %errorlevel%
