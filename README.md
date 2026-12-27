# OC Work Done

**Everyday tasks. One click away.**

OC Work Done is a local-first productivity toolbox. This repository contains a Java/Spring Boot API, responsive React dashboard, Passport Photo Maker, local YuNet face detection and MODNet background removal, deterministic A4 layout, and a print-ready PDF workflow. Photos stay on the user's device.

## Stack

- Java 25 LTS, Spring Boot 3.5.16, Maven Wrapper 3.3.4 / Maven 3.9.12.
- React 19.3.1, TypeScript 5.9.3, Vite 8.4.4, Tailwind CSS 4.3.5, React Router 7.18.7.
- npm exact-version manifest and `package-lock.json` pin frontend dependencies.

See [Development Setup](docs/DEVELOPMENT_SETUP.md) for tested Windows commands and the complete version list.

## Run locally on Windows

Use two PowerShell terminals from the repository root. Install a Java 25 JDK and Node 24 or 26 first; set `JAVA_HOME` to the JDK's actual installation folder.

**Terminal 1 — backend:**

```powershell
$env:JAVA_HOME = 'C:\path\to\jdk-25'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$env:OC_WORK_DONE_API_PORT = '18080'
Set-Location .\backend
.\mvnw.cmd spring-boot:run
```

**Terminal 2 — frontend:**

```powershell
Set-Location .\frontend
Copy-Item .env.example .env.local
npm.cmd ci
npm.cmd run dev
```

Open the Vite URL shown in the terminal (normally `http://localhost:5173`). `npm.cmd` works in PowerShell installations where the `npm.ps1` shim is blocked by execution policy.

## Windows release preview

The packaging work is a **preview only**, not Version 1.0.0. It needs Java 25. Build the single-origin JAR and assemble the Windows preview with `powershell.exe -ExecutionPolicy Bypass -File .\scripts\package-windows.ps1`, then open `artifacts\oc-work-done-windows-preview\Start-OC-Work-Done.cmd`. The launcher waits for health readiness, opens the browser, recognizes an existing instance, reports port conflicts, and stops the backend when its console is closed. The backend remains bound to loopback.

Read the [Windows installation guide](docs/INSTALLATION.md), [user guide](docs/USER_GUIDE.md), and [troubleshooting guide](docs/TROUBLESHOOTING.md). Java 25 is not bundled. Automatic face detection remains unavailable and the optional background model is not included. The Phase 8/9 release report lists checks still required before a 1.0.0 release.

## Foundation endpoints

- `GET http://127.0.0.1:18080/api/health` — local backend health.
- `GET http://127.0.0.1:18080/api/tools` — authoritative tool metadata; Passport Photo Maker availability reflects installed processing models.

The backend binds to `127.0.0.1`. Development uses port `18080` to avoid the common Oracle listener collision on `8080`, and CORS allows only `http://localhost:5173` by default. The release profile explicitly serves static React assets and API from `http://127.0.0.1:8080`. Photo APIs include the one-click `POST /api/v1/passport/auto-process`; see [API Contracts](docs/API_CONTRACTS.md). Configure `OC_WORK_DONE_API_PORT`, `OC_WORK_DONE_DEV_ORIGIN`, and `VITE_API_BASE_URL` as documented in [Development Setup](docs/DEVELOPMENT_SETUP.md).

## Verification commands

```powershell
# Backend
Set-Location .\backend
.\mvnw.cmd clean verify

# Frontend (in a separate terminal, from frontend/)
npm.cmd run lint
npm.cmd run typecheck
npm.cmd run build
npm.cmd run smoke:api
```

`smoke:api` requires the backend to be running and verifies health, Passport Photo metadata, and the configured development CORS origin. `npm.cmd test` runs focused frontend crop geometry, coordinate, image-validation, and A4-capacity tests.

## Crop engine development demo

The backend includes a manual crop demonstration that validates source-pixel coordinates and writes a 413 × 531 JPEG. See [Image Processing](docs/IMAGE_PROCESSING.md#local-manual-crop-demo) for the command and YuNet evaluation status. No photo is uploaded or stored by the application.

Generate full-resolution and preview A4 sheets with synthetic illustrated portraits using `.\scripts\run-a4-preview.ps1`. Layout defaults and formulas are documented in [Image Processing](docs/IMAGE_PROCESSING.md#a4-sheet-layout-and-rendering).

## Passport Photo workflow

The workspace starts one-click local processing after a valid JPEG/PNG is selected. It uses YuNet detection, crop framing, local MODNet background composition, a 25-copy A4 sheet, and PDF output. Detection/model failures stop the automated pipeline and leave the manual workflow available. See [Frontend documentation](frontend/README.md) and [API Contracts](docs/API_CONTRACTS.md).

## Scope and privacy

The local API accepts multipart photos and processes them in memory/request-scoped temporary storage. No database or remote processing is included. Print uses the user's browser print dialog from the generated A4 PDF; it never prints silently. Install both pinned local models before automatic processing. Review photo framing and background edges and verify printer scaling is set to A4 actual size / 100%. Photo processing must remain local; see [Privacy and Security](docs/PRIVACY_AND_SECURITY.md). Start with [AGENTS.md](AGENTS.md), [Architecture](docs/ARCHITECTURE.md), and [Project Status](docs/PROJECT_STATUS.md).
