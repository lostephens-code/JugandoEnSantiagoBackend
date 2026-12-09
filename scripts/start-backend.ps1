$ErrorActionPreference = "Stop"

# Resolve the project from this script so it still works after moving folders.
$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$settings = Join-Path $root "maven-settings.xml"
$pom = Join-Path $root "pom.xml"

# The same table drives startup order, health checks and process cleanup.
$modules = @(
    @{ Name = "eureka"; Jar = "eureka-server\target\eureka-server-1.0.0.jar"; Port = 8761; Url = "http://localhost:8761/actuator/health" },
    @{ Name = "identity"; Jar = "identity-service\target\identity-service-1.0.0.jar"; Port = 8081; Url = "http://localhost:8081/api/health" },
    @{ Name = "learning"; Jar = "learning-service\target\learning-service-1.0.0.jar"; Port = 8082; Url = "http://localhost:8082/api/health" },
    @{ Name = "exploration"; Jar = "exploration-service\target\exploration-service-1.0.0.jar"; Port = 8083; Url = "http://localhost:8083/api/health" }
)

$databasePort = 9092

# Resolve a real JDK home before invoking Java or Maven. Oracle's Windows
# javapath shim can appear first on PATH and may point to an old JRE.
$jdkHomes = [System.Collections.Generic.List[string]]::new()
function Add-JdkHome([string]$CandidatePath) {
    if ([string]::IsNullOrWhiteSpace($CandidatePath)) { return }
    try { $resolvedHome = (Resolve-Path -LiteralPath $CandidatePath -ErrorAction Stop).Path } catch { return }
    $javaPath = Join-Path $resolvedHome "bin\java.exe"
    $javacPath = Join-Path $resolvedHome "bin\javac.exe"
    if ((Test-Path -LiteralPath $javaPath) -and (Test-Path -LiteralPath $javacPath) -and
        -not ($jdkHomes | Where-Object { $_ -ieq $resolvedHome })) {
        $jdkHomes.Add($resolvedHome)
    }
}

Add-JdkHome $env:JAVA_HOME

# If PATH points directly into a JDK's bin folder, retain that installation.
$pathJava = Get-Command java.exe -ErrorAction SilentlyContinue
if ($pathJava -and $pathJava.Source -and
    $pathJava.Source -notmatch '\\Common Files\\Oracle\\Java\\javapath\\') {
    Add-JdkHome (Split-Path (Split-Path $pathJava.Source -Parent) -Parent)
}

# Search the standard Windows installation folders for common JDK vendors.
$programFilesRoots = @($env:ProgramFiles, ${env:ProgramFiles(x86)}) | Where-Object { $_ }
foreach ($programFilesRoot in $programFilesRoots) {
    foreach ($vendorFolder in @("Java", "Eclipse Adoptium", "Microsoft", "Amazon Corretto", "Zulu")) {
        $vendorPath = Join-Path $programFilesRoot $vendorFolder
        if (Test-Path -LiteralPath $vendorPath) {
            Get-ChildItem -LiteralPath $vendorPath -Directory -ErrorAction SilentlyContinue |
                ForEach-Object { Add-JdkHome $_.FullName }
        }
    }
}

$java = $null
$javac = $null
$javaHome = $null
$javaVersionText = $null
$javaMajor = 0
function Get-JavaVersionText([string]$ExecutablePath) {
    # java.exe writes its version to stderr; capture it without PowerShell
    # treating that expected output as a terminating native-command error.
    $startInfo = New-Object System.Diagnostics.ProcessStartInfo
    $startInfo.FileName = $ExecutablePath
    $startInfo.Arguments = "-version"
    $startInfo.UseShellExecute = $false
    $startInfo.RedirectStandardOutput = $true
    $startInfo.RedirectStandardError = $true
    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = $startInfo
    [void]$process.Start()
    $stdout = $process.StandardOutput.ReadToEnd()
    $stderr = $process.StandardError.ReadToEnd()
    $process.WaitForExit()
    return ($stdout + $stderr)
}

