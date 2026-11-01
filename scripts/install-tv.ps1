# Build, install and launch the app on the connected TV.
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
.\gradlew.bat installDebug
& $adb shell am start -n com.msajed.tv/.MainActivity
