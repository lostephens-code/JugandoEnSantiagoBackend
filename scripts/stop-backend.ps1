$ErrorActionPreference = "Stop"
$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$manifest = Join-Path $root ".runtime\processes.json"
$stopped = [System.Collections.Generic.HashSet[int]]::new()

# Stop launcher-owned processes in reverse startup order.
if (Test-Path -LiteralPath $manifest) {
    $processes = @(Get-Content -Raw -LiteralPath $manifest | ConvertFrom-Json)
    for ($index = $processes.Count - 1; $index -ge 0; $index--) {
        $entry = $processes[$index]
        try { $process = Get-CimInstance Win32_Process -Filter "ProcessId = $($entry.ProcessId)" -ErrorAction Stop } catch { $process = $null }
        $jarPath = $entry.JarPath
        $matchesLauncher = $process -and $jarPath -and $process.CommandLine -and
            $process.CommandLine.IndexOf($jarPath, [System.StringComparison]::OrdinalIgnoreCase) -ge 0
        if (-not $matchesLauncher -and $entry.StartTime) {
            $localProcess = Get-Process -Id $entry.ProcessId -ErrorAction SilentlyContinue
            if ($localProcess -and $localProcess.ProcessName -in @("java", "javaw")) {
                $expectedStart = [datetime]::Parse($entry.StartTime).ToUniversalTime().Ticks
                $actualStart = $localProcess.StartTime.ToUniversalTime().Ticks
                $matchesLauncher = $expectedStart -eq $actualStart
            }
        }
        if ($matchesLauncher) {
            Stop-Process -Id $entry.ProcessId -Force
            [void]$stopped.Add([int]$entry.ProcessId)
            Write-Host "Detenido $($entry.Name) (PID $($entry.ProcessId))."
        }
    }
}

# Recover services left by a previous launcher without a process manifest.
$moduleJars = @(
    (Join-Path $root "eureka-server\target\eureka-server-1.0.0.jar"),
    (Join-Path $root "identity-service\target\identity-service-1.0.0.jar"),
    (Join-Path $root "learning-service\target\learning-service-1.0.0.jar"),
    (Join-Path $root "exploration-service\target\exploration-service-1.0.0.jar")
)
try {
    $javaProcesses = Get-CimInstance Win32_Process -ErrorAction Stop |
        Where-Object { $_.Name -in @("java.exe", "javaw.exe") -and $_.CommandLine }
} catch {
    $javaProcesses = @()
}
foreach ($process in $javaProcesses) {
    if ($stopped.Contains([int]$process.ProcessId)) { continue }
    $h2DataPath = Join-Path $root "data"
    if ($process.CommandLine.IndexOf("org.h2.tools.Server", [System.StringComparison]::OrdinalIgnoreCase) -ge 0 -and
        $process.CommandLine.IndexOf("-tcpPort 9092", [System.StringComparison]::OrdinalIgnoreCase) -ge 0 -and
        $process.CommandLine.IndexOf($h2DataPath, [System.StringComparison]::OrdinalIgnoreCase) -ge 0) {
        Stop-Process -Id $process.ProcessId -Force
        Write-Host "Detenido H2 local (PID $($process.ProcessId))."
        continue
    }
    foreach ($jarPath in $moduleJars) {
        if ($process.CommandLine.IndexOf($jarPath, [System.StringComparison]::OrdinalIgnoreCase) -ge 0) {
            Stop-Process -Id $process.ProcessId -Force
            Write-Host "Detenido servicio anterior (PID $($process.ProcessId))."
            break
        }
    }
}
Remove-Item -LiteralPath $manifest -Force -ErrorAction SilentlyContinue