# Developer Handover

## Product and state

OC Work Done is a local-first Java/Spring Boot and React/TypeScript productivity toolbox. Passport Photo Maker is its only implemented tool. Local mode is still the default. Cloud mode is an explicit profile with user consent before photo transmission.

This task is isolated on `fix/persistent-cloud-consent-readiness`, based on `main` commit `0b9629d`. It has not been merged to `main`. Current Render HTTP checks return 200 for health/tools and 202 for synthetic job creation; YuNet returned a real `NO_FACE_DETECTED` result.

## Important current behavior

- The frontend calls only a compile-time configured API URL. Production has no localhost fallback. Remote APIs must use HTTPS.
- Selecting a valid local-mode photo automatically starts processing. In cloud mode, a first-use privacy dialog explicitly asks for consent to remote photograph processing. Only the policy version is stored in localStorage; photos are not. Consent persists across photo selection and reloads, can be reviewed/revoked, and a policy version change requires renewed consent.
- Local mode uses existing loopback checks. Cloud mode has separate exact Origin/Host allowlists and no forwarded-header trust. Cloud CORS is credential-free. One active photo POST per instance is enforced; there is no auth or user-level rate limiting.
- The primary workflow has exactly three stages: Upload Photo, Processing, and Final Result. A ref-backed single-flight guard prevents duplicate requests. The Passport Photo page starts a shared health probe on entry and reuses success for 60 seconds; processing uses up to three 25-second attempts with 3/8-second backoff. Job-creation errors after a healthy probe are surfaced as backend errors, not left in the connecting state.
- A4 placement is row-major and left aligned from the configured fixed side margin. Backend raster, PDF, and frontend preview use the same placement rule; exact coordinates are tested for 1–25 photos.
- `AutoProcessManifest.cropBounds` reports the chosen crop in oriented source pixels, so the manual crop editor can resume from the actual result bounds.
- Job routes are `POST /api/v1/passport/auto-process/jobs`, `GET /api/v1/passport/auto-process/jobs/{jobId}`, `GET .../{jobId}/result`, and `DELETE .../{jobId}`. IDs are 256-bit random bearer tokens; terminal results expire after five minutes and do not survive process restart.
- YuNet/MODNet model binaries stay out of Git. Dockerfile defaults `INCLUDE_LOCAL_MODELS=true` and downloads hash-pinned artifacts during image build. The live registry reports `AVAILABLE`, and a synthetic live job ran YuNet and returned `NO_FACE_DETECTED`; this does not verify MODNet on a real portrait or prove the Render image revision.
- `GET /api/health` says only that the service is up. `GET /api/tools` checks model-file presence; adapters still verify model checksums/metadata on processing.

## Repository navigation

- `backend/Dockerfile`, `backend/.dockerignore`, `backend/src/main/resources/application-cloud.yml`: cloud image/profile.
- `backend/src/main/java/com/ocworkdone/config/`: exact Host/Origin checks, cloud CORS, and concurrency bound.
- `backend/scripts/provision-models.sh`, `backend/model-notices/NOTICE.md`: explicit hash-checked build-time model provisioning and license links.
- `frontend/src/api/baseUrl.ts`: production/local API URL rules and unit tests.
- `frontend/src/api/client.ts` and `frontend/src/api/remotePhotoConsent.ts`: API, shared readiness probe, and versioned cloud consent.
- `frontend/src/features/passport-photo/PassportPhotoPage.tsx`, `ProcessingPanel.tsx`, and `CloudProcessingConsentDialog.tsx`: persistent consent, three-step flow, backend timeline, and final result.
- `frontend/src/features/passport-photo/workflow.ts`: workflow states, single-flight gate, and row-major A4 preview rows.
- `backend/src/main/java/com/ocworkdone/passport/layout/A4LayoutCalculator.java`: physical left-aligned row placements.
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

1. Verify first-use consent, persistence, revocation, and automatic upload in a browser. Browser automation is unavailable in this environment.
2. Run a positive face detection/background job and inspect Render service logs with an approved, appropriately licensed portrait. The synthetic live test only reached real YuNet `NO_FACE_DETECTED`.
3. Build/test Docker and measure Linux ONNX memory/cold-start behavior before making hosting reliability claims.
4. Review public endpoint abuse protection and current model redistribution/data terms before release.

Model files remain out of Git. Docker defaults `INCLUDE_LOCAL_MODELS=true` and checks fixed SHA-256 values during image build. No dashboard variables or hosted services were changed for this correction. Detailed verification is in [TEST_REPORT.md](TEST_REPORT.md).
