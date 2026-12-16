# Test and Verification Report

## Phase 1 — Architecture and Documentation

- **Status:** Documentation phase complete; application verification not applicable.
- **Automated tests:** Not run. No build manifests, source code, test framework setup, or test fixtures exist.
- **Builds:** Not run for the same reason.
- **Repository inspection:** Confirmed the workspace initially contained only `.git` and `AGENTS.md`; no application files or Python prototype were found.
- **Documentation review:** Confirmed the requested architecture, module contract, six ADRs, privacy guidance, Python-reference limitation, status, and handover documents exist. This is a file-presence review, not an automated link or Markdown lint check.

For Phase 1, no application test or build was run. Future implementation phases should append or replace this report with exact commands, outcomes, and unresolved failures.

## Phase 2 — Full-Stack Foundation

- **Backend compilation and package:** Passed with Java 21.0.12.1 using `backend\mvnw.cmd --batch-mode clean verify` (Maven 3.9.12, Spring Boot 3.5.16).
- **Backend tests:** Passed: 5 tests, 0 failures, 0 errors, 0 skipped. Covered health, tool metadata/availability, standardized unknown-route and unsupported-method errors, and dev CORS allow/deny behavior.
- **Live health endpoint:** Passed on configured port `18081`: `GET http://127.0.0.1:18081/api/health` returned status `ok`.
- **Live tools endpoint:** Passed on port `18081`; Passport Photo Maker metadata returned with `COMING_SOON` availability.
- **Frontend lint:** Passed: `npm.cmd run lint`.
- **Frontend type check:** Passed: `npm.cmd run typecheck`.
- **Frontend format check:** Passed: `npm.cmd run format:check`.
- **Frontend production build:** Passed: `npm.cmd run build` (Vite 8.4.4).
- **Frontend/backend API smoke:** Passed: `npm.cmd run smoke:api` with API base `http://127.0.0.1:18081/api`; health, tools, and the allowed origin were verified.
- **Lockfile install:** Passed: `npm.cmd ci --no-audit --no-fund` installed 139 locked packages.
- **Loopback binding:** `netstat` confirmed `127.0.0.1:18081` was the listening address. `Get-NetTCPConnection` was permission-denied by Windows policy.
- **Environment:** `npm.cmd` was used because PowerShell blocked `npm.ps1`. Registry downloads required elevated network access.
- **Warnings:** Mockito reported dynamic Java-agent loading during tests. Tests still passed.

No crop engine or image-processing service was built or tested in Phase 2.

## Phase 3 — Crop Engine Foundation

- **Backend clean verification:** Passed using Java 21.0.12.1 and installed Maven 3.9.12: `mvn.cmd --batch-mode -Duser.home=C:\Users\sidha clean verify` from `backend/`. Wrapper bootstrap failed before launch with a PowerShell null-array error; direct Maven was used.
- **Backend tests:** 22 tests passed, 0 failures/errors/skips. Coverage includes bounded synthetic image decode, EXIF, crop geometry, manual crop validation, exact output pixels, and synthetic manual-demo output.
- **Detector integration and visual portrait review:** Not run because no concrete detector/model or approved portrait samples were included.

## Phase 4 — A4 Photo Layout Engine

- **Backend clean verification:** `mvn.cmd --batch-mode -Duser.home=C:\Users\sidha clean verify` passed on Java 21.0.12.1 / Maven 3.9.12: 33 tests, 0 failures, 0 errors, 0 skipped.
- **Layout math:** Tests passed for 187 mm complete row width, 11.5 mm centered side margins, 5 columns, 5 rows, 25-photo capacity, 237 mm used height for five rows, 50 mm remaining bottom area, partial-row centering, overflow rejection, negative/invalid spacing/margins, 150 DPI/custom preset, and raster clipping/overlap checks.
- **Rendering:** Tests passed for the 2480 × 3508 full A4 image and 1240 × 1754 proportional preview; white canvas, native-sized photos, and mismatched tile rejection were checked.
- **Synthetic preview output:** Generated and visually inspected `backend/output/a4-preview/a4-sheet-full.png` (2480 × 3508) and `backend/output/a4-preview/a4-sheet-preview.png` (1240 × 1754). They contain generated vector illustrations, not user photographs, and are Git-ignored local artifacts.
- **Photo visual quality / print validation:** Not evaluated. Synthetic illustrations verify layout placement only; no approved photographs, printer APIs, print calibration, or jurisdiction-specific compliance are included.
- **Build wrapper:** The Maven Wrapper still fails before Maven launch in this environment; direct installed Maven 3.9.12 with explicit Java 21 was used. Existing Mockito dynamic-agent warning remains non-fatal.

## Phase 3 — Crop Engine Foundation

