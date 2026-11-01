# Connect to the TV over Wi-Fi.
# On the TV: Settings > System > Developer options > Wireless debugging.
# First time only: pass -PairPort and enter the pairing code shown on the TV.
param(
    [Parameter(Mandatory = $true)][string]$Ip,
    [int]$Port = 5555,
    [int]$PairPort = 0
)
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
if ($PairPort -gt 0) { & $adb pair "${Ip}:${PairPort}" }
& $adb connect "${Ip}:${Port}"
& $adb devices
