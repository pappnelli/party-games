# Runs the game server on this computer; phones on the same Wi-Fi can join it.
# Stop it with Ctrl+C. The first run may ask Windows to allow Java through the firewall (private networks).
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent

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

Push-Location $root
try {
    & .\gradlew.bat :apps:server:installDist :apps:web:wasmJsBrowserDistribution --console=plain -q
    if ($LASTEXITCODE -ne 0) { throw "A build nem sikerült." }
    $env:WEB_DIR = "$root\apps\web\build\dist\wasmJs\productionExecutable"
    & .\apps\server\build\install\server\bin\server.bat
} finally {
    Pop-Location
}
