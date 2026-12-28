# OC Work Done

**Everyday tasks. One click away.**

OC Work Done is a local-first productivity toolbox. Its Java/Spring Boot API and React frontend support local processing by default and an explicitly configured, consent-gated HTTPS cloud backend. The Passport Photo Maker uses YuNet, MODNet, deterministic A4 layout, and PDF output when the required models are installed.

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

The backend binds to `127.0.0.1`. Development uses port `18080` to avoid the common Oracle listener collision on `8080`, and CORS allows only `http://localhost:5173` by default. The release profile explicitly serves static React assets and API from `http://127.0.0.1:8080`. Photo APIs include the one-click job flow at `POST /api/v1/passport/auto-process/jobs`, which exposes backend-owned processing stages; see [API Contracts](docs/API_CONTRACTS.md). Configure `OC_WORK_DONE_API_PORT`, `OC_WORK_DONE_DEV_ORIGIN`, and `VITE_API_BASE_URL` as documented in [Development Setup](docs/DEVELOPMENT_SETUP.md).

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

After settings are selected, a valid JPEG/PNG automatically starts processing. The progress view polls real backend stage states instead of fabricating completion. With an HTTPS cloud API configured, a first-use, versioned consent authorizes remote photo processing; it can be reviewed or revoked, and only its policy version is stored in localStorage. YuNet detection, crop framing, MODNet background composition, A4 sheet, and PDF output require both checksum-pinned model files. Job results are retained only in bounded process memory for at most five minutes, not stored on disk. See [Frontend documentation](frontend/README.md), [API Contracts](docs/API_CONTRACTS.md), and [Deployment](docs/DEPLOYMENT.md).

## Scope and privacy

The backend does not intentionally persist images or log request bodies. Local mode stays on-device; cloud mode sends images to the configured Render service after consent. No database or remote AI service is used. Print opens the browser dialog from the generated A4 PDF, never silent printing. Review framing and background edges, and choose A4 actual size / 100%. See [Privacy and Security](docs/PRIVACY_AND_SECURITY.md).
