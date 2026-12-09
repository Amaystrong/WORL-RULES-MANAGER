param(
    [string]$ModsDir = 'C:\Users\sagit\curseforge\minecraft\Instances\scroll morph mod\mods'
)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$gradleText = Get-Content '.\build.gradle' -Raw
if ($gradleText -notmatch "version\s*=\s*'([^']+)'") {
    throw 'Could not read mod version from build.gradle'
}
$ver = $Matches[1]
$jarName = "world-rules-manager-$ver.jar"
$jarPath = Join-Path (Get-Location) "build\libs\$jarName"

if (-not (Test-Path -LiteralPath $jarPath)) {
    throw "Built jar not found: $jarPath"
}
if (-not (Test-Path -LiteralPath $ModsDir)) {
    throw "Target mods directory not found: $ModsDir"
}

# Rename any previous world-rules-manager*.jar in mods folder to .jar---- (4 dashes as requested)
$existing = Get-ChildItem -LiteralPath $ModsDir -Filter 'world-rules-manager*.jar' -File -ErrorAction SilentlyContinue
foreach ($f in $existing) {
    $newName = "$($f.Name)----"
    $destRename = Join-Path $ModsDir $newName
    if (Test-Path -LiteralPath $destRename) {
        $stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
        $newName = "$($f.Name)----$stamp"
    }
    Rename-Item -LiteralPath $f.FullName -NewName $newName
    Write-Host "Renamed old mod: $($f.Name) -> $newName"
}

Copy-Item -LiteralPath $jarPath -Destination (Join-Path $ModsDir $jarName) -Force
Write-Host "Deployed: $jarName -> $ModsDir"
Get-ChildItem -LiteralPath $ModsDir -Filter 'world-rules-manager*' | Select-Object Name, Length, LastWriteTime
