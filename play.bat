@echo off
REM Build src vao out/ roi mo game (Map + Inventory + Combat). Tham so 1 (tuy chon): seed.
REM Can JDK 17+ trong PATH (lenh javac va java).
setlocal
cd /d "%~dp0"
if exist "%JAVA_HOME%\bin\javac.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
if not exist out mkdir out
dir /s /b src\*.java > out\game-sources.txt
javac -encoding UTF-8 -d out @out\game-sources.txt
if errorlevel 1 goto failed
java -cp "out;." ui.GameWindow %1
exit /b 0
:failed
echo BUILD FAILED. Kiem tra JDK 17+.
pause
exit /b 1
