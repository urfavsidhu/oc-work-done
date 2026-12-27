# Developer Handover

## Product and state

OC Work Done is a local-first Java/Spring Boot and React/TypeScript productivity toolbox. Passport Photo Maker is its only implemented tool. Local mode is still the default. Cloud mode is an explicit profile with user consent before photo transmission.

This branch is `premium-dashboard-v2`, currently based on commit `06de16a` before the uncommitted deployment changes in this working tree. Do not merge to `main` or deploy without the owner's approval. A fresh GitHub remote read was blocked in this environment.

## Important current behavior

- The frontend calls only a compile-time configured API URL. Production has no localhost fallback. Remote APIs must use HTTPS.
- A remote photo-processing call is blocked until the user presses the consent/continue button. Consent is held only in module memory for the current loaded page.
- Local mode uses existing loopback checks. Cloud mode has separate exact Origin/Host allowlists and no forwarded-header trust. Cloud CORS is credential-free. One active photo POST per instance is enforced; there is no auth or user-level rate limiting.
- The one-click route reuses existing crop, background, layout, and PDF code. Required YuNet/MODNet model artifacts are not in Git; the default Docker build does not include them.
- `GET /api/health` says only that the service is up. `GET /api/tools` checks model-file presence; adapters still verify model checksums/metadata on processing.

## Repository navigation

- `backend/Dockerfile`, `backend/.dockerignore`, `backend/src/main/resources/application-cloud.yml`: cloud image/profile.
- `backend/src/main/java/com/ocworkdone/config/`: exact Host/Origin checks, cloud CORS, and concurrency bound.
- `backend/scripts/provision-models.sh`, `backend/model-notices/NOTICE.md`: explicit hash-checked build-time model provisioning and license links.
- `frontend/src/api/baseUrl.ts`: production/local API URL rules and unit tests.
- `frontend/src/api/client.ts`: API and in-memory cloud consent gate.
- `frontend/src/features/passport-photo/PassportPhotoPage.tsx`: cloud disclosure/consent and photo workflow.
- `frontend/vercel.json`: Vite SPA route fallback.
- `docs/DEPLOYMENT.md`: exact Vercel/Render configuration and manual verification steps.
- `docs/TEST_REPORT.md`: actual evidence and remaining blocked checks.

## Build and test

Frontend from `frontend/`: `npm ci`, `npm run typecheck`, `npm run lint`, `npm test`, `npm run build`.

Backend from `backend/` with Java 25: `./mvnw clean verify` (PowerShell: `./mvnw.cmd clean verify`). In this environment Maven was run with `MAVEN_OPTS=-Duser.home=C:\Users\sidha` and `-Dmaven.repo.local=C:/Users/sidha/.m2/repository` because Java reported `user.home=C:\`.

Docker build from `backend/`: `docker build -t oc-work-done-backend .`. Docker is not installed here; no image/container verification has occurred.

## Current blockers and next work

1. Rerun the full Java 25 backend suite after the deterministic tool-availability test correction.
2. Build/start Docker and execute the cloud health, exact CORS preflight/rejection, host check, and synthetic processing checks.
3. Set actual Vercel/Render dashboard values and verify hosted communication; this task did not mutate either service.
4. Measure Linux ONNX native memory and full pipeline on the selected Render plan. Free is 0.1 CPU/512 MB, spins down, and is not suitable to claim production reliability without measurement.
5. Use approved portrait fixtures and browser E2E for consent, framing, matte, responsive behavior, and print dialog.
6. Review public endpoint abuse protection and current model redistribution/data terms before production.

Model files remain out of Git. The Docker build has an explicit `INCLUDE_LOCAL_MODELS=true` option that checks fixed SHA-256 values; default is false. No secrets, external service changes, main merge, or GitHub push were performed in this task.
