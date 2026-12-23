# Windows Installation Guide

## Release status

This is a **local preview distribution**, not OC Work Done 1.0.0. The Phase 8 report lists release blockers, including unavailable automatic face detection and missing clean Java 25 verification. Do not treat the application as a completed automatic passport-photo product.

## Requirements

- Windows x64 (the only target considered in this phase).
- Java 25 runtime on `PATH`. The current preview does not bundle a Java runtime.
- No Node.js or Maven installation is needed to run an already assembled preview folder.
- The MODNet ONNX model is optional for app startup and is not included. Background removal reports unavailable until the separately installed model is passed to the launcher.
- ONNX Runtime Java 1.23.2 supplies its CPU native runtime through the Maven dependency for supported Windows x64. No OpenCV native library is currently packaged because face detection is unavailable.

## Distribution and offline behavior

The selected preview format is a Spring Boot executable JAR plus a small Windows command/PowerShell launcher. It avoids a separate frontend web server. A bundled Java runtime and `jpackage` installer were not selected for this preview because Java 25 packaging could not be tested and no Windows installer toolchain/clean-machine validation was available. The target is Windows x64 only.

After the JAR, Java runtime, and any optional model are present, normal app processing is designed to run without a network connection. The model setup script itself requires internet to download the model. Offline operation was not tested in Phase 9.

## Build the preview from source

Install Java 25 and Node.js 24 or 26. From the repository root, run:

```powershell
powershell.exe -ExecutionPolicy Bypass -File .\scripts\package-windows.ps1
```

The script uses `npm ci`, runs the frontend production build, then runs Maven Wrapper `clean verify` with the `release` profile. The output folder is `artifacts\oc-work-done-windows-preview`. A failed test or build stops assembly.

## Run the assembled preview

Open `Start-OC-Work-Done.cmd`. It checks Java 25, starts the server on `127.0.0.1:8080`, waits for `/api/health`, and opens the browser. Leave the launcher console open while using the app. Press Ctrl+C in that console to stop the backend.

The launcher opens an existing OC Work Done instance when its health and tool endpoints identify the app. If another process owns port 8080, it reports a conflict instead of changing the port. A different port is not supported by this preview because the production frontend API URL is built for port 8080.

## Optional local AI model

The model is not part of the distribution. Review `DEPENDENCY_LICENSES.md` and `IMAGE_PROCESSING.md` before obtaining it. For a development installation, run `scripts\download-modnet.ps1`; the script downloads the pinned file and verifies its SHA-256. Put the verified file at `backend\models\modnet_photographic_portrait_matting.onnx` before launching from the repository. For an assembled folder, place it at `models\modnet_photographic_portrait_matting.onnx` beside `OCWorkDone.jar`; the launcher passes that path explicitly. Model redistribution and third-party training dataset provenance still require legal review before a public release.

## Removal

Close the launcher with Ctrl+C, then delete the `oc-work-done-windows-preview` folder. The preview does not install a Windows service or write uploaded photographs to an application data store. The optional model file is separate from the assembled preview folder.

## PWA decision

No PWA was added. It would not make startup simpler because the Java backend still must be launched, and it would introduce service-worker cache behavior around a local photo tool without a clear user benefit. The compiled web assets are served by Spring Boot; uploaded and generated photos are not cached by a service worker.
