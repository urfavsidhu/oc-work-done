# Project Status

**Current task:** Passport Photo Maker V2 automation, branch `feature/passport-photo-automation-v2`, based on `main` commit `f1fc73b`.

**Release state:** Existing production is still separate from this feature branch. A read-only check on 2026-12-28 found production `GET /api/tools` reporting Passport Photo Maker as `COMING_SOON`. No hosted service was changed.

## Current implementation

- Java 25 Spring Boot modular monolith; React 19 / TypeScript / Vite frontend.
- Local mode remains default, loopback-only. A dedicated `cloud` profile binds to `0.0.0.0`, uses Render's `PORT`, requires exact origin and host allowlists, and bounds image requests/concurrency.
- The frontend has a consent gate before any photo is sent to a configured remote HTTPS backend. Local mode needs no cloud consent.
- `backend/Dockerfile` is a multi-stage Java 25 build and non-root runtime. It now includes the pinned models by default through a checksum-verified build stage. Model files are never committed.
- Vercel SPA routing config is present. Production builds have no localhost API fallback; `VITE_API_BASE_URL` must be configured explicitly.
- YuNet and MODNet Java ONNX Runtime adapters exist. A new bounded, in-memory job API reports real stage updates and returns individual photo, sheet, and PDF artifacts. The prior synchronous endpoint remains for compatibility.
- API health remains a lightweight check and does not assert processing capability.

## Verification performed

- Node `v24.16.0`; `npm ci` passed.
- Frontend typecheck, ESLint, 19/19 Node tests, and Vite production build passed.
- Java 25 `mvn clean verify` passed: 61 tests, 0 failures, 0 errors, 2 skipped (the environment-gated real-model tests).
- Focused real local ONNX tests passed 4/4 with ignored YuNet/MODNet files: blank-image YuNet and synthetic-image MODNet inference. Latest MODNet timings were 554 ms first inference and 217 ms repeated, with 20 MiB JVM-used memory; these are Windows synthetic results, not Linux or real portrait quality.
- New job-service/API tests passed for ordered stage reports, crop failure recovery data, one-job concurrency, cancellation, multipart result retrieval, and manual-crop continuation with detection legitimately skipped.
- Packaged JAR smoke with absolute local model paths reported the tool `AVAILABLE`; a generated blank image produced real YuNet `NO_FACE_DETECTED` and the expected failed/skipped stages.
- Production `GET /api/tools` was checked read-only and reported `COMING_SOON`, confirming the current hosted image lacks one or both configured models.
- Docker is unavailable; image build, container startup, Linux model memory, and container-level end-to-end tests remain blocked.
- No approved portrait fixtures or browser E2E were available. Rendering, matting, crop quality, and print lifecycle remain unverified on real photos/browsers.

## Remaining blockers

- Build and run the Docker image with its model-provisioning build stage, then verify container cloud profile and full synthetic job flow.
- Confirm Render rebuild receives `INCLUDE_LOCAL_MODELS=true`; verify the deployed `GET /api/tools` becomes `AVAILABLE`.
- Test actual production consent, job polling/result download, browser responsiveness, and print/cancel behavior.
- Linux ONNX peak memory and latency remain unmeasured. Render Free is documented as 0.1 CPU / 512 MB; do not claim reliable inference until a real deployment measurement succeeds.
- No approved portrait fixture is available; real portrait face detection/framing and hair/shoulder segmentation quality remain unverified.
- Public cloud endpoints have no authentication or user-level rate limiter. The in-memory one-request semaphore is only a capacity guard.

See [Deployment](DEPLOYMENT.md), [Test Report](TEST_REPORT.md), and [Known Issues](KNOWN_ISSUES.md). No main merge or external deployment was performed.