- **Backend clean verification:** Passed using Java 21.0.12.1 and installed Maven 3.9.12: `mvn.cmd --batch-mode -Duser.home=C:\Users\sidha clean verify` (executed from `backend/`). Maven Wrapper bootstrap itself failed before launch in this environment with a PowerShell `Cannot index into a null array` error; direct Maven was used for verification.
- **Backend tests:** Passed: 22 tests, 0 failures, 0 errors, 0 skipped. Includes 5 foundation API tests, 9 deterministic crop/preset/manual-crop geometry tests, 6 synthetic image validation/EXIF tests, 1 exact-output rendering test, and 1 standalone demo test.
- **Preset/output dimensions:** Automated assertion passed for default 35 × 45 mm at 300 DPI → 413 × 531 px; configurable square preset geometry also passed.
- **Image loading:** Synthetic content tested PNG decode, invalid/corrupt data, encoded-byte limit, decoded-pixel limit, RGB normalization, and JPEG EXIF orientation 6.
- **Crop geometry:** Synthetic boxes tested portrait/full-body/landscape inputs, several resolutions, four image boundaries, no face, multiple faces and explicit selection, low confidence, tiny face, insufficient source resolution, invalid manual coordinates/aspect, and valid manual crop.
- **Visual quality:** Not reviewed. No approved non-sensitive portrait samples were available. Automated geometry passing does not establish visual suitability.
- **Face detector integration:** Not run. YuNet/OpenCV API, model capability, and MIT license were researched, but the selected JVM native artifact stalled at approximately 36 MB during resolution; it was removed. No model was downloaded or committed. Concrete detection and CPU performance remain blockers.
- **Standalone image output demo:** Passed with a generated synthetic PNG (not a person/photo); it wrote a temporary JPEG and re-read it as exactly 413 × 531 pixels. No user photograph was generated or reviewed.
- **Frontend checks:** Not rerun; no frontend source changed.
- **Warnings:** Existing Mockito dynamic-agent warning remains during Spring API tests.
## Phase 5 � REST API Integration

- **Backend clean verification:** `mvn.cmd --batch-mode -Duser.home=C:\Users\sidha clean verify` passed on Java 21.0.12.1 / Maven 3.9.12: 44 tests, 0 failures, 0 errors, 0 skipped; packaged the Spring Boot JAR.
- **API tests:** 11 integration tests across detector-unavailable fallback and MockMvc endpoint coverage. Tests exercised presets, valid JPEG/PNG input, invalid/corrupt/unsupported input, manual crop, automatic crop through a deterministic mock, no/low/multiple face states and selection, layout PNG generation, overflow, validation, error payloads, Origin/Host/Fetch Metadata restrictions, and upload limits.
- **Production detection:** Unavailable. No model or native inference library is shipped; the runtime fallback returns `503 MODEL_UNAVAILABLE`. Mock detector tests verify API adaptation only, not inference quality.
- **Security boundary:** Local API checks and MockMvc request-size cases passed. Real embedded-server validation of multipart temporary-file cleanup was not run; no permanent application photo storage exists.
- **Environment:** `mvnw.cmd` bootstrap failed before Maven launch with the existing PowerShell null-array error. Installed Maven 3.9.12 was used. System-temp cleanup failed under workspace restrictions, so two demo tests now write synthetic artifacts under ignored `backend/target/test-output`. Dependency-cache/build access required the managed elevated runner.
- **Frontend:** Not changed or rerun; no photo UI was part of Phase 5.
- **Visual quality:** Not evaluated with portraits; no approved sample photos were available.
## Phase 6 - Dashboard and Passport Photo Frontend

- **Node/npm:** Node.js 24.16.0 and npm 11.13.0.
- **Frontend tests:** `npm.cmd test` passed: 8 tests, 0 failures. Coverage includes portrait, landscape and long-source crop geometry, 7:9 aspect, source-pixel coordinate mapping for different source/display dimensions, JPEG/PNG size/type checks, decoded side/pixel limits, default A4 capacity (25), changed row width, and invalid layout settings.
- **Static checks/build:** `npm.cmd run lint`, `npm.cmd run typecheck`, `npm.cmd run format:check`, and `npm.cmd run build` passed.
- **Frontend API smoke:** `npm.cmd run smoke:api` passed against a local Spring Boot process on port 18082; health, authoritative tool metadata, and allowed-origin CORS were received.
- **Live synthetic API workflow:** Submitted a generated non-sensitive portrait through multipart manual crop and then five repeated crop images to layout. Crop returned `200 image/jpeg`; layout returned `200 image/png` with a 2480 by 3508 pixel sheet. Detection returned the expected `503 MODEL_UNAVAILABLE` response. The generated sheet was verified by PNG signature; no person photograph was used.
- **Workflow behavior:** The UI uses the backend preset registry and tools availability, manual crop endpoints and layout endpoint. Automatic detection displays the backend's unavailable status and never fabricates a result. Requests can be aborted client-side; stale results are ignored and object URLs are revoked on replacement/reset.
- **Limitations:** No browser automation package or browser viewport suite was available. The complete visual pointer/file-picker journey was not run in a browser. Focused Node tests validate shared workflow math; backend MockMvc coverage from Phase 5 validates crop/layout/failure responses. No portrait visual quality or jurisdiction compliance is claimed.
- **Dependency setup:** An attempt to install a DOM test framework stalled on npm registry access and was stopped. Tests use Node's built-in test runner, so no new test dependency or lockfile entry was added.
