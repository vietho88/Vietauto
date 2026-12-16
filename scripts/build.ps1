param([switch]$SkipTests)
$ErrorActionPreference = 'Stop'
$workspace = Split-Path -Parent $PSScriptRoot
$jdkRoot = Join-Path $workspace '.toolchain\java21'
$jdkDirectory = Get-ChildItem -LiteralPath $jdkRoot -Directory | Select-Object -First 1
if (-not $jdkDirectory) { throw 'JDK 21 missing. Install JDK 21 and configure this script or use Gradle directly.' }
$env:JAVA_HOME = $jdkDirectory.FullName
$env:ANDROID_HOME = Join-Path $workspace '.toolchain\android-sdk'
$env:ANDROID_USER_HOME = Join-Path $workspace '.toolchain\android-user'
$env:GRADLE_USER_HOME = Join-Path $workspace '.toolchain\gradle'
# The upstream JVM process tests exercise POSIX commands. Git for Windows supplies them.
$posixTools = Join-Path $env:ProgramFiles 'Git\usr\bin'
if (Test-Path -LiteralPath (Join-Path $posixTools 'sh.exe')) {
    $env:PATH = "$posixTools;$env:PATH"
    # Native Java already passes separate arguments; MSYS must not expand '*' a second time.
    $env:MSYS = 'noglob'
}
Push-Location (Join-Path $workspace 'VietAuto')
try {
    $tasks = if ($SkipTests) { @(':app:assembleDebug') } else { @(':app:testDebugUnitTest', ':app:assembleDebug') }
    & '.\gradlew.bat' --no-daemon @tasks
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed: $LASTEXITCODE" }
    $output = Join-Path $workspace 'dist'
    New-Item -ItemType Directory -Path $output -Force | Out-Null
    $apkMetadata = Get-Content 'app\build\outputs\apk\debug\output-metadata.json' -Raw | ConvertFrom-Json
    $apkVersion = $apkMetadata.elements[0].versionName -replace '-vf6$', ''
    Copy-Item -LiteralPath 'app\build\outputs\apk\debug\app-debug.apk' -Destination (Join-Path $output "VietAuto-VF6-$apkVersion-debug.apk")
} finally { Pop-Location }
