param([ValidateSet("800x480", "1280x720", "1920x1080")][string]$Resolution = "1920x1080")
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$jdk = Get-ChildItem (Join-Path $root '.toolchain/java21') -Directory | Select-Object -First 1
$java = Join-Path $jdk.FullName 'bin/javaw.exe'
$media = Join-Path $root '.toolchain/sim-media'
$adb = Join-Path $root '.toolchain/android-sdk/platform-tools'
$libs = Join-Path $root 'VietAuto/headunit/build/install/aare-headunit/lib'
if (!(Test-Path "$media/ffmpeg.exe") -or !(Test-Path "$libs/headunit*.jar")) {
    throw "Build :headunit:installDist and place ffmpeg.exe in .toolchain/sim-media first."
}
$phones = @(& "$adb/adb.exe" devices | ForEach-Object {
    if ($_ -match '^(\S+)\s+device$') { $Matches[1] }
})
if ($phones.Count -ne 1) { throw "Connect exactly one authorized Android phone over USB." }
$previousPath = $env:Path
try {
    $env:Path = "$media;$adb;$previousPath"
    $options = @('-Xms12m','-Xmx160m','-XX:+UseSerialGC','-XX:ActiveProcessorCount=2',
        '-XX:TieredStopAtLevel=1','-XX:ReservedCodeCacheSize=32m','-Dsun.java2d.opengl=false',
        '-Dsun.java2d.d3d=false','-Dsun.java2d.noddraw=true','-cp', ('"' + $libs + '/*"'),
        'net.prototux.aare.headunit.MainKt','--res',$Resolution,'--dpi','160','--route','none',
        '--serial',$phones[0],'--script','park@1')
    Start-Process -FilePath $java -WorkingDirectory $root -ArgumentList $options -PassThru `
        -RedirectStandardOutput "$root/.toolchain/desktop-out.log" `
        -RedirectStandardError "$root/.toolchain/desktop-error.log"
} finally {
    $env:Path = $previousPath
}