foreach ($candidateHome in $jdkHomes) {
    $candidateJava = Join-Path $candidateHome "bin\java.exe"
    $candidateVersionText = Get-JavaVersionText $candidateJava
    $candidateVersion = [regex]::Match($candidateVersionText, 'version\s+"(?<major>\d+)')
    if ($candidateVersion.Success -and [int]$candidateVersion.Groups["major"].Value -ge 21) {
        $javaHome = $candidateHome
        $java = $candidateJava
        $javac = Join-Path $candidateHome "bin\javac.exe"
        $javaVersionText = $candidateVersionText.Trim()
        $javaMajor = [int]$candidateVersion.Groups["major"].Value
        break
    }
}
if (-not $java) {
    throw "No se encontró un JDK 21 o posterior. Instala un JDK (no solo JRE) o configura JAVA_HOME con su carpeta."
}

# Make Maven and child services use the same JDK that passed the check.
$env:JAVA_HOME = $javaHome
$env:Path = (Join-Path $javaHome "bin") + ";" + $env:Path

# Check sockets directly so the preflight also works where Windows TCP cmdlets are unavailable.
function Test-PortListening([int]$Port) {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $pending = $client.BeginConnect("127.0.0.1", $Port, $null, $null)
        if (-not $pending.AsyncWaitHandle.WaitOne(750, $false)) { return $false }
        $client.EndConnect($pending)
        return $true
    } catch {
        $socketError = $_.Exception.InnerException
        if ($socketError -is [System.Net.Sockets.SocketException] -and
            $socketError.SocketErrorCode -eq [System.Net.Sockets.SocketError]::AccessDenied) {
            $script:portCheckWasDenied = $true
        }
        return $false
    } finally {
        $client.Close()
    }
}

# If this project is already serving all health endpoints, do not rebuild jars in use.
$allServicesReady = $true
foreach ($module in $modules) {
    try {
        $health = Invoke-RestMethod -Uri $module.Url -TimeoutSec 2
        if ($health.status -ne "UP") { $allServicesReady = $false }
    } catch {
        $allServicesReady = $false
    }
}
if (-not (Test-PortListening $databasePort)) {
    $allServicesReady = $false
}
if ($allServicesReady) {
    Write-Host "H2, Eureka y los tres microservicios ya están activos."
    exit 0
}


# Refuse to rebuild while one of the required ports is held by another process.
$script:portCheckWasDenied = $false
$occupiedPorts = @()
foreach ($port in (@($modules | ForEach-Object { $_.Port }) + $databasePort)) {
    if (Test-PortListening $port) { $occupiedPorts += $port }
}
if ($script:portCheckWasDenied) {
    throw "Windows bloqueó la comprobación de puertos locales. No se modificaron los JAR; ejecuta el lanzador en una sesión con acceso TCP local y verifica los puertos 8761, 8081, 8082, 8083 y 9092."
}
if ($occupiedPorts.Count -gt 0) {
    throw "Hay puertos del backend ocupados: $($occupiedPorts -join ', '). Ejecuta stop-backend.cmd si son procesos de este proyecto o libera esos puertos antes de iniciar."
}

# A previous version may have started a JAR without writing processes.json.
$jarPaths = @($modules | ForEach-Object { Join-Path $root $_.Jar })
$runningProjectJars = @()
try {
    $javaProcesses = Get-CimInstance Win32_Process -ErrorAction Stop |
        Where-Object { $_.Name -in @("java.exe", "javaw.exe") -and $_.CommandLine }
    foreach ($process in $javaProcesses) {
        foreach ($jarPath in $jarPaths) {
            if ($process.CommandLine.IndexOf($jarPath, [System.StringComparison]::OrdinalIgnoreCase) -ge 0) {
                $runningProjectJars += $process.ProcessId
                break
            }
        }
    }
} catch {
    # Port checks above still prevent replacing a service that owns its port.
}
if ($runningProjectJars.Count -gt 0) {
    throw "Hay procesos Java antiguos del backend activos (PID: $($runningProjectJars -join ', ')). Ejecuta stop-backend.cmd y luego vuelve a iniciar."
}

