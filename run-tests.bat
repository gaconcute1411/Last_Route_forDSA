@echo off
REM Build src + test vao thu muc out/ roi chay toan bo test.
REM Can JDK 17+ trong PATH (lenh javac va java).
cd /d "%~dp0"
if exist out rmdir /s /q out
dir /s /b src\*.java test\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
set BUILD=%ERRORLEVEL%
del sources.txt
if not %BUILD%==0 (
    echo BUILD FAILED
    exit /b 1
)
java -cp out AllTests
