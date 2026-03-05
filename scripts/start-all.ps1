param(
    [switch]$SkipInstall,
    [switch]$UseMavenWrapper
)

$ErrorActionPreference = 'Stop'
$scriptDir = 'd:\Project\scripts'
$backendScript = Join-Path $scriptDir 'start-backend.ps1'
$frontendScript = Join-Path $scriptDir 'start-frontend.ps1'

if (-not (Test-Path $backendScript)) {
    throw "Missing script: $backendScript"
}
if (-not (Test-Path $frontendScript)) {
    throw "Missing script: $frontendScript"
}

$backendArgs = @('-NoExit', '-ExecutionPolicy', 'Bypass', '-File', $backendScript)
if ($UseMavenWrapper) { $backendArgs += '-UseMavenWrapper' }

$frontendArgs = @('-NoExit', '-ExecutionPolicy', 'Bypass', '-File', $frontendScript)
if ($SkipInstall) { $frontendArgs += '-SkipInstall' }

Write-Host 'Starting backend in a new PowerShell window...' -ForegroundColor Green
Start-Process powershell -ArgumentList $backendArgs

Start-Sleep -Seconds 2

Write-Host 'Starting frontend in a new PowerShell window...' -ForegroundColor Green
Start-Process powershell -ArgumentList $frontendArgs

Write-Host ''
Write-Host 'Done. Access frontend at: http://localhost:5173' -ForegroundColor Yellow
Write-Host 'Backend runs at: http://localhost:8080' -ForegroundColor Yellow
