$ErrorActionPreference = "Stop"

$deployDir = "C:\UniversityDeployment"
$currentJar = Join-Path $deployDir "application.jar"
$backupJar = Join-Path $deployDir "backup\previous-application.jar"

if (-not (Test-Path $backupJar)) {
    throw "Backup JAR not found: $backupJar"
}

Copy-Item $backupJar $currentJar -Force
Write-Host "Rollback completed: previous-application.jar restored"
