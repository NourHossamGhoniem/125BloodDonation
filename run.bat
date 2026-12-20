@echo off
rem Compiles and starts the Blood Bank System. Needs JDK 17 or newer.
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
    for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk-*" "%USERPROFILE%\.jdks\jdk-*") do set "PATH=%%~D\bin;%PATH%"
)
where javac >nul 2>nul
if errorlevel 1 (
    echo JDK not found. Install JDK 17, for example: winget install EclipseAdoptium.Temurin.17.JDK
    pause
    exit /b 1
)
echo Compiling...
javac -encoding UTF-8 -d out -sourcepath src src\com\bloodbank\Main.java
if errorlevel 1 (
    echo Build failed - see the errors above.
    pause
    exit /b 1
)
echo Starting the Blood Bank System...
java -cp out com.bloodbank.Main
