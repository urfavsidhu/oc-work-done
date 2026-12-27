# Project Status

**Current task:** Passport Photo Maker functional repair and one-click automation on `premium-dashboard-v2`.

**Release state:** Windows preview preparation exists in the local working tree, but release verification is blocked; this is not a 1.0.0 release.

## Implemented

- Architecture, Spring Boot/React foundation, crop engine, A4 layout engine, versioned APIs, and responsive Passport Photo workspace.
- Manual crop and A4 generation remain available; YuNet-backed automatic face detection is connected when its local model is installed.
- YuNet 2023mar face detection through ONNX Runtime Java, using an explicitly installed checksum-pinned model. Inference never downloads model files.
- `POST /api/v1/passport/auto-process` reuses the crop, local MODNet background, A4 layout, and PDF engines. Its multipart response contains the photo, full-resolution A4 PNG, PDF, and processing manifest without Base64.
- Upload now starts the automatic workflow. Manual crop and multiple-face selection remain available when automation cannot safely continue.
- Local MODNet ONNX background-removal adapter behind a `BackgroundRemover` interface, with validated model metadata, bounded single-request inference, aspect-preserving preprocessing, soft alpha mapping, solid-color composition, and exact output dimensions.
- `POST /api/v1/passport/background` returns a no-store PNG. The frontend provides local processing action, blue default color picker, side-by-side original/result review, reprocessing, accept/reject, and feeds the selected version to A4 layout.
- The model setup script downloads only when explicitly run and verifies the pinned SHA-256. Model files are ignored by Git; inference has no network behavior.

## Model and privacy

- Selected artifact: MODNet photographic portrait matting ONNX, 25,888,640 bytes, SHA-256 `07c308cf0fc7e6e8b2065a12ed7fc07e1de8febb7dc7839d7b7f15dd66584df9`, Apache-2.0 metadata, source/revision `DavG25/modnet-pretrained-models@6563459`. Details and caveats are in `IMAGE_PROCESSING.md`.
- Photographs remain in-memory on the local backend and are not sent to remote AI or analytics services. Missing/invalid models produce `503 BACKGROUND_MODEL_UNAVAILABLE`.

## Verification

- Actual local model test passed twice on a generated synthetic silhouette with Java 21 and ONNX Runtime Java 1.23.2 CPU. First inference: 809 ms; warm repeat: 276 ms. The machine reports Windows x64 and 12 available processors; exact CPU name and system memory could not be read because Windows CIM access was denied.
- Observed JVM heap after inference: 38 MiB. Native ONNX memory and peak process memory were not measured.
- No approved real portrait fixture was available. Hair/shoulder quality, cluttered backgrounds, color spill, lighting, and portrait-specific accuracy are not visually verified.
- Backend clean verification passed 49 tests with one model-path-gated test skipped; the focused actual-model suite separately passed all 2 tests. Frontend tests, lint, strict typecheck, format check, and production build passed. Live API smoke returned 200 `image/png`, `Cache-Control: no-store`, and a decoded 413 × 531 output. Results are in `TEST_REPORT.md`.

## Phase 8 audit status

- Current frontend verification passed: 8 tests, ESLint, TypeScript strict check, Prettier check, and Vite production build.
- Backend verification of the current worktree is blocked: the available JDK is 21 while the project targets Java 25; stale Java 25 class files also prevented incremental tests, and Maven clean could not remove the existing target directory.
- Automated one-click route coverage is added. Browser end-to-end testing and approved portrait visual review have not been performed.
- Runtime YuNet model checksum validation and actual ONNX blank-image inference were verified with Java 25.
- Release readiness is **NOT READY**. See `TEST_REPORT.md` for the evidence matrix and checklist. Phase 9 prepares a preview package, but no release artifact was built.

## Remaining limitations

- No approved real portrait fixture was supplied. Positive real-portrait detection, full-body/edge cases, and actual crop framing remain visually unverified.
- Background-removal visual quality cannot be guaranteed; the user must review the result.
- The one-click pipeline uses the default 35 × 45 mm preset; alternate presets are not wired through MODNet.
- PDF A4 page size is integration-tested. Real browser print-dialog invocation and physical printer scaling remain unverified; choose A4 and actual size / 100%.
- Model registry status checks for both files' presence; full checksum/metadata validation occurs when each processing adapter initializes.
- Gemini and other remote image analysis are excluded under the local-only photo privacy requirement.

