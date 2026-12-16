# Developer Handover

## Product purpose

OC Work Done is a local-first productivity toolbox. Passport Photo Maker is its first planned module; portrait processing is intended to remain on the user's computer.

## Current implementation status

Phases 1–3 have been completed. Phase 3 provides bounded JPEG/PNG input decoding with EXIF orientation, configurable photo presets, a pure crop calculator, manual crop validation, a replaceable face detection contract, and exact-size crop rendering. There is no HTTP photo route or finished UI; Passport Photo Maker remains `COMING_SOON`. Background removal, A4 layout, and printing are absent.

## Important architecture decisions

- Java 21 / Spring Boot modular monolith under `com.ocworkdone`; React/TypeScript remains presentation-only.
- Crop framing consumes detection results but has no OpenCV dependency.
- `FaceDetector` is a replaceable boundary. YuNet was evaluated, but no concrete native adapter/model was included because the candidate multi-platform native package stalled during dependency resolution and no model was approved.
- Millimeters define preset geometry. Raster conversion is decimal HALF_UP; rounded dimensions do not assert exact physical print size.
- User images and model binaries are not checked into the repository.

## Repository navigation

- `backend/src/main/java/com/ocworkdone/passport/image/`: bounded decoder, image limits, normalized raster.
- `backend/src/main/java/com/ocworkdone/passport/domain/`: preset, crop rectangle/calculator, statuses, framing rules.
- `backend/src/main/java/com/ocworkdone/passport/face/`: replaceable detection API and value types.
- `backend/src/main/java/com/ocworkdone/passport/application/PhotoCropService.java`: orchestration and exact-size render.
- `backend/src/test/java/com/ocworkdone/passport/`: deterministic crop, input adapter, rendering tests.
- `backend/src/main/java/com/ocworkdone/passport/demo/ManualCropDemo.java` and `scripts/run-crop-demo.ps1`: frontend-independent crop output.
- `docs/IMAGE_PROCESSING.md`: formats, coordinate contract, YuNet evaluation, limits, known gaps.
- `docs/TESTING_STRATEGY.md` and `docs/TEST_REPORT.md`: verification plan and results.
- `docs/PRIVACY_AND_SECURITY.md`: local-data and web threat boundaries.

## Build and test

Use Java 21. Standard Windows command from `backend/` is `.\mvnw.cmd --batch-mode clean verify`. In this environment, the wrapper bootstrap fails before starting Maven; direct Maven 3.9.12 with explicit Java 21 passed instead (22 tests). The manual demo accepts input/output plus source-pixel crop x/y/width/height; its synthetic-input test passed. See IMAGE_PROCESSING.md.

## Known issues

- No concrete face detector adapter or YuNet ONNX file is installed; automatic detection has not been smoke-tested.
- OpenCV native runtime requirements and CPU performance need evaluation after selecting a distribution.
- Crop framing defaults are initial heuristics and require approved visual review.
- No upload, progress/cancellation, preview UI, or upload-specific local API protections exist.
- Python prototype remains unavailable.

## Completed phases

- Phase 1 — Architecture and Documentation.
- Phase 2 — Full-Stack Foundation.
- Phase 3 — Crop Engine Foundation.

## Current phase and next recommended task

Phase 3 crop foundation is implemented and deterministic tests pass, with detector integration and visual review blockers described above. Next, select and verify a native OpenCV Java distribution/model, add detection integration tests, and review crops visually with approved sample images. Scope upload API and UI as a separate phase.

## Outstanding decisions

- Whether and how to ship separately licensed YuNet weights, and which native platforms to support.
- Jurisdiction-specific framing profiles and confidence/manual-only behavior.
- Upload API host/origin capability defense, limits, cancellation, and response format.
