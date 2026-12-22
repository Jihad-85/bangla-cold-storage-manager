# Builds the standalone Windows installer (or portable app-image if WiX is missing):
#   dist\HimagarManager-1.0.exe  (with WiX Toolset)
#   dist\HimagarManager\HimagarManager.exe  (fallback app-image without WiX)
# Needs: JDK 17+ (for jpackage) and Maven on PATH.

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

Write-Host "=== Himagar Cold Storage Manager - Windows EXE Builder ===" -ForegroundColor Cyan

if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    throw "Maven (mvn) was not found on PATH. Please install Maven and add its bin folder to PATH."
}
if (-not (Get-Command jpackage -ErrorAction SilentlyContinue)) {
    throw "jpackage was not found on PATH. Please install JDK 17+ and ensure its bin folder is on PATH."
}

# Detect WiX Toolset v3.14 if it is installed but not on PATH
$wixBin = "C:\Program Files (x86)\WiX Toolset v3.14\bin"
if (-not (Get-Command candle -ErrorAction SilentlyContinue) -and (Test-Path $wixBin)) {
    $env:PATH = "$wixBin;$env:PATH"
}
$hasWix = (Get-Command candle -ErrorAction SilentlyContinue) -and (Get-Command light -ErrorAction SilentlyContinue)

Write-Host "1/3  Building the Fat JAR with Maven..." -ForegroundColor Yellow
mvn -q clean package
if ($LASTEXITCODE -ne 0) { throw "Maven build failed." }

if (-not (Test-Path "target\HimagarManager.jar")) {
    throw "Expected Fat JAR not found at target\HimagarManager.jar"
}

Write-Host "2/3  Preparing input folder..." -ForegroundColor Yellow
if (Test-Path "build-input") { Remove-Item "build-input" -Recurse -Force }
New-Item -ItemType Directory -Path "build-input" -Force | Out-Null
Copy-Item "target\HimagarManager.jar" "build-input\" -Force
if (-not (Test-Path "dist")) {
    New-Item -ItemType Directory -Path "dist" | Out-Null
}

Write-Host "3/3  Running jpackage..." -ForegroundColor Yellow
$jpackageArgs = @(
    "--name", "HimagarManager",
    "--app-version", "1.0",
    "--vendor", "Himagar Cold Storage",
    "--description", "Himagar Cold Storage Manager",
    "--input", "build-input",
    "--main-jar", "HimagarManager.jar",
    "--main-class", "com.himagar.ui.HimagarApp",
    "--dest", "dist"
)
if (Test-Path "icon.ico") {
    $jpackageArgs += @("--icon", "icon.ico")
}

if ($hasWix) {
    if (Test-Path "dist\HimagarManager-1.0.exe") { Remove-Item "dist\HimagarManager-1.0.exe" -Force }
    $jpackageArgs = @("--type", "exe", "--win-dir-chooser", "--win-menu", "--win-shortcut") + $jpackageArgs
} else {
    Write-Host "WiX Toolset not found; building portable app-image instead." -ForegroundColor Yellow
    if (Test-Path "dist\HimagarManager") { Remove-Item "dist\HimagarManager" -Recurse -Force }
    $jpackageArgs = @("--type", "app-image") + $jpackageArgs
}

jpackage @jpackageArgs
$exitCode = $LASTEXITCODE
Remove-Item "build-input" -Recurse -Force
if ($exitCode -ne 0) { throw "jpackage failed." }

Write-Host ""
if ($hasWix) {
    Write-Host "Done! Windows installer created at: dist\HimagarManager-1.0.exe" -ForegroundColor Green
} else {
    Write-Host "Done! Run: dist\HimagarManager\HimagarManager.exe" -ForegroundColor Green
    Write-Host "To share it, zip the whole dist\HimagarManager folder." -ForegroundColor Green
}
