param([string]$OutputDirectory = 'backend\output\a4-preview')
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $repoRoot 'backend'
$outputPath = if ([System.IO.Path]::IsPathRooted($OutputDirectory)) {
    [System.IO.Path]::GetFullPath($OutputDirectory)
} else {
    [System.IO.Path]::GetFullPath((Join-Path $repoRoot $OutputDirectory))
}
if (Test-Path -LiteralPath $outputPath) { throw "Refusing to overwrite existing preview directory: $outputPath" }
if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    throw 'Set JAVA_HOME to a Java 25 JDK before running this script.'
}
$maven = Join-Path $backend 'mvnw.cmd'
& $maven -f (Join-Path $backend 'pom.xml') --batch-mode -DskipTests compile
if ($LASTEXITCODE -ne 0) { throw 'Backend compilation failed.' }
& (Join-Path $env:JAVA_HOME 'bin\java.exe') -cp (Join-Path $backend 'target\classes') `
    com.ocworkdone.passport.layout.A4PreviewDemo $outputPath
if ($LASTEXITCODE -ne 0) { throw 'Synthetic A4 preview generation failed.' }
