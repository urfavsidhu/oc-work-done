# Project Status

**Current task:** Vercel and Render deployment repair, branch `premium-dashboard-v2`.

**Release state:** Not deployed and not release-ready. No Vercel/Render service was changed. No live service URL or credentials were supplied.

## Current implementation

- Java 25 Spring Boot modular monolith; React 19 / TypeScript / Vite frontend.
- Local mode remains default, loopback-only. A dedicated `cloud` profile binds to `0.0.0.0`, uses Render's `PORT`, requires exact origin and host allowlists, and bounds image requests/concurrency.
- The frontend has a consent gate before any photo is sent to a configured remote HTTPS backend. Local mode needs no cloud consent.
- `backend/Dockerfile` is a two-stage Java 25 build and non-root runtime. Docker context is `backend/`. Models are excluded by default; the opt-in build step downloads pinned files and checks SHA-256.
- Vercel SPA routing config is present. Production builds have no localhost API fallback; `VITE_API_BASE_URL` must be configured explicitly.
- YuNet and MODNet Java ONNX Runtime adapters and one-click processing exist. The default container has no models, so both model-dependent operations report unavailable until model files are explicitly provisioned.
- API health remains a lightweight check and does not assert processing capability.

## Verification performed

- Node `v24.16.0`; `npm ci` passed.
- Frontend typecheck passed, ESLint passed, 19/19 Node tests passed (including API URL validation), and Vite production build passed.
- Java 25 backend `clean verify` passed after making `ApiFoundationTest` independent of ignored local model files: 55 tests, 0 failures, 0 errors, 0 skipped.
- Cloud MockMvc tests passed 3/3 during that run, covering configured cross-site origin, CORS preflight, rejected origin, and rejected host.
- Real local YuNet and MODNet ONNX tests passed in that run. This is not portrait-quality evidence.
- `docker` is unavailable in this environment. Docker image build and container startup are blocked. Separately, the packaged JAR was started with the cloud profile on `PORT=18081`; its health endpoint returned `ok` and its startup log confirmed that port. Windows denied `Get-NetTCPConnection` access, so live socket-address inspection was unavailable; the profile config explicitly sets `server.address: 0.0.0.0`.
- `git fetch` was blocked by `.git/FETCH_HEAD` permission; `git ls-remote` could not reach GitHub. Local `HEAD` and cached `origin/premium-dashboard-v2` both show `06de16a` at inspection time, but a fresh remote check is unavailable.

## Remaining blockers

- Build and run Docker, then verify cloud-profile health, CORS preflight, rejection cases, and bounded processing inside the container.
- Build and run Docker, then verify cloud-profile health, CORS preflight, rejection cases, and bounded processing.
- Configure an actual Render hostname and Vercel `VITE_API_BASE_URL`; run live frontend/backend connectivity and consent tests.
- Current Render Free plan is documented as 0.1 CPU / 512 MB, with idle spin-down and ephemeral filesystem. Linux ONNX peak memory and realistic photo-processing success have not been measured. Do not claim reliable photo processing on Free.
- Model source cards declare MIT (YuNet) and Apache-2.0 (MODNet), with SHA-pinned build scripts. Review current terms/data provenance before enabling model inclusion.
- No approved portrait fixture or browser E2E run is available. Detection/framing and matting quality are not verified on real portraits.
- Public cloud endpoints have no authentication or user-level rate limiter. The in-memory one-request semaphore is only a capacity guard.

See [Deployment](DEPLOYMENT.md), [Test Report](TEST_REPORT.md), and [Known Issues](KNOWN_ISSUES.md). No main merge or external deployment was performed.
