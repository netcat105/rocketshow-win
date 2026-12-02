@echo off
rem Starts Rocket Show and opens it in the browser. Needs Java 21 and the GStreamer runtime (MSVC 64 bit).
rem The data (compositions, media, designer projects, settings) is in Documents\RocketShow.
setlocal
cd /d "%~dp0"
title Rocket Show

where java >nul 2>nul
if errorlevel 1 (
    echo Java was not found. Install Java 21 or newer, e.g. from https://adoptium.net
    pause
    exit /b 1
)

rem GStreamer plays the audio and the video: its folder bin on the PATH lets it find its libraries and plugins
set "GSTREAMER_BIN="
if defined GSTREAMER_1_0_ROOT_MSVC_X86_64 if exist "%GSTREAMER_1_0_ROOT_MSVC_X86_64%\bin\gstreamer-1.0-0.dll" set "GSTREAMER_BIN=%GSTREAMER_1_0_ROOT_MSVC_X86_64%\bin"
if not defined GSTREAMER_BIN if exist "%ProgramFiles%\gstreamer\1.0\msvc_x86_64\bin\gstreamer-1.0-0.dll" set "GSTREAMER_BIN=%ProgramFiles%\gstreamer\1.0\msvc_x86_64\bin"
if not defined GSTREAMER_BIN if exist "C:\gstreamer\1.0\msvc_x86_64\bin\gstreamer-1.0-0.dll" set "GSTREAMER_BIN=C:\gstreamer\1.0\msvc_x86_64\bin"

if defined GSTREAMER_BIN (
    set "PATH=%GSTREAMER_BIN%;%PATH%"
) else (
    echo GStreamer was not found: Rocket Show starts without audio and video.
    echo Install the GStreamer runtime for MSVC 64 bit from https://gstreamer.freedesktop.org/download/
    echo.
)

rem Open the browser as soon as Rocket Show answers
start "" /b powershell -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -Command "for ($i = 0; $i -lt 120; $i++) { try { Invoke-WebRequest -UseBasicParsing -TimeoutSec 2 http://localhost:8080/api/system/health | Out-Null; Start-Process 'http://localhost:8080'; break } catch { Start-Sleep -Seconds 1 } }"

echo Rocket Show starts on http://localhost:8080 - close this window to stop it.
rem Options for Java (e.g. -Drocketshow.directory=D:\Show) are passed on
java %* -jar rocketshow.jar

echo.
echo Rocket Show has stopped.
pause
