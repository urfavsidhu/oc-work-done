# Developer Handover

## Product and state

OC Work Done is a local-first Java/Spring Boot and React/TypeScript productivity toolbox. Passport Photo Maker is its only implemented tool. Local mode is still the default. Cloud mode is an explicit profile with user consent before photo transmission.

This feature branch is `feature/passport-photo-automation-v2`, based on `main` commit `f1fc73b`. Do not merge it to `main` or deploy without the owner's approval. Production `GET /api/tools` was checked read-only on 2026-12-28 and returned Passport Photo Maker as `COMING_SOON`.

## Important current behavior

- The frontend calls only a compile-time configured API URL. Production has no localhost fallback. Remote APIs must use HTTPS.
- A remote photo-processing call is blocked until the user presses the consent/continue button. Consent is held only in module memory for the current loaded page.
- Local mode uses existing loopback checks. Cloud mode has separate exact Origin/Host allowlists and no forwarded-header trust. Cloud CORS is credential-free. One active photo POST per instance is enforced; there is no auth or user-level rate limiting.
- Upload selection now only validates and previews the file. The user explicitly starts the one-click process. The frontend polls a bounded in-memory job API for backend-originated stage changes, then fetches a multipart result.
- Job routes are `POST /api/v1/passport/auto-process/jobs`, `GET /api/v1/passport/auto-process/jobs/{jobId}`, `GET .../{jobId}/result`, and `DELETE .../{jobId}`. IDs are 256-bit random bearer tokens; terminal results expire after five minutes and do not survive process restart.
- YuNet/MODNet model binaries stay out of Git. Dockerfile now defaults `INCLUDE_LOCAL_MODELS=true` and downloads hash-pinned artifacts during image build. The live Render service must rebuild from this branch to receive them.
- `GET /api/health` says only that the service is up. `GET /api/tools` checks model-file presence; adapters still verify model checksums/metadata on processing.

## Repository navigation

- `backend/Dockerfile`, `backend/.dockerignore`, `backend/src/main/resources/application-cloud.yml`: cloud image/profile.
- `backend/src/main/java/com/ocworkdone/config/`: exact Host/Origin checks, cloud CORS, and concurrency bound.
- `backend/scripts/provision-models.sh`, `backend/model-notices/NOTICE.md`: explicit hash-checked build-time model provisioning and license links.
- `frontend/src/api/baseUrl.ts`: production/local API URL rules and unit tests.
- `frontend/src/api/client.ts`: API and in-memory cloud consent gate.
- `frontend/src/features/passport-photo/PassportPhotoPage.tsx`: cloud disclosure/consent and photo workflow.
- `backend/src/main/java/com/ocworkdone/passport/application/AutoProcessJobService.java`: bounded job state, stage tracking, cancellation, and five-minute cleanup.
- `backend/src/main/java/com/ocworkdone/passport/application/PassportPhotoApiService.java`: actual stage callbacks around validation, detection, framing, rendering, matting, layout, and PDF preparation.
- `frontend/vercel.json`: Vite SPA route fallback.
- `docs/DEPLOYMENT.md`: exact Vercel/Render configuration and manual verification steps.
- `docs/TEST_REPORT.md`: actual evidence and remaining blocked checks.

## Build and test

Frontend from `frontend/`: `npm ci`, `npm run typecheck`, `npm run lint`, `npm test`, `npm run build`.

Backend from `backend/` with Java 25: `./mvnw clean verify` (PowerShell: `./mvnw.cmd clean verify`). In this environment Maven was run with `MAVEN_OPTS=-Duser.home=C:\Users\sidha` and `-Dmaven.repo.local=C:/Users/sidha/.m2/repository` because Java reported `user.home=C:\`.

Docker build from `backend/`: `docker build -t oc-work-done-backend .`. Docker is not installed here; no image/container verification has occurred.

## Current blockers and next work

1. Build/test Docker (not available in the current environment), including the default model provisioning stage.
2. Deploy only after owner review; confirm production `GET /api/tools` reports `AVAILABLE`, then test cloud consent and the complete job flow.
3. Measure Linux ONNX native memory, startup and request latency before claiming Render Free support.
4. Run browser E2E for multi-face/no-face recovery, responsive layout and print cancellation with a non-sensitive approved fixture.
5. Review public endpoint abuse protection and current model redistribution/data terms before release.

Model files remain out of Git. Docker now defaults `INCLUDE_LOCAL_MODELS=true` and checks fixed SHA-256 values during image build. No secrets or external service changes were made; this feature branch has not been merged or pushed.