# Validate the required Maven installation before generating jars.
$mavenCommand = Get-Command mvn.cmd -ErrorAction SilentlyContinue
if (-not $mavenCommand) { $mavenCommand = Get-Command mvn -ErrorAction SilentlyContinue }
if (-not $mavenCommand) { throw "No se encontró Maven. Instala Maven 3.9.6 o posterior y agrega mvn al PATH." }
$maven = if ($mavenCommand.Source) { $mavenCommand.Source } else { $mavenCommand.Name }
$mavenVersionText = "Ruta Maven: $maven"
$mavenVersion = [regex]::Match($maven, 'apache-maven-(?<version>\d+\.\d+\.\d+)', [System.Text.RegularExpressions.RegexOptions]::IgnoreCase)
if (-not $mavenVersion.Success) {
    $previousErrorActionPreference = $ErrorActionPreference
    try {
        $ErrorActionPreference = "Continue"
        $mavenVersionText = (& $maven --version 2>&1 | Out-String)
    } finally {
        $ErrorActionPreference = $previousErrorActionPreference
    }
    $mavenVersion = [regex]::Match($mavenVersionText, 'Apache Maven\s+(?<version>\d+\.\d+\.\d+)')
}
if (-not $mavenVersion.Success -or [version]$mavenVersion.Groups["version"].Value -lt [version]"3.9.6") {
    throw "Se requiere Maven 3.9.6 o posterior. Maven detectado: $($mavenVersionText.Trim())"
}
if (-not (Test-Path -LiteralPath $settings)) { throw "No se encuentra maven-settings.xml en $root." }
if (-not (Test-Path -LiteralPath $pom)) { throw "No se encuentra pom.xml en $root." }