- Background-removal visual quality cannot be guaranteed; the user must review the result.
- Only the default 35 × 45 mm preset is wired to the background endpoint.

## Phase 9 release preparation

- Added the Spring Boot `release` profile to serve the built React assets from the same origin as the API and forward `/passport-photo` to the React entry point.
- Added Windows build/package scripts and a launcher with fixed loopback port 8080, readiness polling, browser opening, duplicate-instance recognition, port conflict reporting, and Ctrl+C shutdown.
- Added installation, user, troubleshooting, release notes, and dependency/model license preparation docs. The model and Java runtime are not bundled.
- Frontend tests/lint/typecheck/format/build passed on 2026-12-23. Backend packaging could not be run: `java -version` reports Java 8.0.513 and Maven Wrapper bootstrap fails in this environment.
- The JAR, clean-environment install, launch, direct route refresh, workflow, model inference, offline mode, and uninstall were not verified. No `artifacts` distribution was produced.
- **Version decision:** remain at `0.1.0-SNAPSHOT`; do not label or publish as 1.0.0 until the Phase 8 checklist and Phase 9 release verification pass.
- No PWA was added because it cannot launch the backend and does not improve this local launcher workflow.

## UI redesign and visual enhancement

- Refreshed the React shell, responsive navigation, dashboard hero and tool card, privacy panel, shared design tokens, buttons, fields, workflow stepper, and workspace surfaces.
- Kept the typed tool registry, API client, async hooks, request/error states, and Passport Photo event handlers unchanged. Corrected the workspace footer copy to reflect optional local background removal.
- Left `CropEditor` coordinate math, source-to-display scaling, aspect ratio, DOM dimensions, zoom behavior, pointer/keyboard controls, and component code unchanged. Styling only around its existing frame remains within the same 650 px maximum editor width.
- Before and after frontend checks: 8 workflow tests, lint, typecheck, format check, and production build. Browser automation is not present, so actual viewport rendering and full upload-to-A4 interaction were not re-run in a browser.
- Phase 7 is still incomplete: no face detector, and background-removal model/portrait quality remains limited as described above.

## Premium Productivity Toolbox Dashboard V2

- Replaced the sidebar dashboard shell with a responsive horizontal navigation header, mobile menu, backend status strip, and footer.
- Replaced the accumulated dark/blue stylesheet with one light monochrome design system, centered compact hero, horizontal navigation, and no sidebar or hero illustration. Added a typed 37-entry catalog, featured services, instant search, combined categories, support sections, and the requested first 12 service order.
- The local catalog renders without `GET /api/tools`. Passport Photo Maker has independent `implemented` status and an Available workspace route; backend processing availability is stored separately. Future services remain Coming Soon with no processing interfaces. A backend outage no longer hides cards, displays a blocking banner, or blocks search/filtering.
- Added frontend architecture, design-system, catalog, and tool-addition documentation. The Passport Photo API client and workflow handlers, crop calculations, and backend are unchanged.
- Vercel deployment was not configured. The existing local API client/origin policy still permits only loopback API calls, so a hosted Vercel page is not integrated with the local Java backend.
- Frontend verification after the mandatory correction passed: 16/16 tests, lint, strict typecheck, format check, and production build. Microsoft Edge headless could not capture screenshots because its GPU process exited fatally; no browser E2E/viewport comparison or upload-to-A4 run was completed.
- Local API smoke could not verify this backend: port 8080 is occupied by an Oracle `TNSLSNR` process and returned HTTP 401.
- Phase 7 face detection limitations, optional model requirements, and Phase 9 release blockers remain unchanged.

**Next recommended task:** Run the release build on Java 25, test the single-origin JAR and Windows launcher in a clean Windows VM, and resolve the detector, license, browser-workflow, and security review blockers before considering Version 1.0.0.
