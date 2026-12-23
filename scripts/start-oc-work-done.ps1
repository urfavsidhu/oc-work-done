param(
    [string]$JarPath = (Join-Path $PSScriptRoot '..\backend\target\oc-work-done-backend-0.1.0-SNAPSHOT.jar'),
    [string]$ModelPath = (Join-Path $PSScriptRoot '..\backend\models\modnet_photographic_portrait_matting.onnx')
)

$ErrorActionPreference = 'Stop'
$resolvedJar = [System.IO.Path]::GetFullPath($JarPath)
if (-not (Test-Path -LiteralPath $resolvedJar -PathType Leaf)) {
    throw "Application JAR not found: $resolvedJar. Run scripts\build-release.ps1 first."
}

$java = Get-Command java.exe -ErrorAction SilentlyContinue
if ($null -eq $java) { throw 'Java 25 is required. Install a Java 25 runtime and ensure java.exe is on PATH.' }
$versionInfo = [System.Diagnostics.ProcessStartInfo]::new()
$versionInfo.FileName = $java.Source
$versionInfo.Arguments = '-version'
$versionInfo.UseShellExecute = $false
$versionInfo.RedirectStandardError = $true
$versionInfo.RedirectStandardOutput = $true
$versionProcess = [System.Diagnostics.Process]::Start($versionInfo)
$javaVersion = $versionProcess.StandardError.ReadToEnd() + $versionProcess.StandardOutput.ReadToEnd()
$versionProcess.WaitForExit()
if ($javaVersion -notmatch 'version "25(?:\.|"|\+)') {
    throw "Java 25 is required. Detected: $($javaVersion.Trim())"
}

$baseUri = [Uri]'http://127.0.0.1:8080'
$healthUri = [Uri]::new($baseUri, '/api/health')
$toolsUri = [Uri]::new($baseUri, '/api/tools')
$existing = $false
try {
    $health = Invoke-RestMethod -Uri $healthUri -TimeoutSec 2
    $tools = Invoke-RestMethod -Uri $toolsUri -TimeoutSec 2
    $toolItems = if ($tools.tools) { $tools.tools } else { $tools }
    $existing = ($health.status -eq 'ok') -and (@($toolItems | Where-Object { $_.id -eq 'passport-photo-maker' }).Count -gt 0)
} catch {
    $existing = $false
}

if ($existing) {
    Start-Process $baseUri.AbsoluteUri
    Write-Output 'OC Work Done is already running; opened the existing instance.'
    exit 0
}

$listener = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if ($null -ne $listener) {
    throw 'Port 8080 is occupied by another application. Close it or free the port, then start OC Work Done again.'
}

$arguments = @('-jar', "`"$resolvedJar`"", '--spring.profiles.active=release')
if (Test-Path -LiteralPath $ModelPath -PathType Leaf) {
    $arguments += "--oc-work-done.background.model-path=`"$([System.IO.Path]::GetFullPath($ModelPath))`""
}
$workingDirectory = Split-Path -Parent $resolvedJar
$backend = Start-Process -FilePath $java.Source -ArgumentList $arguments -WorkingDirectory $workingDirectory -PassThru -NoNewWindow

try {
    $ready = $false
    for ($attempt = 0; $attempt -lt 60; $attempt++) {
        Start-Sleep -Milliseconds 500
        $backend.Refresh()
        if ($backend.HasExited) { throw "The backend exited during startup with code $($backend.ExitCode)." }
        try {
            $health = Invoke-RestMethod -Uri $healthUri -TimeoutSec 2
            if ($health.status -eq 'ok') { $ready = $true; break }
        } catch { }
    }
    if (-not $ready) { throw 'The backend did not become ready within 30 seconds.' }
    Start-Process $baseUri.AbsoluteUri
    Write-Output 'OC Work Done is running at http://127.0.0.1:8080. Keep this window open; press Ctrl+C here to stop it.'
    while ($true) {
        $backend.Refresh()
        if ($backend.HasExited) { break }
        Start-Sleep -Seconds 1
    }
} finally {
    $backend.Refresh()
    if (-not $backend.HasExited) {
        Write-Output 'Waiting for the Java backend to stop after the console interrupt...'
        if (-not $backend.WaitForExit(10000)) {
            Write-Warning 'The backend did not stop within 10 seconds. Check the Java process before launching another instance.'
        }
    }
}
