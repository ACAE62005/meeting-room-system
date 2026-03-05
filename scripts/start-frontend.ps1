param(
    [switch]$SkipInstall
)

$ErrorActionPreference = 'Stop'
$frontendDir = 'd:\Project\meeting-room-frontend'

if (-not (Test-Path $frontendDir)) {
    throw "Frontend directory not found: $frontendDir"
}

if (-not (Get-Command npm -ErrorAction SilentlyContinue)) {
    throw "npm command not found. Please install Node.js LTS."
}

Set-Location $frontendDir

if (-not $SkipInstall -and -not (Test-Path (Join-Path $frontendDir 'node_modules'))) {
    Write-Host "Installing frontend dependencies..." -ForegroundColor Cyan
    npm install
    if ($LASTEXITCODE -ne 0) {
        throw "npm install failed."
    }
}

Write-Host "Starting frontend (Vite)..." -ForegroundColor Cyan
npm run dev
exit $LASTEXITCODE
