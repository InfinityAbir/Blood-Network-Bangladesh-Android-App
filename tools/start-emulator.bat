@echo off
rem Double-click to start the Android emulator (Pixel 8, Android 16, with Play Store) and open
rem Blood Network BD's Play Store page, where a tester can Install / Update / Open the app.
rem Optional: pass another AVD name, e.g.  start-emulator.bat Pixel_8_API_35
setlocal

set "AVD=%~1"
if "%AVD%"=="" set "AVD=Pixel_8_API_36"

set "SDK=%ANDROID_HOME%"
if "%SDK%"=="" set "SDK=%LOCALAPPDATA%\Android\Sdk"
set "EMU=%SDK%\emulator\emulator.exe"
set "ADB=%SDK%\platform-tools\adb.exe"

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
rem "start" detaches it, so the emulator keeps running after this window closes.
rem swiftshader_indirect = software graphics, the mode that reliably renders apps on this PC.
start "" "%EMU%" -avd %AVD% -gpu swiftshader_indirect

if not exist "%ADB%" exit /b 0

echo Waiting for Android to finish booting...
"%ADB%" wait-for-device
:waitboot
for /f "delims=" %%b in ('"%ADB%" shell getprop sys.boot_completed 2^>nul') do set "BOOTED=%%b"
if not "%BOOTED%"=="1" (
    ping -n 3 127.0.0.1 >nul
    goto waitboot
)
ping -n 6 127.0.0.1 >nul

rem The Pixel Launcher in this system image draws a blank home screen, so jump straight to the
rem app's Play Store page instead. Its "Open" button starts the app once installed.
echo Opening Blood Network BD in the Play Store...
"%ADB%" shell am start -a android.intent.action.VIEW -d "market://details?id=com.bloodnetwork.bangladesh" >nul
