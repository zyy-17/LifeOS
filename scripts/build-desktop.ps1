param(
    [switch]$SkipTests,
    [string]$Version = "1.0.0"
)

$ErrorActionPreference = "Stop"

$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$FrontendDir = Join-Path $ProjectRoot "frontend"
$BackendDir = Join-Path $ProjectRoot "backend"
$ReleaseDir = Join-Path $ProjectRoot "release"
$WorkTempDir = Join-Path $ReleaseDir "_build_tmp"
$IconPath = Join-Path $PSScriptRoot "assets\lifeos.ico"

# Keep all temporary files on the project drive (never spill onto C: drive)
New-Item -ItemType Directory -Force -Path $WorkTempDir | Out-Null
$env:TEMP = $WorkTempDir
$env:TMP = $WorkTempDir

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  LifeOS Windows Desktop Portable Build" -ForegroundColor Cyan
Write-Host "  Version: $Version" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# 0. Verify required JDK tools
foreach ($tool in @("jlink", "jpackage", "jar", "mvn", "pnpm")) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        throw "Required tool '$tool' not found in PATH."
    }
}
if (-not (Test-Path $IconPath)) {
    throw "Desktop icon not found at $IconPath"
}

# 1. Build frontend production assets
Write-Host "`n[1/5] Type-checking and building Vue 3 frontend..." -ForegroundColor Yellow
Push-Location $FrontendDir
try {
    & pnpm run type-check
    if ($LASTEXITCODE -ne 0) { throw "Frontend type-check failed." }
    & pnpm run build
    if ($LASTEXITCODE -ne 0) { throw "Frontend build failed." }
} finally {
    Pop-Location
}

# 2. Run backend tests (unless skipped) and package desktop fat JAR with embedded frontend
Write-Host "`n[2/5] Packaging Spring Boot backend with embedded frontend (-Pdesktop)..." -ForegroundColor Yellow
Push-Location $BackendDir
try {
    if (-not $SkipTests) {
        & mvn -B test
        if ($LASTEXITCODE -ne 0) { throw "Backend integration tests failed." }
    }
    & mvn -B -Pdesktop "-DskipTests" clean package
    if ($LASTEXITCODE -ne 0) { throw "Backend desktop package failed." }
} finally {
    Pop-Location
}

$JarPath = Join-Path $BackendDir "target\lifeos-backend-$Version.jar"
if (-not (Test-Path $JarPath)) {
    throw "Expected JAR not found at $JarPath"
}

# Security & completeness audit on the built JAR
Write-Host "`n[3/5] Auditing JAR contents (embedded frontend + zero local secrets)..." -ForegroundColor Yellow
$jarEntries = & jar tf $JarPath
if (-not ($jarEntries -contains "BOOT-INF/classes/static/index.html")) {
    throw "Audit failed: BOOT-INF/classes/static/index.html is missing from JAR!"
}
if (($jarEntries -contains "BOOT-INF/classes/application-local.yml") -or ($jarEntries -contains "BOOT-INF/classes/application-local.properties")) {
    throw "Security audit failed: local secret config file leaked into desktop JAR!"
}
Write-Host "  OK: Frontend static bundle verified; no local secret config in JAR." -ForegroundColor Green

# 4. Build trimmed JRE via jlink and portable app-image via jpackage
Write-Host "`n[4/5] Building trimmed JRE (jlink) and LifeOS.exe (jpackage)..." -ForegroundColor Yellow
$RuntimeDir = Join-Path $WorkTempDir "runtime"
$InputDir = Join-Path $WorkTempDir "input"
$JpkgTempDir = Join-Path $WorkTempDir "jpackage-tmp"
$AppOutDir = Join-Path $ReleaseDir "LifeOS"
$ZipOutPath = Join-Path $ReleaseDir "LifeOS-V$Version-win-x64-portable.zip"

foreach ($p in @($RuntimeDir, $InputDir, $JpkgTempDir, $AppOutDir)) {
    if (Test-Path $p) { Remove-Item -Recurse -Force $p }
}
if (Test-Path $ZipOutPath) { Remove-Item -Force $ZipOutPath }

New-Item -ItemType Directory -Force -Path $InputDir | Out-Null
Copy-Item $JarPath (Join-Path $InputDir "lifeos-backend.jar")

$Modules = @(
    "java.base",
    "java.compiler",
    "java.desktop",
    "java.instrument",
    "java.logging",
    "java.management",
    "java.naming",
    "java.net.http",
    "java.prefs",
    "java.rmi",
    "java.scripting",
    "java.security.jgss",
    "java.security.sasl",
    "java.sql",
    "java.transaction.xa",
    "java.xml",
    "jdk.charsets",
    "jdk.crypto.cryptoki",
    "jdk.crypto.ec",
    "jdk.localedata",
    "jdk.management",
    "jdk.naming.dns",
    "jdk.unsupported",
    "jdk.zipfs"
) -join ","

& jlink `
    --add-modules $Modules `
    --strip-debug `
    --no-man-pages `
    --no-header-files `
    --compress=zip-6 `
    --output $RuntimeDir
if ($LASTEXITCODE -ne 0) { throw "jlink failed." }

& jpackage `
    --type app-image `
    --name "LifeOS" `
    --app-version $Version `
    --vendor "LifeOS" `
    --description "LifeOS Personal Life Management System" `
    --icon $IconPath `
    --runtime-image $RuntimeDir `
    --input $InputDir `
    --main-jar "lifeos-backend.jar" `
    --dest $ReleaseDir `
    --temp $JpkgTempDir `
    --java-options "-Dfile.encoding=UTF-8" `
    --java-options "-Dlifeos.desktop=true" `
    --java-options "-Dlifeos.app.dir=`$APPDIR/.." `
    --java-options "-Xms64m" `
    --java-options "-Xmx512m"
if ($LASTEXITCODE -ne 0) { throw "jpackage failed." }

# Add portable config template & quick guide beside LifeOS.exe
$ConfigDir = Join-Path $AppOutDir "config"
New-Item -ItemType Directory -Force -Path $ConfigDir | Out-Null
Copy-Item (Join-Path $PSScriptRoot "assets\application-override.yml.example") (Join-Path $ConfigDir "application-override.yml.example") -Force
Copy-Item (Join-Path $PSScriptRoot "assets\README-portable.txt") (Join-Path $AppOutDir "README-portable.txt") -Force

# 5. Compress portable ZIP archive and clean temp build folder
Write-Host "`n[5/5] Creating portable ZIP archive..." -ForegroundColor Yellow
Compress-Archive -Path $AppOutDir -DestinationPath $ZipOutPath -CompressionLevel Optimal
Remove-Item -Recurse -Force $WorkTempDir

$exeSize = [Math]::Round((Get-Item (Join-Path $AppOutDir "LifeOS.exe")).Length / 1KB, 1)
$dirSizeMb = [Math]::Round(((Get-ChildItem $AppOutDir -Recurse -File | Measure-Object Length -Sum).Sum / 1MB), 1)
$zipSizeMb = [Math]::Round((Get-Item $ZipOutPath).Length / 1MB, 1)

Write-Host "`n========================================" -ForegroundColor Green
Write-Host "  BUILD SUCCEEDED!" -ForegroundColor Green
Write-Host "  Portable App : $AppOutDir\LifeOS.exe ($exeSize KB, folder $dirSizeMb MB)" -ForegroundColor Green
Write-Host "  Portable ZIP : $ZipOutPath ($zipSizeMb MB)" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
