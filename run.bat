@echo off
rem Compile and run the Library system (Windows). Needs JDK 8 or newer.
cd /d "%~dp0"
if not exist out mkdir out
javac -d out src\*.java
if errorlevel 1 goto end
java -cp "out;lib\sqlite-jdbc.jar" Main
:end
pause
