$ErrorActionPreference = 'Stop'
$repositoryRoot = Split-Path -Parent $PSScriptRoot
$outputDirectory = Join-Path $repositoryRoot 'artifacts\oc-work-done-windows-preview'
$resolvedRoot = [System.IO.Path]::GetFullPath($repositoryRoot).TrimEnd('\') + '\'
$resolvedOutput = [System.IO.Path]::GetFullPath($outputDirectory)
if (-not $resolvedOutput.StartsWith($resolvedRoot, [System.StringComparison]::OrdinalIgnoreCase)) {
    throw "Refusing to write distribution outside the repository: $resolvedOutput"
}

& (Join-Path $PSScriptRoot 'build-release.ps1')
if ($LASTEXITCODE -ne 0) { throw "Release build failed with exit code $LASTEXITCODE." }

if (Test-Path -LiteralPath $outputDirectory) {
    Remove-Item -LiteralPath $outputDirectory -Recurse -Force
}
New-Item -ItemType Directory -Path $outputDirectory -Force | Out-Null
Copy-Item -LiteralPath (Join-Path $repositoryRoot 'backend\target\oc-work-done-backend-0.1.0-SNAPSHOT.jar') -Destination (Join-Path $outputDirectory 'OCWorkDone.jar')
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'Start-OC-Work-Done.cmd') -Destination $outputDirectory
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'start-oc-work-done.ps1') -Destination $outputDirectory
foreach ($document in @('INSTALLATION.md', 'USER_GUIDE.md', 'TROUBLESHOOTING.md', 'RELEASE_NOTES.md', 'DEPENDENCY_LICENSES.md')) {
    Copy-Item -LiteralPath (Join-Path $repositoryRoot "docs\$document") -Destination $outputDirectory
}

Write-Output "Windows preview distribution assembled at $outputDirectory"
Write-Output 'No Java runtime or AI model is bundled. See INSTALLATION.md for prerequisites and limitations.'
