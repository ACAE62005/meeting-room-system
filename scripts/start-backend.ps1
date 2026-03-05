param(
    [switch]$UseMavenWrapper
)

$ErrorActionPreference = 'Stop'
$backendDir = 'd:\Project\meeting-room-backend'

if (-not (Test-Path $backendDir)) {
    throw "Backend directory not found: $backendDir"
}

Set-Location $backendDir

$mvnwPath = Join-Path $backendDir 'mvnw.cmd'
if ($UseMavenWrapper -or (Test-Path $mvnwPath)) {
    if (-not (Test-Path $mvnwPath)) {
        throw "mvnw.cmd not found in backend directory."
    }
    Write-Host "Starting backend with Maven Wrapper..." -ForegroundColor Cyan
    & $mvnwPath spring-boot:run
    exit $LASTEXITCODE
}

if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    throw "Maven command not found. Install Maven or add mvnw.cmd to backend directory."
}

Write-Host "Starting backend with Maven..." -ForegroundColor Cyan
mvn spring-boot:run
exit $LASTEXITCODE
