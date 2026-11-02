# Build, install and launch the app on every connected device (TV and/or emulator).
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
.\gradlew.bat installDebug
if ($LASTEXITCODE -ne 0) { throw "Build/install failed. No devices were configured or launched." }
$serials = & $adb devices | Select-String "^(\S+)\s+device$" | ForEach-Object { $_.Matches[0].Groups[1].Value }
foreach ($s in $serials) {
    # "Display over other apps" lets BootReceiver relaunch the display after a power cut.
    & $adb -s $s shell appops set com.msajed.tv SYSTEM_ALERT_WINDOW allow
    if ($LASTEXITCODE -ne 0) { throw "Could not grant auto-start permission on $s" }
    $overlay = & $adb -s $s shell appops get com.msajed.tv SYSTEM_ALERT_WINDOW
    if ($LASTEXITCODE -ne 0 -or $overlay -notmatch 'allow') { throw "Auto-start permission was not confirmed on $s" }
    & $adb -s $s shell am start -n com.msajed.tv/.MainActivity
    if ($LASTEXITCODE -ne 0) { throw "Could not launch the app on $s" }
}
if (!$serials) { throw "No connected devices found." }
