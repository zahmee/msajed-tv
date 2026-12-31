# Build, check and publish a release on GitHub. Steps for the owner: docs/releasing.md
#   .\scripts\release.ps1            tests, builds and checks the signed APK; publishes nothing
#   .\scripts\release.ps1 -Publish   the same, then creates the GitHub release and checks the download
# Both also leave the bundle for Google Play in dist. It is never uploaded from here: docs/play-store.md
# Keep this file ASCII: Windows PowerShell 5.1 misreads other characters without a BOM.
param([switch]$Publish)
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")

$repo = "zahmee/msajed-tv"
$asset = "Msajed-TV.apk" # never rename: the public download link and the install guide depend on it
# Every release must be signed with this key, or TVs refuse to update the installed app.
$signer = "57235a68cb2455bfc742776bd41291525c50cf8d25682469d1157a47ac45ee98"

function Get-Version([string]$gradle) {
    if ($gradle -notmatch 'versionCode\s*=\s*(\d+)') { throw "versionCode not found" }
    $code = [int]$Matches[1]
    if ($gradle -notmatch 'versionName\s*=\s*"([^"]+)"') { throw "versionName not found" }
    [pscustomobject]@{ Code = $code; Name = $Matches[1] }
}

# 1. Version, notes and repository state
$version = Get-Version (Get-Content "app/build.gradle.kts" -Raw)
$tag = "v$($version.Name)"
$problems = @()

$today = Get-Date -Format "yyyy-MM-dd"
if ((Get-Content "app/build.gradle.kts" -Raw) -notmatch ('RELEASE_DATE", "\\"' + $today + '\\"')) { $problems += "Set RELEASE_DATE in app/build.gradle.kts to $today." }

$notes = "docs/releases/$($version.Name).md"
if (!(Test-Path $notes)) { $problems += "Write the release notes first: $notes" }

git fetch --quiet --tags origin
if ($LASTEXITCODE -ne 0) { throw "Could not reach GitHub." }
if (git tag --list $tag) { $problems += "$tag is already released. Raise versionCode and versionName in app/build.gradle.kts." }
$last = git tag --list "v*" --sort=-v:refname | Select-Object -First 1
if ($last -and $last -ne $tag) {
    $old = Get-Version ((git show "${last}:app/build.gradle.kts") -join "`n")
    if ($version.Code -le $old.Code) { $problems += "versionCode $($version.Code) must be higher than $($old.Code) ($last)." }
}
if ((git branch --show-current) -ne "main") { $problems += "Switch to the main branch." }
if (git status --porcelain) { $problems += "Commit the changes first." }
if ((git rev-parse HEAD) -ne (git rev-parse origin/main)) { $problems += "Push main first, so the release matches the published code." }

if ($problems) {
    $problems | ForEach-Object { Write-Warning $_ }
    if ($Publish) { throw "Nothing was published." }
}

# 2. Tests and the signed APK
.\gradlew.bat testDebugUnitTest assembleRelease bundleRelease --console=plain
if ($LASTEXITCODE -ne 0) { throw "Tests or build failed. Nothing was published." }
$built = "app/build/outputs/apk/release/app-release.apk"
if (!(Test-Path $built)) { throw "No signed APK. Is keystore.properties in place?" }

# 3. Check what users will install
$tools = Get-ChildItem (Join-Path $env:LOCALAPPDATA "Android\Sdk\build-tools") -Directory |
    Where-Object Name -match '^\d+(\.\d+)+$' | Sort-Object { [version]$_.Name } | Select-Object -Last 1
$certs = & (Join-Path $tools.FullName "apksigner.bat") verify --print-certs $built
if ($LASTEXITCODE -ne 0 -or !($certs -match $signer)) { throw "The APK is not signed with the release key. Nothing was published." }
$badging = & (Join-Path $tools.FullName "aapt2.exe") dump badging $built
if (!($badging -match "versionCode='$($version.Code)' versionName='$([regex]::Escape($version.Name))'")) { throw "The APK has another version." }
if ($badging -match "application-debuggable") { throw "The APK is debuggable." }
if ($badging -match "android\.permission\.INTERNET'") { throw "The APK asks for internet access, but the README promises it does not." }

New-Item -ItemType Directory -Force dist | Out-Null
$copy = "dist/Msajed-TV-$($version.Name).apk"
Copy-Item $built $copy -Force
$hash = (Get-FileHash $copy -Algorithm SHA256).Hash
Write-Host "Ready: $copy  version $($version.Name) ($($version.Code))  SHA-256 $hash"

# The same build as a bundle, with the same key: a TV can then move between GitHub and the store without losing its settings.
$bundle = "app/build/outputs/bundle/release/app-release.aab"
$keytool = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin/keytool.exe" } else { "keytool" }
$certs = (& $keytool -J"-Duser.language=en" -printcert -jarfile $bundle) -replace ":", ""
if ($LASTEXITCODE -ne 0 -or !($certs -match $signer)) { throw "The bundle is not signed with the release key. Nothing was published." }
Copy-Item $bundle "dist/Msajed-TV-$($version.Name).aab" -Force
Write-Host "Ready for Google Play: dist/Msajed-TV-$($version.Name).aab"
if (!$Publish) { Write-Host "Nothing was published. Add -Publish to release it."; return }

# 4. Publish: the first line of the notes is the title
$stage = Join-Path ([IO.Path]::GetTempPath()) "msajed-$tag-$PID"
New-Item -ItemType Directory $stage | Out-Null
$file = Join-Path $stage $asset
$body = Join-Path $stage "notes.md"
Copy-Item $copy $file
$text = [IO.File]::ReadAllLines((Resolve-Path $notes).Path)
$title = $text[0].TrimStart("#", " ")
[IO.File]::WriteAllLines($body, [string[]]($text | Select-Object -Skip 1))
gh release create $tag $file --repo $repo --target (git rev-parse HEAD) --title $title --notes-file $body --latest
if ($LASTEXITCODE -ne 0) { throw "GitHub refused the release. Check https://github.com/$repo/releases" }
git fetch --quiet --tags origin

# 5. Download it from the public link, as a user would
$download = Join-Path $stage "download.apk"
$ProgressPreference = "SilentlyContinue"
Invoke-WebRequest "https://github.com/$repo/releases/latest/download/$asset" -OutFile $download -UseBasicParsing
if ((Get-FileHash $download -Algorithm SHA256).Hash -ne $hash) { throw "Published, but the public link gives another file. Check it now." }
Remove-Item $stage -Recurse -Force
Write-Host "Published and checked: https://github.com/$repo/releases/tag/$tag"
