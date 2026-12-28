# Cloud Deployment (Vercel + Render)

## Status

The repository configuration is prepared. On 2026-12-28, read-only checks found Render health and tool-list routes returning 200; the tool registry reported `AVAILABLE`. A configured Vercel-origin CORS preflight returned 200, and a synthetic no-face job returned 202 followed by actual `NO_FACE_DETECTED` stage data. The public Vercel bundle still contained the earlier “Review crop” stepper and Generate button, though its embedded API URL was correct (`https://oc-work-done.onrender.com/api`). Deploy the corrected commit before expecting the new frontend workflow in production. No dashboard environment variable or hosted service was changed by this correction.

## Vercel frontend

Create or update the Vercel project using the existing repository. No provider credentials are stored in this repository.

| Setting | Value |
| --- | --- |
| Framework preset | Vite |
| Root directory | `frontend` |
| Install command | `npm ci` |
| Build command | `npm run build` |
| Output directory | `dist` |
| Node.js | `24.x` (repository `.nvmrc`: `24.16.0`; matches `package.json` engines) |
| Production env | `VITE_API_BASE_URL=https://oc-work-done.onrender.com/api` |

Configure Preview `VITE_API_BASE_URL` to a test backend if available. Do not put secrets in this variable: Vite embeds it in public JavaScript. `.env.example` retains the loopback URL for local development. `frontend/vercel.json` routes client-side paths to `index.html`; API traffic uses the configured absolute backend URL.

The Vercel project domain expected by default cloud CORS is `https://ocworkdone.vercel.app`. If the actual domain differs, update `OC_WORK_DONE_ALLOWED_ORIGINS` on Render to the exact origin, without a path or trailing slash.

## Render backend

Create/update a Web Service without deploying `main` until the branch has been reviewed and merged by the repository owner.

| Setting | Value |
| --- | --- |
| Runtime | Docker |
| Repository | `urfavsidhu/oc-work-done` |
| Branch | approved deployment branch (use `main` after an approved merge) |
| Root directory | `backend` |
| Dockerfile path | `./Dockerfile` |
| Docker build context | `.` (the backend root directory) |
| Health check path | `/api/health` |
| Auto-deploy | On commit, only after selecting the approved production branch |

Set runtime environment variables in Render:

```text
SPRING_PROFILES_ACTIVE=cloud
OC_WORK_DONE_ALLOWED_ORIGINS=https://ocworkdone.vercel.app
OC_WORK_DONE_ALLOWED_HOSTS=oc-work-done.onrender.com
OC_WORK_DONE_MODNET_PATH=/app/models/modnet_photographic_portrait_matting.onnx
OC_WORK_DONE_YUNET_PATH=/app/models/face_detection_yunet_2023mar.onnx
INCLUDE_LOCAL_MODELS=true
```

Render injects `PORT`; do not replace it with a fixed cloud port. Render passes service environment variables as Docker build args. `INCLUDE_LOCAL_MODELS=true` downloads checksum-pinned model files at image build, never on photo requests. The current Dockerfile default is `true`; set it to `false` only for a deliberately model-free image. If false, health still returns 200 while the tool registry reports `COMING_SOON` and processors return safe model-unavailable errors. Do not mistake health for feature readiness.

The backend cloud profile rejects startup if exact allowed origins/hosts are empty. Do not use wildcard origins, trust forwarded headers, or place secrets in build arguments. No API keys are required.

## Model files

The model provisioning script is `backend/scripts/provision-models.sh`. It downloads pinned YuNet and MODNet ONNX files and checks their SHA-256 before installation in the image. The source model repositories declare MIT for the YuNet model directory and Apache-2.0 for MODNet; see `backend/model-notices/NOTICE.md`. Model binaries are not in Git. The Java app never downloads a model. Render's ephemeral filesystem does not preserve runtime downloads, which is why provisioning is a Docker build step.

## Resource and privacy constraints

Render currently documents its Free web service at 0.1 CPU and 512 MB RAM; free services spin down after 15 minutes idle and can take about a minute to wake. Filesystem changes are ephemeral and free instances are not recommended by Render for production. The Docker JVM is capped at 45% of detected memory and the app allows one active photo request per instance. These are safety limits, not evidence that inference fits the Free plan. Linux ONNX native peak memory, a full portrait request, and a cold start have not been measured on Render. Do not promise reliable cloud AI/photo processing on a Free service.

Remote mode sends a photo from the browser to Render only after the user confirms. Processing is not on-device. The application does not intentionally save photos or log request bodies; Spring-managed multipart temp files are request-scoped. Render may process service/network metadata. CORS does not prevent direct API abuse; no user authentication or user-level rate limiter is included.

## Local Docker verification

From `backend/`, with Docker Desktop running:

```powershell
docker build --no-cache -t oc-work-done-backend:verify .
docker run --rm -p 18080:8080 `
  -e SPRING_PROFILES_ACTIVE=cloud `
  -e OC_WORK_DONE_ALLOWED_ORIGINS=https://ocworkdone.vercel.app `
  -e OC_WORK_DONE_ALLOWED_HOSTS=127.0.0.1 `
  oc-work-done-backend:verify
```

In another PowerShell terminal, test health and preflight:

```powershell
curl.exe -i -H "Host: 127.0.0.1" http://127.0.0.1:18080/api/health
curl.exe -i -X OPTIONS `
  -H "Host: 127.0.0.1" `
  -H "Origin: https://ocworkdone.vercel.app" `
  -H "Access-Control-Request-Method: POST" `
  -H "Access-Control-Request-Headers: content-type" `
  http://127.0.0.1:18080/api/v1/passport/auto-process
```

The first response should be 200 JSON `{ "status": "ok" }` and the preflight should include the exact allowed origin and POST. Repeat with `Origin: https://evil.example`; expect 403. A configured model path still requires real model files for processing tests.

## Rollback

For an already deployed service, use Render's prior successful deploy/rollback in the service dashboard, then roll back the Vercel deployment to the matching frontend build. Keep frontend and backend revisions compatible. Do not remove or rewrite Git history. No service was changed by this task.

## Remaining deployment gates

- Build and run the Docker image on an available Docker host, then execute local cloud-profile health/CORS/security smoke tests.
- Configure the actual Render service hostname and Vercel environment variable in their dashboards.
- Measure Linux model inference memory, startup, and latency on the selected Render plan; evaluate a stronger plan only after measurement and explicit owner choice.
- Run browser-level consent and remote workflow tests with an approved synthetic/consented portrait.
- Review public API abuse protection and model redistribution before production use.
