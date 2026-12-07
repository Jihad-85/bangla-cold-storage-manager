# Builds a standalone Windows .exe app-image inside dist\ using Maven + jpackage
$ErrorActionPreference = "Stop"

Write-Host "=== Bangla Cold Storage Manager - Windows EXE Builder ===" -ForegroundColor Cyan

# 1. Verify Maven and jpackage are available
if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    Write-Error "Maven (mvn) was not found on PATH. Please install Maven and add its bin folder to PATH."
}
if (-not (Get-Command jpackage -ErrorAction SilentlyContinue)) {
    Write-Error "jpackage was not found on PATH. Please install JDK 17+ and ensure its bin folder is on PATH."
}

# 2. Compile, test, and build the runnable Fat JAR
Write-Host "[1/3] Building runnable Fat JAR with Maven..." -ForegroundColor Yellow
mvn clean package
if ($LASTEXITCODE -ne 0) {
    Write-Error "Maven build failed."
}

$jarName = "bangla-cold-storage-manager-1.0.0.jar"
$jarPath = Join-Path "target" $jarName
if (-not (Test-Path $jarPath)) {
    Write-Error "Expected Fat JAR not found at $jarPath"
}

# 3. Stage only the Fat JAR into a clean input folder for jpackage
$inputDir = "target\jpackage-input"
if (Test-Path $inputDir) {
    Remove-Item -Recurse -Force $inputDir
}
New-Item -ItemType Directory -Path $inputDir | Out-Null
Copy-Item $jarPath -Destination $inputDir

# 4. Clean previous output in dist\
$appName = "BanglaColdStorageManager"
$appDest = Join-Path "dist" $appName
if (Test-Path $appDest) {
    Write-Host "[2/3] Removing previous build at $appDest..." -ForegroundColor Yellow
    Remove-Item -Recurse -Force $appDest
}
if (-not (Test-Path "dist")) {
    New-Item -ItemType Directory -Path "dist" | Out-Null
}

# 5. Run jpackage to create the standalone Windows app-image
Write-Host "[3/3] Packaging standalone Windows .exe with jpackage..." -ForegroundColor Yellow
jpackage `
    --type app-image `
    --name $appName `
    --app-version "1.0.0" `
    --vendor "Bangla Cold Storage" `
    --input $inputDir `
    --main-jar $jarName `
    --main-class "com.coldstorage.ui.ColdStorageGUI" `
    --dest "dist"

if ($LASTEXITCODE -ne 0) {
    Write-Error "jpackage failed."
}

Write-Host ""
Write-Host "Build successful!" -ForegroundColor Green
Write-Host "Executable created at: dist\$appName\$appName.exe" -ForegroundColor Green
