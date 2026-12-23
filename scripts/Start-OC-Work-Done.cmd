@echo off
set "APP_SCRIPT=%~dp0start-oc-work-done.ps1"
if exist "%~dp0OCWorkDone.jar" (
  powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%APP_SCRIPT%" -JarPath "%~dp0OCWorkDone.jar" -ModelPath "%~dp0models\modnet_photographic_portrait_matting.onnx"
) else (
  powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%APP_SCRIPT%"
)
