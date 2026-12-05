@echo off
setlocal
cd /d "%~dp0"
echo ==========================================
echo   FF AI BOOSTER - APK build
echo   First time needs internet. Wait 5-15 minutes.
echo ==========================================

rem ---- 1. Java: use the one that ships with Android Studio ----
for %%J in ("%ProgramFiles%\Android\Android Studio\jbr" "%LOCALAPPDATA%\Programs\Android Studio\jbr" "%ProgramFiles%\Android\Android Studio1\jbr") do (
  if exist "%%~J\bin\java.exe" set "JAVA_HOME=%%~J"
)
if not defined JAVA_HOME (
  where java >nul 2>nul
  if errorlevel 1 (
    echo.
    echo ERROR: Java not found. Install Android Studio first: https://developer.android.com/studio
    pause
    exit /b 1
  )
)

rem ---- 2. Android SDK: tell Gradle where it is ----
set "SDK="
if defined ANDROID_HOME if exist "%ANDROID_HOME%\platforms" set "SDK=%ANDROID_HOME%"
if not defined SDK if defined ANDROID_SDK_ROOT if exist "%ANDROID_SDK_ROOT%\platforms" set "SDK=%ANDROID_SDK_ROOT%"
if not defined SDK if exist "%LOCALAPPDATA%\Android\Sdk\platforms" set "SDK=%LOCALAPPDATA%\Android\Sdk"
if not defined SDK if exist "%LOCALAPPDATA%\Android\Sdk" set "SDK=%LOCALAPPDATA%\Android\Sdk"
if not defined SDK (
  if not exist local.properties (
    echo.
    echo ERROR: Android SDK not found.
    echo Open Android Studio once, finish its first-time setup, then run this file again.
    pause
    exit /b 1
  )
) else (
  set "SDK_ESC=%SDK:\=\\%"
  set "SDK_ESC=%SDK_ESC::=\:%"
  > local.properties echo sdk.dir=%SDK_ESC%
)

rem ---- 3. Build ----
call gradlew.bat assembleDebug --no-daemon
if errorlevel 1 (
  echo.
  echo BUILD FAILED. Take a screenshot of this window and send it.
  pause
  exit /b 1
)

copy /y "app\build\outputs\apk\debug\app-debug.apk" "%~dp0FF-AI-BOOSTER.apk" >nul

echo.
echo DONE! Your APK is here:
echo %~dp0FF-AI-BOOSTER.apk
start "" explorer /select,"%~dp0FF-AI-BOOSTER.apk"
pause