Write-Host "JDK $javaMajor en $javaHome ($javaVersionText)"
Write-Host "Maven $($mavenVersion.Groups['version'].Value)"
# Maven clean cannot remove generated files marked read-only, so clear only module target outputs.
$targetFolders = @((Join-Path $root "shared-kernel\target")) + @($modules | ForEach-Object {
    Split-Path (Join-Path $root $_.Jar) -Parent
})
foreach ($targetFolder in $targetFolders) {
    if (-not (Test-Path -LiteralPath $targetFolder)) { continue }
    $resolvedTarget = (Resolve-Path -LiteralPath $targetFolder).Path
    if (-not $resolvedTarget.StartsWith($root.TrimEnd('\') + '\', [System.StringComparison]::OrdinalIgnoreCase)) {
        throw "La ruta de artefactos salió del backend: $resolvedTarget"
    }
    Get-ChildItem -LiteralPath $resolvedTarget -File -Recurse -Force -ErrorAction SilentlyContinue |
        Where-Object { $_.IsReadOnly } |
        ForEach-Object { $_.IsReadOnly = $false }
}
Write-Host "Compilando los servicios en $root ..."
$previousErrorActionPreference = $ErrorActionPreference
try {
    $ErrorActionPreference = "Continue"
    & $maven -s $settings -B -ntp -f $pom clean -DskipTests package
    $mavenExitCode = $LASTEXITCODE
} finally {
    $ErrorActionPreference = $previousErrorActionPreference
}
if ($mavenExitCode -ne 0) { throw "No se pudieron empaquetar los servicios. Revisa la salida de Maven." }

$runtime = Join-Path $root ".runtime"
$logs = Join-Path $runtime "logs"
$data = Join-Path $root "data"
New-Item -ItemType Directory -Force -Path $logs, $data | Out-Null
$started = [System.Collections.Generic.List[object]]::new()
$manifest = Join-Path $runtime "processes.json"

try {
    $h2Repository = Join-Path $env:USERPROFILE ".m2\repository\com\h2database\h2"
    $h2Jar = Get-ChildItem -LiteralPath $h2Repository -Directory -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -match '^\d+(\.\d+)+$' } |
        Sort-Object { [version]$_.Name } -Descending |
        ForEach-Object { Join-Path $_.FullName ("h2-" + $_.Name + ".jar") } |
        Where-Object { Test-Path -LiteralPath $_ } |
        Select-Object -First 1
    if (-not $h2Jar) { throw "No se encontró H2 en $h2Repository. Ejecuta la compilación Maven para descargar sus dependencias." }

    $h2Stdout = Join-Path $logs "h2.out.log"
    $h2Stderr = Join-Path $logs "h2.err.log"
    $h2Arguments = "-cp `"$h2Jar`" org.h2.tools.Server -tcp -tcpPort $databasePort -baseDir `"$data`" -ifNotExists"
    $h2Process = Start-Process -FilePath $java -ArgumentList $h2Arguments -WorkingDirectory $root -WindowStyle Hidden -PassThru -RedirectStandardOutput $h2Stdout -RedirectStandardError $h2Stderr
    $started.Add([pscustomobject]@{ Name = "h2"; ProcessId = $h2Process.Id; JarPath = $h2Jar; StartTime = $h2Process.StartTime.ToString("o") })
    $h2Ready = $false
    for ($attempt = 0; $attempt -lt 30; $attempt++) {
        Start-Sleep -Seconds 1
        $h2Process.Refresh()
        if ($h2Process.HasExited) { break }
        if (Test-PortListening $databasePort) { $h2Ready = $true; break }
    }
    if (-not $h2Ready) { throw "H2 no abrió el puerto $databasePort. Revisa $h2Stdout y $h2Stderr." }
    Write-Host "H2 listo en 127.0.0.1:$databasePort"

    foreach ($module in $modules) {
        $jar = Join-Path $root $module.Jar
        if (-not (Test-Path -LiteralPath $jar)) { throw "No se generó el jar esperado: $jar" }

        $stdout = Join-Path $logs ($module.Name + ".out.log")
        $stderr = Join-Path $logs ($module.Name + ".err.log")
        # Quote the jar path so project folders with spaces work on Windows.
        $arguments = "-jar " + '"' + $jar + '"'
        $process = Start-Process -FilePath $java -ArgumentList $arguments -WorkingDirectory $root -WindowStyle Hidden -PassThru -RedirectStandardOutput $stdout -RedirectStandardError $stderr
        $entry = [pscustomobject]@{ Name = $module.Name; ProcessId = $process.Id; JarPath = $jar; StartTime = $process.StartTime.ToString("o") }
        $started.Add($entry)

        $ready = $false
        for ($attempt = 0; $attempt -lt 90; $attempt++) {
            Start-Sleep -Seconds 2
            $process.Refresh()
            if ($process.HasExited) { break }
            try {
                $response = Invoke-RestMethod -Uri $module.Url -TimeoutSec 3
                if ($response.status -eq "UP") { $ready = $true; break }
            } catch {
                # The service is still starting. The next health probe may succeed.
            }
        }
        if (-not $ready) { throw "$($module.Name) no respondió en $($module.Url). Revisa $stdout y $stderr." }
        Write-Host "$($module.Name) listo en $($module.Url)"
    }

    $started | ConvertTo-Json -Depth 3 | Set-Content -LiteralPath $manifest -Encoding utf8
    Write-Host "Backend listo. Ejecuta stop-backend.cmd para detenerlo."
} catch {
    # Stop earlier services if startup fails partway through.
    foreach ($entry in $started) {
        Stop-Process -Id $entry.ProcessId -Force -ErrorAction SilentlyContinue
    }
    Remove-Item -LiteralPath $manifest -Force -ErrorAction SilentlyContinue
    throw
}

