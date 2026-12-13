# Build the app and put it on a phone, without Android Studio.
#   phone.cmd                               USB (or an already connected phone)
#   phone.cmd -Device emulator-5554         pick one when several are connected
#   phone.cmd -Pair 192.168.1.20:37123      first time over Wi-Fi: "Pair device with pairing code"
#   phone.cmd -Connect 192.168.1.20:41555   over Wi-Fi: the address on the "Wireless debugging" screen
param(
    [string]$Pair,
    [string]$Connect,
    [string]$Device
)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent

$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
$adb = "$sdk\platform-tools\adb.exe"
if (-not (Test-Path $adb)) { throw "Nem találom az adb-t itt: $adb" }

if ($Pair) { & $adb pair $Pair; return }
if ($Connect) { & $adb connect $Connect }

$devices = @(& $adb devices | Select-String '\tdevice$')
if ($devices.Count -eq 0) {
    Write-Host @"

Nem látok telefont.
  1. Telefonon: Beállítások > A telefonról > koppints 7-szer a "Build-számra".
  2. Fejlesztői beállítások > kapcsold be az "USB-hibakeresést".
  3. Dugd be USB-vel, és a telefonon engedélyezd a számítógépet.
Wi-Fi-n is megy: "Vezeték nélküli hibakeresés", majd phone.cmd -Pair ... és phone.cmd -Connect ...
"@ -ForegroundColor Yellow
    exit 1
}
# With several devices connected, a real phone wins over emulators.
$serials = @($devices | ForEach-Object { ($_.Line -split '\t')[0] })
if (-not $Device) {
    $phones = @($serials | Where-Object { $_ -notlike 'emulator-*' })
    if ($serials.Count -eq 1) { $Device = $serials[0] }
    elseif ($phones.Count -eq 1) { $Device = $phones[0] }
    else { throw "Több eszköz is csatlakozik. Válassz egyet: phone.cmd -Device <név>  ($($serials -join ', '))" }
}
# Both adb and Gradle install only to this device.
$env:ANDROID_SERIAL = $Device
Write-Host "Telepítés ide: $Device"

if (-not $env:JAVA_HOME) {
    $jdk = Get-ChildItem "$env:ProgramFiles\Eclipse Adoptium\jdk-21*" -ErrorAction SilentlyContinue | Select-Object -Last 1
    if ($jdk) { $env:JAVA_HOME = $jdk.FullName }
}
# Works around "Unable to establish loopback connection" seen with Java on some Windows setups.
if (-not $env:JAVA_TOOL_OPTIONS) {
    $tmp = "$env:USERPROFILE\.gradle\tmp"
    New-Item -ItemType Directory -Force $tmp | Out-Null
    $env:JAVA_TOOL_OPTIONS = "-Djdk.net.unixdomain.tmpdir=$tmp"
}
if (-not (Test-Path "$root\local.properties")) {
    "sdk.dir=$($sdk -replace '\\', '/')" | Set-Content "$root\local.properties" -Encoding ascii
}

Push-Location $root
try {
    & .\gradlew.bat -PwithWeb :apps:android:installDebug
    if ($LASTEXITCODE -ne 0) { throw "A build nem sikerült." }
    & $adb shell am start -n hu.partygames.app/.MainActivity
    Write-Host "Kész, az app fut a telefonon." -ForegroundColor Green
} finally {
    Pop-Location
}
