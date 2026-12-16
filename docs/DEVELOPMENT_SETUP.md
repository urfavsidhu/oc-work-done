# Development Setup

## Verified toolchain

| Tool | Pinned/tested version | Notes |
| --- | --- | --- |
| Java | Java 21; tested with Eclipse Temurin 21.0.12.1+1 | Required by `pom.xml`; set `JAVA_HOME` to the installed JDK. |
| Spring Boot | 3.5.16 | Parent BOM pins Spring and managed test dependencies. |
| Maven Wrapper | 3.3.4 | Script-only wrapper; no global Maven is needed. |
| Maven distribution | 3.9.12 | Downloaded by the wrapper on first use. |
| Node.js | 24.16.0 tested; package range `>=24 <25 || >=26 <27` | Node 24 and 26 LTS lines are supported by project policy. |
| npm | 11.13.0 tested | Invoke as `npm.cmd` in PowerShell if script execution blocks `npm.ps1`. |
| React / React DOM | 19.3.1 | Exact frontend dependency versions are in `package.json`. |
| React Router DOM | 7.18.7 | Client-side routes for the shell. |
| React type packages | `@types/react` 19.3.4; `@types/react-dom` 19.3.0 | TypeScript declarations. |
| TypeScript | 5.9.3 | Strict mode enabled. |
| Vite / React plugin | 8.4.4 / 6.3.1 | Frontend dev server and production bundler. |
| Tailwind CSS / Vite plugin | 4.3.5 / 4.3.5 | Configured through the Vite plugin. |
| ESLint / typescript-eslint | 10.17.0 / 8.76.0 | Flat configuration. |
| ESLint core rules / globals | `@eslint/js` 10.0.1; `globals` 16.5.0 | Browser globals for ESLint. |
| Node type declarations | `@types/node` 24.10.0 | Vite configuration types. |
| Prettier | 3.10.3 | `format` and `format:check` scripts. |

`frontend/package-lock.json` pins the full npm dependency tree. Maven does not use a standard project lockfile; the Maven Wrapper pins the Maven distribution, and the Spring Boot parent POM pins the managed dependency graph. Processing uses Java and Java2D; no OpenCV/ONNX runtime or face model is included.

## Install prerequisites on Windows

Install a Java 21 JDK and Node.js 24 or 26, plus Git. Maven does not need to be installed globally. The repository's `frontend/.nvmrc` records the Node version used for this verification run. Vite and ESLint require a modern Node release; Node 24.16.0 passed the checks in this workspace.

The JDK detected during this phase was `C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot`. Use your actual JDK folder in the commands below. PowerShell's `npm.ps1` may be disabled by execution policy; `npm.cmd` avoids invoking that script.

## First-time setup

Open two PowerShell terminals in the repository root.

### 1. Start the backend

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$env:OC_WORK_DONE_API_PORT = '8080'
Set-Location .\backend
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

The wrapper downloads Maven 3.9.12 and Maven dependencies on first use. The server listens on `127.0.0.1`, not on all network interfaces.

### 2. Install and start the frontend

```powershell
Set-Location .\frontend
Copy-Item .env.example .env.local
npm.cmd ci
npm.cmd run dev
```

Open the local Vite address printed by the command, normally `http://localhost:5173`. `.env.local` is ignored by Git and contains only the local API base URL; it has no secrets.

## Configuration

| Variable | Default | Purpose |
| --- | --- | --- |
| `OC_WORK_DONE_API_PORT` | `8080` | Local Spring Boot port. |
| `OC_WORK_DONE_DEV_ORIGIN` | `http://localhost:5173` | The single allowed browser origin in the `dev` profile. |
| `VITE_API_BASE_URL` | `http://127.0.0.1:8080/api` | Frontend API base URL; set in `frontend/.env.local`. |

CORS is limited to `/api/**`, `GET`/`POST`/`OPTIONS`, and `Accept`/`Content-Type` headers, with credentials disabled. API requests also validate exact `Origin`, loopback `Host`, and cross-site Fetch Metadata. Multipart uploads are capped at 20 MiB per file and 25 MiB per request. These are local protections, not a complete defense against all local web threats; see [Privacy and Security](PRIVACY_AND_SECURITY.md). Do not set origins to `*`.

## Verification commands

Backend, from `backend/` with Java 21 on `PATH`:

```powershell
.\mvnw.cmd --batch-mode compile
.\mvnw.cmd --batch-mode test
.\mvnw.cmd --batch-mode clean verify
```

Frontend, from `frontend/`:

```powershell
npm.cmd ci
npm.cmd test
npm.cmd run lint
npm.cmd run typecheck
npm.cmd run format:check
npm.cmd run build
npm.cmd run smoke:api
```

Run `smoke:api` while the backend is running. Node loads `frontend/.env.local` when present; the script fetches the health and tools endpoints using `VITE_API_BASE_URL` and checks the development CORS response for `FRONTEND_ORIGIN` (default `http://localhost:5173`).

The versioned multipart photo APIs are covered by MockMvc integration tests in `mvnw.cmd --batch-mode test`; request examples and validation details are in [API Contracts](API_CONTRACTS.md). `npm.cmd test` uses Node's built-in test runner for deterministic crop geometry, coordinate mapping, upload validation, and A4 capacity rules. The frontend smoke test checks health/tools; manual crop and layout UI calls use the documented multipart contracts.

## Current scope

The dashboard and responsive Passport Photo workspace are implemented. Manual cropping and A4 layout call the Java API. The backend tool registry remains `COMING_SOON` because automatic detection returns unavailable until a local face-detector model is configured. OpenCV, ONNX Runtime, and model files are not in the dependency graph. Background replacement, printing, a database, authentication, and cloud services are not included.
