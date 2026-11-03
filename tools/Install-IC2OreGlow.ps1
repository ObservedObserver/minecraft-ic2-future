param([Parameter(Mandatory=$true)][string]$GameDir)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
if (-not (Test-Path -LiteralPath $GameDir -PathType Container)) { throw 'GameDir must be an existing Minecraft instance directory.' }
$GameDir = (Resolve-Path -LiteralPath $GameDir).Path
$packDir = Join-Path $GameDir 'shaderpacks'
New-Item -ItemType Directory -Path $packDir -Force | Out-Null
$original = Join-Path $packDir 'ComplementaryReimagined_r5.9.3.zip'
$packName = 'ComplementaryReimagined_r5.9.3-IC2OreGlow.zip'
$patched = Join-Path $packDir $packName
$expected = 'fed6c879e732cf7fc7bc6570ebb1def43235aa7e96f62859fbdbdbfa0b484b38'
if (-not (Test-Path -LiteralPath $original)) {
 $download = $original + '.download.' + $PID
 try {
  Invoke-WebRequest -UseBasicParsing -Uri 'https://cdn.modrinth.com/data/HVnmMxH1/versions/Bqen1mJX/ComplementaryReimagined_r5.9.3.zip' -OutFile $download
  if ((Get-FileHash -LiteralPath $download -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) { throw 'Shader SHA-256 mismatch.' }
  Move-Item -LiteralPath $download -Destination $original
 } finally { if (Test-Path -LiteralPath $download) { Remove-Item -LiteralPath $download } }
}
if ((Get-FileHash -LiteralPath $original -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) { throw 'Original shader ZIP differs; preserve it under another name before running this script.' }
$utf8 = New-Object System.Text.UTF8Encoding($false)
$oreLine = 'block.10024=ic2:lead_ore ic2:tin_ore ic2:uranium_ore ic2:deepslate_lead_ore ic2:deepslate_tin_ore ic2:deepslate_uranium_ore'
$tempZip = $patched + '.tmp.' + $PID
try {
 Copy-Item -LiteralPath $original -Destination $tempZip
 $zip = [System.IO.Compression.ZipFile]::Open($tempZip, [System.IO.Compression.ZipArchiveMode]::Update)
 try {
  $entry = $zip.GetEntry('shaders/block.properties')
  if ($null -eq $entry) { throw 'Missing shaders/block.properties.' }
  $reader = New-Object System.IO.StreamReader($entry.Open(), $utf8)
  try { $text = $reader.ReadToEnd() } finally { $reader.Dispose() }
  if ([regex]::Matches($text, '(?m)^block\.10024=\r?$').Count -ne 1) { throw 'Unexpected modded ore mapping; no changes applied.' }
  $text = [regex]::Replace($text, '(?m)^block\.10024=(?=\r?$)', $oreLine)
  $entry.Delete()
  $entry = $zip.CreateEntry('shaders/block.properties')
  $writer = New-Object System.IO.StreamWriter($entry.Open(), $utf8)
  try { $writer.Write($text) } finally { $writer.Dispose() }
 } finally { $zip.Dispose() }
 if (Test-Path -LiteralPath $patched) {
  # Never replace an existing locally edited shader. Compare uncompressed entries,
  # since ZIP timestamps and compression metadata can differ between platforms.
  $oldZip = [System.IO.Compression.ZipFile]::OpenRead($patched)
  $newZip = [System.IO.Compression.ZipFile]::OpenRead($tempZip)
  try {
   if ($oldZip.Entries.Count -ne $newZip.Entries.Count) { throw 'Existing IC2 shader differs; rename it first.' }
   foreach ($newEntry in $newZip.Entries) {
    $oldEntry = $oldZip.GetEntry($newEntry.FullName)
    if ($null -eq $oldEntry -or $oldEntry.Length -ne $newEntry.Length) { throw 'Existing IC2 shader differs; rename it first.' }
    $oldStream = $oldEntry.Open(); $newStream = $newEntry.Open()
    $hasher = [System.Security.Cryptography.SHA256]::Create()
    try {
     $oldHash = [Convert]::ToBase64String($hasher.ComputeHash($oldStream))
     $newHash = [Convert]::ToBase64String($hasher.ComputeHash($newStream))
     if ($oldHash -ne $newHash) { throw 'Existing IC2 shader differs; rename it first.' }
    } finally { $hasher.Dispose(); $oldStream.Dispose(); $newStream.Dispose() }
   }
  } finally { $oldZip.Dispose(); $newZip.Dispose() }
 } else { Move-Item -LiteralPath $tempZip -Destination $patched }
} finally { if (Test-Path -LiteralPath $tempZip) { Remove-Item -LiteralPath $tempZip } }

# Match the accepted preview while keeping unrelated shader and Iris settings.
$options = $patched + '.txt'
$lines = @()
if (Test-Path -LiteralPath $options) { $lines = @(Get-Content -LiteralPath $options | Where-Object { $_ -notmatch '^\s*(GLOWING_ORE_MASTER|GLOWING_ORE_MULT|RP_MODE)\s*=' }) }
$lines += 'GLOWING_ORE_MASTER=2'; $lines += 'GLOWING_ORE_MULT=1.00'; $lines += 'RP_MODE=1'
[System.IO.File]::WriteAllLines($options, [string[]]$lines, $utf8)
$configDir = Join-Path $GameDir 'config'
New-Item -ItemType Directory -Path $configDir -Force | Out-Null
$config = Join-Path $configDir 'iris.properties'
$lines = @()
if (Test-Path -LiteralPath $config) { $lines = @(Get-Content -LiteralPath $config | Where-Object { $_ -notmatch '^\s*(enableShaders|shaderPack)\s*=' }) }
$lines += 'enableShaders=true'; $lines += ('shaderPack=' + $packName)
[System.IO.File]::WriteAllLines($config, [string[]]$lines, $utf8)
Write-Host 'IC2 ore glow enabled. Start Minecraft and select the IC2OreGlow shader if needed.'
