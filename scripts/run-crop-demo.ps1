param(
    [Parameter(Mandatory=$true)][string]$InputImage,
    [Parameter(Mandatory=$true)][string]$OutputJpeg,
    [Parameter(Mandatory=$true)][int]$X,
    [Parameter(Mandatory=$true)][int]$Y,
    [Parameter(Mandatory=$true)][int]$Width,
    [Parameter(Mandatory=$true)][int]$Height
)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $repoRoot 'backend'
$maven = Join-Path $backend 'mvnw.cmd'
& $maven -f (Join-Path $backend 'pom.xml') -DskipTests compile
if ($LASTEXITCODE -ne 0) { throw 'Backend compilation failed.' }
& $maven -f (Join-Path $backend 'pom.xml') org.codehaus.mojo:exec-maven-plugin:3.5.0:java "-Dexec.mainClass=com.ocworkdone.passport.demo.ManualCropDemo" "-Dexec.args=`"$InputImage`" `"$OutputJpeg`" $X $Y $Width $Height"
if ($LASTEXITCODE -ne 0) { throw 'Crop demo failed; review crop bounds and aspect ratio.' }
