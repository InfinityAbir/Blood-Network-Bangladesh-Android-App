@echo off
rem Double-click to start the Android emulator (Pixel 8, Android 16, with Play Store).
rem Optional: pass another AVD name, e.g.  start-emulator.bat Pixel_8_API_35
setlocal

set "AVD=%~1"
if "%AVD%"=="" set "AVD=Pixel_8_API_36"

set "SDK=%ANDROID_HOME%"
if "%SDK%"=="" set "SDK=%LOCALAPPDATA%\Android\Sdk"
set "EMU=%SDK%\emulator\emulator.exe"

if not exist "%EMU%" (
    echo Android emulator not found at "%EMU%".
    echo Install it from Android Studio: Tools ^> SDK Manager ^> SDK Tools ^> Android Emulator.
    pause
    exit /b 1
)

"%EMU%" -list-avds | findstr /x /c:"%AVD%" >nul
if errorlevel 1 (
    echo No emulator named "%AVD%". Emulators on this PC:
    "%EMU%" -list-avds
    pause
    exit /b 1
)

echo Starting %AVD% ... the window appears in a few seconds; first boot can take a minute.
rem "start" detaches it, so this window can close while the emulator keeps running.
rem swiftshader_indirect = software graphics. On this PC the default (host GPU) mode boots but
rem draws a blank home screen, so force the mode that renders everything.
start "" "%EMU%" -avd %AVD% -gpu swiftshader_indirect
ping -n 4 127.0.0.1 >nul
