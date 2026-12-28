# Project Status

**Current task:** Automatic upload processing, persistent cloud consent, and backend readiness reliability.

**Release state:** This correction is complete and verified on `fix/persistent-cloud-consent-readiness`, based on `main` commit `0b9629d`. It is not merged into `main` or deployed. Production health/tools/CORS and one synthetic YuNet job were checked; Vercel still uses the prior consent behavior until this branch is approved and deployed.

## Current implementation

- Java 25 Spring Boot modular monolith; React 19 / TypeScript / Vite frontend.
- Local mode remains default, loopback-only. A dedicated `cloud` profile binds to `0.0.0.0`, uses Render's `PORT`, requires exact origin and host allowlists, and bounds image requests/concurrency.
- The frontend has a consent gate before any photo is sent to a configured remote HTTPS backend. Local mode needs no cloud consent.
- `backend/Dockerfile` is a multi-stage Java 25 build and non-root runtime. It now includes the pinned models by default through a checksum-verified build stage. Model files are never committed.
- Vercel SPA routing config is present. The live bundle embeds `https://oc-work-done.onrender.com/api`, which is the correct API base URL; do not change this Vercel value based on the generic browser error alone.
- YuNet and MODNet Java ONNX Runtime adapters exist. A new bounded, in-memory job API reports real stage updates and returns individual photo, sheet, and PDF artifacts. The prior synchronous endpoint remains for compatibility.
- The workflow retains three stages. This task adds versioned first-use remote-photo consent persisted in localStorage, a review/revoke control, and a shared page-entry health probe with bounded retry/backoff reused by processing.
- A4 row placements now use the configured fixed left margin and row-major coordinates. Partial rows are left aligned in the Java output, PDF source, and frontend preview.
- API health remains a lightweight check and does not assert processing capability.

## Verification performed

- Node `v24.16.0`; `npm ci` passed.
- Frontend ESLint and strict TypeScript build pass; all 25 Node tests pass, including consent version and revocation tests.
- Java 25 `mvnw clean verify` passes: 63 tests, 0 failures, 0 errors, 2 skipped. Exact A4 row coordinates are checked for every quantity from 1 through 25.
- Focused real local ONNX tests passed 4/4 with ignored YuNet/MODNet files: blank-image YuNet and synthetic-image MODNet inference. Latest MODNet timings were 900 ms first inference and 381 ms repeated, with 20 MiB JVM-used memory; these are Windows synthetic results, not Linux, native peak-memory, or real portrait quality.
- New job-service/API tests passed for ordered stage reports, crop failure recovery data, one-job concurrency, cancellation, multipart result retrieval, and manual-crop continuation with detection legitimately skipped.
- Packaged JAR smoke with absolute local model paths reported the tool `AVAILABLE`; a generated blank image produced real YuNet `NO_FACE_DETECTED` and the expected failed/skipped stages.
- Production `GET /api/health` and `GET /api/tools` returned 200; `/api/tools` returned `AVAILABLE`. Vercel-origin CORS and job-route preflight returned 200.
- Production synthetic no-face multipart job returned 202; polling returned genuine `NO_FACE_DETECTED`, completed detection, and skipped downstream stages. This verifies route/model access and a failure path, not successful portrait processing.
- Local manual-mode HTTP flow with installed YuNet/MODNet completed the ten applicable stages and returned all four artifacts; detection was explicitly skipped. This was a blank synthetic image, not a portrait quality test.
- Current production health, tools, cross-origin health, preflight, job start, and job status checks succeeded at the HTTP layer. The generated synthetic job reached real face detection and returned the expected no-face processing result. No failed connectivity endpoint was reproduced.
- Docker, real-person image processing, successful positive face framing, MODNet quality on a portrait, and browser print-dialog behavior remain unverified.
- Browser E2E and responsive viewport verification could not run because the browser automation host was unavailable.

## Remaining blockers

- Verify cloud consent and cold-start transitions in a browser. Render logs and browser automation are not accessible here; use an approved portrait for a positive detection/MODNet production test.
- Verify a successful portrait job and result download with an approved, non-sensitive image, then test responsive layouts and print/cancel behavior in a real browser.
- Build and run the Docker image; measure Linux ONNX memory and cold-start behavior.
- Linux ONNX peak memory and latency remain unmeasured. Render Free is documented as 0.1 CPU / 512 MB; do not claim reliable inference until a real deployment measurement succeeds.
- No approved portrait fixture is available; real portrait face detection/framing and hair/shoulder segmentation quality remain unverified.
- Public cloud endpoints have no authentication or user-level rate limiter. The in-memory one-request semaphore is only a capacity guard.

See [Deployment](DEPLOYMENT.md), [Test Report](TEST_REPORT.md), and [Known Issues](KNOWN_ISSUES.md). No production deployment or dashboard setting was changed by this correction.
