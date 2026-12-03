$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$settings = Join-Path $root "maven-settings.xml"
$maven = (Get-Command mvn.cmd -ErrorAction SilentlyContinue).Source
if (-not $maven) { $maven = "mvn" }
$java = $null
if ($env:JAVA_HOME) { $java = Join-Path $env:JAVA_HOME "bin\java.exe" }
if (-not $java) { $java = (Get-Command java.exe -ErrorAction SilentlyContinue).Source }
if (-not $java) { throw "Define JAVA_HOME o agrega java.exe al PATH." }

& $maven -s $settings -B -ntp -f (Join-Path $root "pom.xml") -DskipTests package
if ($LASTEXITCODE -ne 0) { throw "No se pudieron empaquetar los servicios." }

$runtime = Join-Path $root ".runtime"
$logs = Join-Path $runtime "logs"
New-Item -ItemType Directory -Force -Path $logs | Out-Null
$modules = @(
    @{ Name = "eureka"; Jar = "eureka-server\target\eureka-server-1.0.0.jar"; Url = "http://localhost:8761/actuator/health" },
    @{ Name = "identity"; Jar = "identity-service\target\identity-service-1.0.0.jar"; Url = "http://localhost:8081/api/health" },
    @{ Name = "learning"; Jar = "learning-service\target\learning-service-1.0.0.jar"; Url = "http://localhost:8082/api/health" },
    @{ Name = "exploration"; Jar = "exploration-service\target\exploration-service-1.0.0.jar"; Url = "http://localhost:8083/api/health" }
)
$started = [System.Collections.Generic.List[object]]::new()
foreach ($module in $modules) {
    $jar = Join-Path $root $module.Jar
    $arguments = @("-jar", $jar)
    $process = Start-Process -FilePath $java -ArgumentList $arguments -WorkingDirectory $root -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $logs ($module.Name + ".out.log")) -RedirectStandardError (Join-Path $logs ($module.Name + ".err.log"))
    $started.Add([pscustomobject]@{ Name = $module.Name; ProcessId = $process.Id })
    $ready = $false
    for ($attempt = 0; $attempt -lt 90; $attempt++) {
        Start-Sleep -Seconds 2
        try {
            $response = Invoke-RestMethod -Uri $module.Url -TimeoutSec 3
            if ($response.status -eq "UP") { $ready = $true; break }
        } catch { }
        if ($process.HasExited) { break }
    }
    if (-not $ready) {
        $started | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $runtime "processes.json") -Encoding utf8
        throw "$($module.Name) no respondió en $($module.Url). Revisa los logs en $logs."
    }
    Write-Host "$($module.Name) listo en $($module.Url)"
}
$started | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $runtime "processes.json") -Encoding utf8
Write-Host "Backend listo. Ejecuta scripts\stop-backend.ps1 para detenerlo."

