@echo off
setlocal
cd /d "%~dp0"

rem WildCard - starts the Minecraft dev client for this mod.
rem Fabric Loom 1.19 needs JDK 25, while the system default may be older.

set "JAVA_HOME=C:\Program Files\Java\jdk-25.0.5.1"
if not exist "%JAVA_HOME%\bin\java.exe" (
    for /d %%D in ("C:\Program Files\Java\jdk-25*") do set "JAVA_HOME=%%~fD"
)
if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [WildCard] JDK 25 was not found.
    echo Install JDK 25 or edit the JAVA_HOME line in this file.
    pause
    exit /b 1
)

set "TASK=runClient"
set "INTERACTIVE=1"
if not "%~1"=="" (
    set "TASK=%~1"
    set "INTERACTIVE="
)

echo [WildCard] JAVA_HOME=%JAVA_HOME%
echo [WildCard] Gradle task: %TASK%
echo.

call "%~dp0gradlew.bat" %TASK%
set "CODE=%ERRORLEVEL%"

if not "%CODE%"=="0" (
    echo.
    echo [WildCard] Gradle exited with code %CODE%.
    if defined INTERACTIVE pause
)
exit /b %CODE%
