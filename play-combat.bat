@echo off
setlocal
cd /d "%~dp0"
if exist "%JAVA_HOME%\bin\javac.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
where javac >nul 2>&1
if errorlevel 1 (
    for /d %%E in ("%USERPROFILE%\.vscode\extensions\redhat.java-*") do (
        for /d %%J in ("%%~fE\jre\*") do if exist "%%~fJ\bin\javac.exe" set "PATH=%%~fJ\bin;%PATH%"
    )
)
if not exist out mkdir out
dir /s /b src\*.java > out\combat-sources.txt
javac -encoding UTF-8 -d out @out\combat-sources.txt
if errorlevel 1 goto failed
if /i "%~1"=="--build-only" exit /b 0
java -cp "out;." ui.CombatPanel
if not errorlevel 1 exit /b 0
:failed
echo Build or launch failed. Check JDK 17+ and the assets folder.
if /i not "%~1"=="--build-only" pause
exit /b 1
