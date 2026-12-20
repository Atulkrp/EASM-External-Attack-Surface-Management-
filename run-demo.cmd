@echo off
cd /d "%~dp0"
if not exist "target\EASM.jar" (
  call mvn -B package
  if errorlevel 1 exit /b 1
)
if not defined PORT set PORT=8080
echo Open http://127.0.0.1:%PORT%/login.html after startup
if defined JAVA_HOME (
  "%JAVA_HOME%\bin\java.exe" -jar target\EASM.jar --spring.profiles.active=demo
) else (
  java -jar target\EASM.jar --spring.profiles.active=demo
)
