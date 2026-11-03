param([Parameter(Mandatory=$true)][string]$GameDir)
$ErrorActionPreference = 'Stop'
if (-not (Test-Path -LiteralPath $GameDir -PathType Container)) { throw 'GameDir must be an existing Minecraft instance directory.' }
$GameDir = (Resolve-Path -LiteralPath $GameDir).Path
$packDir = Join-Path $GameDir 'shaderpacks'
New-Item -ItemType Directory -Path $packDir -Force | Out-Null
$dest = Join-Path $packDir 'ComplementaryReimagined_r5.9.3.zip'
$expected = 'fed6c879e732cf7fc7bc6570ebb1def43235aa7e96f62859fbdbdbfa0b484b38'
if (Test-Path -LiteralPath $dest) {
 if ((Get-FileHash -LiteralPath $dest -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) { throw 'Existing shader ZIP differs; rename it before running this script.' }
} else {
 $tempFile = $dest + '.download.' + $PID
 try {
  Invoke-WebRequest -UseBasicParsing -Uri 'https://cdn.modrinth.com/data/HVnmMxH1/versions/Bqen1mJX/ComplementaryReimagined_r5.9.3.zip' -OutFile $tempFile
  if ((Get-FileHash -LiteralPath $tempFile -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) { throw 'Shader SHA-256 mismatch.' }
  Move-Item -LiteralPath $tempFile -Destination $dest
 } finally { if (Test-Path -LiteralPath $tempFile) { Remove-Item -LiteralPath $tempFile } }
}
$configDir = Join-Path $GameDir 'config'
New-Item -ItemType Directory -Path $configDir -Force | Out-Null
$config = Join-Path $configDir 'iris.properties'
$lines = @()
if (Test-Path -LiteralPath $config) { $lines = @(Get-Content -LiteralPath $config | Where-Object { $_ -notmatch '^\s*(enableShaders|shaderPack)\s*=' }) }
$lines += 'enableShaders=true'
$lines += 'shaderPack=ComplementaryReimagined_r5.9.3.zip'
[System.IO.File]::WriteAllLines($config, [string[]]$lines, (New-Object System.Text.UTF8Encoding($false)))
Write-Host 'Verified and enabled Complementary Reimagined r5.9.3.'
