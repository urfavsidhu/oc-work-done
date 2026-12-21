param(
    [string]$Destination = (Join-Path $PSScriptRoot '..\backend\models\modnet_photographic_portrait_matting.onnx')
)

$ErrorActionPreference = 'Stop'
$expectedSha256 = '07c308cf0fc7e6e8b2065a12ed7fc07e1de8febb7dc7839d7b7f15dd66584df9'
$modelUrl = 'https://huggingface.co/DavG25/modnet-pretrained-models/resolve/6563459/models/modnet_photographic_portrait_matting.onnx'
$resolvedDestination = [System.IO.Path]::GetFullPath($Destination)
$parentDirectory = Split-Path -Parent $resolvedDestination
New-Item -ItemType Directory -Path $parentDirectory -Force | Out-Null

if (Test-Path -LiteralPath $resolvedDestination) {
    throw "Refusing to overwrite existing file: $resolvedDestination"
}

$ProgressPreference = 'SilentlyContinue'
try {
    Invoke-WebRequest -Uri $modelUrl -OutFile $resolvedDestination
    $actualSha256 = (Get-FileHash -LiteralPath $resolvedDestination -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($actualSha256 -ne $expectedSha256) {
        Remove-Item -LiteralPath $resolvedDestination -Force
        throw "Model checksum mismatch. Expected $expectedSha256, received $actualSha256."
    }
    Write-Output "Verified local MODNet model: $resolvedDestination"
    Write-Output "SHA-256: $actualSha256"
} catch {
    if (Test-Path -LiteralPath $resolvedDestination) { Remove-Item -LiteralPath $resolvedDestination -Force }
    throw
}
