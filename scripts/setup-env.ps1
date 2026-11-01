# Optional one-time setup: adds ANDROID_HOME and adb to the current user's PATH.
# Run manually: powershell -ExecutionPolicy Bypass -File .\scripts\setup-env.ps1
$sdk = Join-Path $env:LOCALAPPDATA "Android\Sdk"
[Environment]::SetEnvironmentVariable("ANDROID_HOME", $sdk, "User")
$path = [Environment]::GetEnvironmentVariable("Path", "User")
$pt = Join-Path $sdk "platform-tools"
if ($path -notlike "*$pt*") {
    [Environment]::SetEnvironmentVariable("Path", "$path;$pt", "User")
}
Write-Host "Done. Open a new terminal to use adb."
