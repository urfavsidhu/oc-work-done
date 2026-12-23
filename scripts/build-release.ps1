$ErrorActionPreference = 'Stop'
$repositoryRoot = Split-Path -Parent $PSScriptRoot
$java = Get-Command java.exe -ErrorAction SilentlyContinue
if ($null -eq $java) { throw 'Java 25 is required. Install a Java 25 JDK and ensure java.exe is on PATH.' }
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

Push-Location (Join-Path $repositoryRoot 'frontend')
try {
    & npm.cmd ci
    if ($LASTEXITCODE -ne 0) { throw "npm ci failed with exit code $LASTEXITCODE." }
    & npm.cmd run build
    if ($LASTEXITCODE -ne 0) { throw "Frontend build failed with exit code $LASTEXITCODE." }
} finally {
    Pop-Location
}

Push-Location (Join-Path $repositoryRoot 'backend')
try {
    & .\mvnw.cmd --batch-mode -Prelease clean verify
    if ($LASTEXITCODE -ne 0) { throw "Backend verification/package failed with exit code $LASTEXITCODE." }
} finally {
    Pop-Location
}

Write-Output "Release candidate JAR: $(Join-Path $repositoryRoot 'backend\target\oc-work-done-backend-0.1.0-SNAPSHOT.jar')"
