# Project Status

**Current phase:** Phase 5 — REST API Integration (implemented and verified)

## Implemented

- Java 21/Spring Boot local API foundation, React dashboard shell, crop/image engine, and deterministic A4 layout renderer.
- Versioned endpoints: `GET /api/v1/passport/presets`, `POST /detect`, `/crop`, and `/layout`; existing health/tools endpoints remain.
- Validated DTOs, structured detection/crop results, safe error responses, JPEG/PNG binary responses, and request/decoded/output limits.
- Loopback Host, exact Origin, and cross-site Fetch Metadata checks; POST CORS restricted to the configured frontend origin.
- Request-scoped in-memory processing; no persistent photo storage.
- MockMvc integration tests for manual/automatic crop, detection states, layout, overflow, content types, invalid/oversized images, and local request protections.

## Not implemented / limitations

- No concrete YuNet/OpenCV face detector or model. Production `/detect` and AUTO `/crop` return `503 MODEL_UNAVAILABLE`; integration tests use a deterministic mock detector.
- Passport Photo Maker remains `COMING_SOON` because no upload UI exists.
- Background removal and printing are not implemented.
- Per-session API capability and real embedded-container multipart cleanup verification remain open.
- No Python prototype source or approved portrait samples were found; no photo visual-quality claim is made.

## Verification

Backend `verify` passed: 44 tests, 0 failures, 0 errors, 0 skipped, on Java 21 with Maven 3.9.12. Demo tests write to ignored workspace-local `backend/target/test-output` because restricted system-temp cleanup failed in this environment. Maven Wrapper bootstrap failed before launch; direct Maven was used. See `TEST_REPORT.md`.

## Next recommended task

Resolve local detector/model integration and inspect API security with real embedded-container tests before implementing the frontend photo workflow. Keep background removal and printing in separate approved phases.
