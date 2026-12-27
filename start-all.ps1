# One-click launcher for VigilanceAI (MS2 -> MS3 -> MS1 -> Angular UI)
# Prerequisites: MySQL (port 3307) and Ollama (with nomic-embed-text) must already be running.

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path

# Check .env for GEMINI_API_KEY
$envFile = Join-Path $root "vigilance-agent-service\.env"
if (-not (Test-Path $envFile)) {
    Write-Host "[WARN] Missing vigilance-agent-service\.env file! Copy .env.example and set GEMINI_API_KEY." -ForegroundColor Yellow
}

Write-Host "Starting VigilanceAI services from $root..." -ForegroundColor Cyan

# 1. MS2 — Data MCP & REST Server (9090)
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$root'; `$Host.UI.RawUI.WindowTitle='VigilanceAI MS2 (9090)'; mvn -f vigilance-data-service\pom.xml spring-boot:run"
Write-Host "  [1/4] Launched MS2 (Data MCP & REST — port 9090)" -ForegroundColor Green

# 2. MS3 — RAG MCP Server (9091)
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$root'; `$Host.UI.RawUI.WindowTitle='VigilanceAI MS3 (9091)'; mvn -f vigilance-rag-service\pom.xml spring-boot:run"
Write-Host "  [2/4] Launched MS3 (RAG MCP Server — port 9091)" -ForegroundColor Green

Write-Host "  Waiting 12s for MS2 & MS3 MCP servers to boot before starting MS1..." -ForegroundColor DarkGray
Start-Sleep -Seconds 12

# 3. MS1 — Agent Client (8080)
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$root'; `$Host.UI.RawUI.WindowTitle='VigilanceAI MS1 (8080)'; mvn -f vigilance-agent-service\pom.xml spring-boot:run"
Write-Host "  [3/4] Launched MS1 (Agent Client — port 8080)" -ForegroundColor Green

# 4. Angular UI (4200)
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$root\vigilance-ui'; `$Host.UI.RawUI.WindowTitle='VigilanceAI UI (4200)'; npm start"
Write-Host "  [4/4] Launched Angular UI (port 4200)" -ForegroundColor Green

Write-Host ""
Write-Host "All services launching! Open http://localhost:4200 once Angular finishes compiling." -ForegroundColor Cyan
