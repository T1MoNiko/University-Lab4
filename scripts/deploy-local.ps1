$ErrorActionPreference = "Stop"

$projectDir = Split-Path -Parent $PSScriptRoot
$deployDir = "C:\UniversityDeployment"
$jarSource = Join-Path $projectDir "target\lab1-1.0-SNAPSHOT.jar"

if (-not (Test-Path $jarSource)) {
    throw "JAR not found: $jarSource. Run mvn package first."
}

New-Item -ItemType Directory -Force -Path $deployDir | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $deployDir "config") | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $deployDir "backup") | Out-Null

$currentJar = Join-Path $deployDir "application.jar"
$backupJar = Join-Path $deployDir "backup\previous-application.jar"

if (Test-Path $currentJar) {
    Copy-Item $currentJar $backupJar -Force
}

Copy-Item $jarSource $currentJar -Force
Copy-Item (Join-Path $projectDir "config\dev.properties") (Join-Path $deployDir "config\dev.properties") -Force
Copy-Item (Join-Path $projectDir "config\test.properties") (Join-Path $deployDir "config\test.properties") -Force

Write-Host "Deployed to $deployDir"
