$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$manifest = Join-Path $root ".runtime\processes.json"
if (-not (Test-Path -LiteralPath $manifest)) {
    Write-Host "No existe un archivo de procesos activos."
    exit 0
}
$processes = Get-Content -Raw -LiteralPath $manifest | ConvertFrom-Json
foreach ($entry in $processes) {
    $process = Get-Process -Id $entry.ProcessId -ErrorAction SilentlyContinue
    if ($process) {
        Stop-Process -Id $process.Id -Force
        Write-Host "Detenido $($entry.Name) (PID $($entry.ProcessId))."
    }
}
Remove-Item -LiteralPath $manifest -Force
