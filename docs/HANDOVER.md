# Developer Handover

## Product purpose

OC Work Done is a local-first toolbox for everyday tasks. Passport Photo Maker is the first tool. Uploaded images are processed by the loopback Java backend and are not retained by application code. No cloud processing, printing, database, or accounts are implemented.

## Current implementation status

Phases 1–7 cover architecture/documentation, full-stack foundation, crop and A4 engines, REST integration, responsive frontend, and local AI portrait background removal. Phase 8 audited the current tree and updated the frontend API URL guard and model checksum check. Frontend verification passes, but backend verification of the current tree is blocked by the Java 25/JDK 21 mismatch and inaccessible stale target artifacts. The Passport Photo workflow supports upload, manual crop, preview, optional local MODNet background replacement, user selection of original or generated crop, A4 layout, and PNG download. Automatic face detection remains unavailable; no concrete detector or model is installed. The module registry should continue to reflect the incomplete overall tool status.

## Important decisions

- Modular monolith: Spring Boot REST and orchestration, pure Java crop/layout logic, React/TypeScript presentation.
- `BackgroundRemover` is a replaceable feature port; `OnnxBackgroundRemover` isolates ONNX Runtime. The model session loads from an explicit local path, and processing code never downloads models.
- MODNet photographic portrait matting ONNX is pinned by SHA-256 and license/provenance notes in `IMAGE_PROCESSING.md`. Model files are not committed and must be obtained with the explicit verification script.
- Model inference is CPU-only, bounded to one concurrent call, and output masks are soft alpha composites. Users review results; quality is not guaranteed.
- Default replacement blue is `#2563EB`. Background processing occurs after cropping and retains exact crop dimensions.
- No real portrait quality review was performed because approved non-sensitive portrait fixtures were unavailable.

## Repository navigation

- `backend/src/main/java/com/ocworkdone/passport/background/`: processing port, MODNet input transform, ONNX adapter, matte restoration, and compositing.
- `backend/src/main/java/com/ocworkdone/passport/api/`: versioned REST endpoints and request/response DTOs.
- `backend/src/main/java/com/ocworkdone/passport/application/`: orchestration for crop, background, and A4 operations.
- `frontend/src/features/passport-photo/`: upload, crop, background review, and A4 workspace.
- `frontend/src/api/`: typed API client.
- `docs/API_CONTRACTS.md`: endpoint contracts and examples.
- `docs/IMAGE_PROCESSING.md`: model provenance, preprocessing, measurements, and visual limitations.
- `docs/TEST_REPORT.md`: phase-by-phase executed verification.

## Setup, build, and test

Use the Java version recorded in `backend/pom.xml`, Node 24 or 26, Git, and Maven Wrapper. From the repository root, install the model explicitly with `powershell -ExecutionPolicy Bypass -File .\scripts\download-modnet.ps1`; verify the output SHA-256 printed by the script. From `backend/`, run `\.mvnw.cmd spring-boot:run`. Set `OC_WORK_DONE_MODNET_PATH` if the model is outside `backend/models/`.

From `backend/`, run `.\mvnw.cmd clean verify`. From `frontend/`, run `npm.cmd ci`, `npm.cmd test`, `npm.cmd run lint`, `npm.cmd run typecheck`, `npm.cmd run format:check`, and `npm.cmd run build`. See `DEVELOPMENT_SETUP.md` and `TEST_REPORT.md` for environment-specific command caveats.

## Known issues

- No automatic face detector is configured; face detection and automatic crop return `MODEL_UNAVAILABLE`.
- Background model visual quality is unverified on real portraits; no decontamination/guided refinement has been added.
- One synchronous ONNX inference is allowed at a time; the request waits on the permit and backend cancellation is not implemented.
- The API currently accepts the default 413 × 531 crop for background processing.
- System peak native memory and detailed processor model were unavailable to the test environment.
- Full browser/device end-to-end testing is not available yet.

## Completed phases and current phase

Phases 1–7 implementation work is present. Phase 8 audit is documented, but the current backend tree is not verified and release readiness is **NOT READY**. Frontend checks passed. See `docs/TEST_REPORT.md` for exact current evidence and blocked checks; older phase results there are historical.

## Next recommended task

First run `mvnw.cmd clean verify` on Java 25 in an environment able to clean `backend/target`, then address any current failures and rerun the model checksum/inference tests. After that, evaluate/install a local face detector and verify the complete workflow using approved non-sensitive portrait fixtures and browser automation. Do not package until the release checklist in `docs/TEST_REPORT.md` is resolved.

## Outstanding decisions

- Which local face detector/model and redistribution source to approve.
- Which approved portrait fixtures can be used for hair, shoulder, and difficult-background review.
- Whether the current MODNet quality is acceptable for the intended product after that visual review.
