# Creates the key that signs the released app. Run it once and keep the file safe:
# without it no later version can be installed over an earlier one.
$ErrorActionPreference = 'Stop'

$keystore = Join-Path $env:USERPROFILE 'party-games-release.keystore'
$keytool = Get-ChildItem 'C:\Program Files\Eclipse Adoptium\jdk-21*\bin\keytool.exe' -ErrorAction SilentlyContinue |
    Select-Object -First 1 -ExpandProperty FullName
if (-not $keytool) { $keytool = (Get-Command keytool).Source }

if (Test-Path $keystore) {
    Write-Host "A kulcs mar megvan: $keystore (nem irom felul)."
} else {
    Write-Host 'Talalj ki egy jelszot (legalabb 6 karakter), es ird fel a jelszokezelodbe.'
    & $keytool -genkeypair -keystore $keystore -storetype PKCS12 -alias partygames `
        -keyalg RSA -keysize 4096 -validity 10000 -dname 'CN=Party Games'
    if ($LASTEXITCODE -ne 0) { throw 'A kulcs nem keszult el.' }
}

[Convert]::ToBase64String([IO.File]::ReadAllBytes($keystore)) | Set-Clipboard

Write-Host ''
Write-Host 'A GitHubon: a repo Settings > Secrets and variables > Actions > New repository secret'
Write-Host '  1. SIGNING_KEYSTORE : illeszd be a vagolapot (Ctrl+V)'
Write-Host '  2. SIGNING_PASSWORD : a jelszo, amit most megadtal'
Write-Host "Mentsd el a fajlrol egy masolatot is: $keystore"
