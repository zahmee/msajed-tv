# Build, install and launch the app on every connected device (TV and/or emulator).
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
.\gradlew.bat installDebug
$serials = & $adb devices | Select-String "^(\S+)\s+device$" | ForEach-Object { $_.Matches[0].Groups[1].Value }
foreach ($s in $serials) {
    # "Display over other apps" lets BootReceiver relaunch the display after a power cut.
    & $adb -s $s shell appops set com.msajed.tv SYSTEM_ALERT_WINDOW allow
    & $adb -s $s shell am start -n com.msajed.tv/.MainActivity
}
