# Development Setup

## Verified toolchain

| Tool | Pinned/tested version | Notes |
| --- | --- | --- |
| Java | Java 25 LTS; verified with Microsoft OpenJDK 25.0.2 | Effective Maven POM resolves `java.version` to 25; compiler uses `--release 25`. |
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

Install a Java 25 JDK and Node.js 24 or 26, plus Git. Maven does not need to be installed globally. The repository's `frontend/.nvmrc` records the Node version used for this verification run. Vite and ESLint require a modern Node release; Node 24.16.0 passed the checks in this workspace.

Use your actual Java 25 JDK folder in the commands below. PowerShell's `npm.ps1` may be disabled by execution policy; `npm.cmd` avoids invoking that script.

## First-time setup

Open two PowerShell terminals in the repository root.

### 1. Start the backend

```powershell
$env:JAVA_HOME = 'C:\path\to\jdk-25'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$env:OC_WORK_DONE_API_PORT = '18080'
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
| `OC_WORK_DONE_API_PORT` | `18080` | Local Spring Boot development port; the release preview pins its same-origin server to 8080. |
| `OC_WORK_DONE_DEV_ORIGIN` | `http://localhost:5173` | The single allowed browser origin in the `dev` profile. |
| `VITE_API_BASE_URL` | `http://127.0.0.1:18080/api` | Frontend API base URL; set in `frontend/.env.local`. |

For Vercel, set `VITE_API_BASE_URL` to the actual Render HTTPS API base ending in `/api`; never set it to a secret-bearing URL. The frontend has no localhost fallback in production. Cloud mode uses `SPRING_PROFILES_ACTIVE=cloud`, Render's injected `PORT`, exact `OC_WORK_DONE_ALLOWED_ORIGINS`, and exact `OC_WORK_DONE_ALLOWED_HOSTS`. Backend environment values must be supplied by the host/runtime; Spring does not automatically load arbitrary `.env` files. Full hosting steps and model setup are in [Deployment](DEPLOYMENT.md).

CORS is limited to `/api/**`, `GET`/`POST`/`OPTIONS`, and `Accept`/`Content-Type` headers, with credentials disabled. API requests also validate exact `Origin`, loopback `Host`, and cross-site Fetch Metadata. Multipart uploads are capped at 20 MiB per file and 25 MiB per request. These are local protections, not a complete defense against all local web threats; see [Privacy and Security](PRIVACY_AND_SECURITY.md). Do not set origins to `*`.

## Verification commands

Backend, from `backend/` with Java 25 on `PATH`:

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

The dashboard and responsive Passport Photo workspace use the local API by default. YuNet face detection and MODNet background replacement require checksum-verified model files. Models are not committed or downloaded during photo processing. A remote API mode requires visible consent before image transmission. Manual crop remains available when detection cannot safely choose a face. The browser print dialog operates from the generated A4 PDF.
