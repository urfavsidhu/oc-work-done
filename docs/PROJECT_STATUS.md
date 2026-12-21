# Project Status

**Current phase:** Phase 8 — Quality Assurance and Security Audit (audit documented; release readiness blocked)

## Implemented

- Architecture, Spring Boot/React foundation, crop engine, A4 layout engine, versioned APIs, and responsive Passport Photo workspace.
- Manual crop and A4 generation; automatic face detection remains unavailable because no concrete face detector/model is installed.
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
- The configured face detector remains unavailable. Browser end-to-end testing and approved portrait visual review have not been performed.
- The frontend API client now rejects API base URLs outside loopback. Runtime model checksum validation was added but still needs Java verification.
- Release readiness is **NOT READY**. See `TEST_REPORT.md` for the evidence matrix and checklist. Do not package until blockers are resolved.

## Remaining limitations

- Automatic face detection and auto-crop are still unavailable.
- Background-removal visual quality cannot be guaranteed; the user must review the result.
- Only the default 35 × 45 mm preset is wired to the background endpoint.
- Printing and other productivity tools are not implemented.

**Next recommended task:** Run a clean Java 25 backend verification in a supported environment, then resolve detector/model and browser-test blockers before considering release packaging.
