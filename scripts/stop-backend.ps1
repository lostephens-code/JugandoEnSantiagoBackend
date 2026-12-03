$ErrorActionPreference = "Stop"
$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$manifest = Join-Path $root ".runtime\processes.json"
$stopped = [System.Collections.Generic.HashSet[int]]::new()

# Stop processes recorded by the current launcher only if their command line still matches.
if (Test-Path -LiteralPath $manifest) {
    $processes = Get-Content -Raw -LiteralPath $manifest | ConvertFrom-Json
    foreach ($entry in $processes) {
        $process = Get-CimInstance Win32_Process -Filter "ProcessId = $($entry.ProcessId)" -ErrorAction SilentlyContinue
        $jarPath = $entry.JarPath
        if ($process -and $jarPath -and $process.CommandLine -and
            $process.CommandLine.IndexOf($jarPath, [System.StringComparison]::OrdinalIgnoreCase) -ge 0) {
            Stop-Process -Id $entry.ProcessId -Force
            [void]$stopped.Add([int]$entry.ProcessId)
            Write-Host "Detenido $($entry.Name) (PID $($entry.ProcessId))."
        }
    }
}

# Also recover services left by older launcher versions with no process manifest.
$moduleJars = @(
    (Join-Path $root "eureka-server\target\eureka-server-1.0.0.jar"),
    (Join-Path $root "identity-service\target\identity-service-1.0.0.jar"),
    (Join-Path $root "learning-service\target\learning-service-1.0.0.jar"),
    (Join-Path $root "exploration-service\target\exploration-service-1.0.0.jar")
)
$javaProcesses = Get-CimInstance Win32_Process -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -in @("java.exe", "javaw.exe") -and $_.CommandLine }
foreach ($process in $javaProcesses) {
    if ($stopped.Contains([int]$process.ProcessId)) { continue }
    foreach ($jarPath in $moduleJars) {
        if ($process.CommandLine.IndexOf($jarPath, [System.StringComparison]::OrdinalIgnoreCase) -ge 0) {
            Stop-Process -Id $process.ProcessId -Force
            Write-Host "Detenido servicio anterior (PID $($process.ProcessId))."
            break
        }
    }
}
Remove-Item -LiteralPath $manifest -Force -ErrorAction SilentlyContinue

