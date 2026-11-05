param([string]$GameDir, [string]$ShaderArchive)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$onWindows = [Environment]::OSVersion.Platform -eq [PlatformID]::Win32NT
if ([string]::IsNullOrWhiteSpace($GameDir)) {
 if (-not $onWindows) { throw 'Pass -GameDir with your Minecraft instance directory.' }
 Add-Type -AssemblyName System.Windows.Forms
 $dialog = New-Object System.Windows.Forms.FolderBrowserDialog
 $dialog.Description = '请选择游戏实例目录（包含 mods 文件夹），安装前先退出游戏。'
 $dialog.ShowNewFolderButton = $false
 try {
  if ($dialog.ShowDialog() -ne [System.Windows.Forms.DialogResult]::OK) { throw 'Installation cancelled.' }
  $GameDir = $dialog.SelectedPath
 } finally { $dialog.Dispose() }
}
if (-not (Test-Path -LiteralPath $GameDir -PathType Container)) { throw 'GameDir must be an existing Minecraft instance directory.' }
$GameDir = (Resolve-Path -LiteralPath $GameDir).Path
$manifest = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'mods-manifest.json') -Raw -Encoding UTF8 | ConvertFrom-Json
# Legacy manifests contain ten mods; new bundles declare their complete count.
$expectedCount = 10
if ($manifest.PSObject.Properties.Name -contains 'mod_count') { $expectedCount = [int]$manifest.mod_count }
if ($expectedCount -lt 1 -or @($manifest.mods).Count -ne $expectedCount) { throw 'Incomplete mod package: manifest count mismatch.' }
$uniqueFiles = @($manifest.mods | ForEach-Object { $_.file } | Select-Object -Unique)
if ($uniqueFiles.Count -ne $expectedCount) { throw 'Duplicate mod paths in manifest.' }
foreach ($mod in $manifest.mods) {
 if ($mod.file -notmatch '^mods/[^/\\]+\.jar$') { throw 'Invalid mod path in manifest.' }
 $source = Join-Path $PSScriptRoot $mod.file
 if ((Get-Item -LiteralPath $source).Length -ne $mod.bytes -or (Get-FileHash -LiteralPath $source -Algorithm SHA256).Hash.ToLowerInvariant() -ne $mod.sha256) {
  throw ('Package file verification failed: ' + $mod.file)
 }
}
if ($onWindows) {
 $running = @(Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'" |
  Where-Object { $_.CommandLine -and $_.CommandLine.IndexOf($GameDir, [StringComparison]::OrdinalIgnoreCase) -ge 0 })
 if ($running.Count -gt 0) { throw 'Minecraft is running in this instance. Close it before installing.' }
 [Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
}
$utf8 = New-Object System.Text.UTF8Encoding($false)
$id = (Get-Date -Format 'yyyyMMdd-HHmmss') + '-' + [Guid]::NewGuid().ToString('N').Substring(0, 8)
$work = Join-Path $GameDir ('.modpack-install-' + $id)
$backup = Join-Path $GameDir ('modpack-backups/' + $id)
$modsDir = Join-Path $GameDir 'mods'
$oldModsMoved = $false
$newModsInstalled = $false
$written = @()
$existed = @{}
$files = @('shaderpacks/ComplementaryReimagined_r5.9.3.zip', 'shaderpacks/ComplementaryReimagined_r5.9.3-IC2OreGlow.zip', 'shaderpacks/ComplementaryReimagined_r5.9.3-IC2OreGlow.zip.txt', 'config/iris.properties')
function Set-PackProperties([string]$Path, [hashtable]$Values) {
 $lines = @()
 if (Test-Path -LiteralPath $Path) {
  $lines = @(Get-Content -LiteralPath $Path -Encoding UTF8 | Where-Object {
   $key = ($_ -split '=', 2)[0].Trim()
   -not $Values.ContainsKey($key)
  })
 }
 foreach ($key in @($Values.Keys | Sort-Object)) { $lines += ($key + '=' + $Values[$key]) }
 New-Item -ItemType Directory -Path (Split-Path -Parent $Path) -Force | Out-Null
 [IO.File]::WriteAllLines($Path, [string[]]$lines, $utf8)
}
try {
 # Stage and verify the complete result before touching the existing instance.
 New-Item -ItemType Directory -Path (Join-Path $work 'mods') -Force | Out-Null
 foreach ($mod in $manifest.mods) { Copy-Item -LiteralPath (Join-Path $PSScriptRoot $mod.file) -Destination (Join-Path $work $mod.file) }
 $official = Join-Path $GameDir 'shaderpacks/ComplementaryReimagined_r5.9.3.zip'
 if ([string]::IsNullOrWhiteSpace($ShaderArchive) -and (Test-Path -LiteralPath $official)) {
  if ((Get-FileHash -LiteralPath $official -Algorithm SHA256).Hash.ToLowerInvariant() -eq $manifest.shader.sha256) { $ShaderArchive = $official }
 }
 if (-not [string]::IsNullOrWhiteSpace($ShaderArchive)) {
  if ((Get-FileHash -LiteralPath $ShaderArchive -Algorithm SHA256).Hash.ToLowerInvariant() -ne $manifest.shader.sha256) { throw 'Official shader SHA-256 mismatch.' }
  New-Item -ItemType Directory -Path (Join-Path $work 'shaderpacks') -Force | Out-Null
  Copy-Item -LiteralPath $ShaderArchive -Destination (Join-Path $work 'shaderpacks/ComplementaryReimagined_r5.9.3.zip')
 }
 Write-Host '正在准备光影和 IC2 矿石高亮，请稍候……'
 & (Join-Path $PSScriptRoot 'Install-IC2OreGlow.ps1') -GameDir $work
 $patched = Join-Path $work 'shaderpacks/ComplementaryReimagined_r5.9.3-IC2OreGlow.zip'
 $zip = [IO.Compression.ZipFile]::OpenRead($patched)
 try {
  $reader = New-Object IO.StreamReader($zip.GetEntry('shaders/block.properties').Open(), $utf8)
  try { $mapping = $reader.ReadToEnd() } finally { $reader.Dispose() }
  $expected = 'block.10024=ic2:lead_ore ic2:tin_ore ic2:uranium_ore ic2:deepslate_lead_ore ic2:deepslate_tin_ore ic2:deepslate_uranium_ore'
  if (-not (($mapping -split "`r?`n") -contains $expected)) { throw 'IC2 ore mapping verification failed.' }
 } finally { $zip.Dispose() }
 foreach ($mod in $manifest.mods) {
  if ((Get-FileHash -LiteralPath (Join-Path $work $mod.file) -Algorithm SHA256).Hash.ToLowerInvariant() -ne $mod.sha256) { throw 'Staged mod hash mismatch.' }
 }
 New-Item -ItemType Directory -Path $backup -Force | Out-Null
 foreach ($relative in $files) {
  $target = Join-Path $GameDir $relative
  $existed[$relative] = Test-Path -LiteralPath $target
  if ($existed[$relative]) {
   $saved = Join-Path $backup $relative
   New-Item -ItemType Directory -Path (Split-Path -Parent $saved) -Force | Out-Null
   Copy-Item -LiteralPath $target -Destination $saved
  }
 }
 foreach ($relative in $files) {
  $target = Join-Path $GameDir $relative
  $written += $relative
  if ($relative -eq 'config/iris.properties') {
   Set-PackProperties $target @{ enableShaders = 'true'; shaderPack = 'ComplementaryReimagined_r5.9.3-IC2OreGlow.zip' }
  } elseif ($relative.EndsWith('.zip.txt')) {
   Set-PackProperties $target @{ GLOWING_ORE_MASTER = '2'; GLOWING_ORE_MULT = '1.00'; RP_MODE = '1' }
  } else {
   New-Item -ItemType Directory -Path (Split-Path -Parent $target) -Force | Out-Null
   Copy-Item -LiteralPath (Join-Path $work $relative) -Destination $target -Force
  }
 }
 if (Test-Path -LiteralPath $modsDir) {
  Move-Item -LiteralPath $modsDir -Destination (Join-Path $backup 'mods')
  $oldModsMoved = $true
 }
 Move-Item -LiteralPath (Join-Path $work 'mods') -Destination $modsDir
 $newModsInstalled = $true
 $result = [ordered]@{ package = $manifest.package; installed = (Get-Date -Format o); mods = @($manifest.mods.file); shaderPack = 'ComplementaryReimagined_r5.9.3-IC2OreGlow.zip'; oreMappingVerified = $true; backup = $backup }
 [IO.File]::WriteAllText((Join-Path $backup 'installation.json'), ($result | ConvertTo-Json -Depth 5), $utf8)
 Write-Host ('安装完成：' + $expectedCount + ' 个模组、光影和 IC2 矿石高亮均已配置，可启动游戏。')
 Write-Host ('Backup: ' + $backup)
} catch {
 if ($newModsInstalled) { Remove-Item -LiteralPath $modsDir -Recurse -Force }
 if ($oldModsMoved) { Move-Item -LiteralPath (Join-Path $backup 'mods') -Destination $modsDir }
 foreach ($relative in $written) {
  $target = Join-Path $GameDir $relative
  if ($existed[$relative]) { Copy-Item -LiteralPath (Join-Path $backup $relative) -Destination $target -Force }
  elseif (Test-Path -LiteralPath $target) { Remove-Item -LiteralPath $target -Force }
 }
 throw
} finally {
 if (Test-Path -LiteralPath $work) { Remove-Item -LiteralPath $work -Recurse -Force }
}
