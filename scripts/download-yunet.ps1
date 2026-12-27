param(
    [string]$Destination = (Join-Path $PSScriptRoot '..\backend\models\face_detection_yunet_2023mar.onnx')
)

$ErrorActionPreference = 'Stop'
$expectedSha256 = '8f2383e4dd3cfbb4553ea8718107fc0423210dc964f9f4280604804ed2552fa4'
$revision = 'd4938dfc9d4ec5d098bfa33e98b3f3345a236586'
$modelUri = "https://huggingface.co/opencv/opencv_zoo/resolve/$revision/models/face_detection_yunet/face_detection_yunet_2023mar.onnx"
$fullDestination = [System.IO.Path]::GetFullPath($Destination)
$destinationDirectory = Split-Path -Parent $fullDestination
$temporaryFile = "$fullDestination.download"

if (Test-Path -LiteralPath $fullDestination -PathType Leaf) {
    $existingHash = (Get-FileHash -LiteralPath $fullDestination -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($existingHash -eq $expectedSha256) {
        Write-Output "YuNet model is already installed and verified: $fullDestination"
        exit 0
    }
    throw "A file already exists at the model path but its SHA-256 does not match. Move it aside before installing YuNet."
}

New-Item -ItemType Directory -Path $destinationDirectory -Force | Out-Null
try {
    Invoke-WebRequest -Uri $modelUri -OutFile $temporaryFile -UseBasicParsing
    $downloadedHash = (Get-FileHash -LiteralPath $temporaryFile -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($downloadedHash -ne $expectedSha256) {
        throw "Downloaded YuNet model SHA-256 mismatch. Expected $expectedSha256."
    }
    Move-Item -LiteralPath $temporaryFile -Destination $fullDestination
    Write-Output "Installed verified YuNet model: $fullDestination"
} finally {
    if (Test-Path -LiteralPath $temporaryFile) {
        Remove-Item -LiteralPath $temporaryFile -Force
    }
}
