# Developer Handover

## Product purpose

OC Work Done is a local-first productivity toolbox. Passport Photo Maker is its first planned module; portrait processing is intended to remain on the user's computer.

## Current implementation status

Phases 1–4 are complete for their scoped foundations. The backend includes bounded JPEG/PNG input with EXIF correction, preset-based crop geometry and manual validation, exact-size photo rendering, and a deterministic A4 layout/sheet/preview engine. The A4 renderer accepts only photos already rendered to the configured preset dimensions. There is no web upload or crop/sheet UI; Passport Photo Maker remains `COMING_SOON`. Automatic face detection, background removal, and printing are not implemented.

## Important architecture decisions

- Java 21 / Spring Boot modular monolith under `com.ocworkdone`; React/TypeScript remains presentation-only.
- Crop and A4 layout math are separate pure Java services under `passport.domain` and `passport.layout`; Java2D rendering is isolated from the layout calculator.
- Layout math uses millimeters. Every absolute pixel position is rounded independently with decimal `HALF_UP`; rounded output pixels do not assert exact physical print size.
- The A4 engine never shrinks photos to fit. It rejects invalid geometry/capacity and validates the rounded raster placements.
- YuNet was evaluated, but no concrete OpenCV native adapter/model was included because the candidate native package stalled during dependency resolution and no model was approved.
- Synthetic generated sample previews are safe local artifacts; user photographs and model binaries are not checked in.

## Repository navigation

- `backend/src/main/java/com/ocworkdone/passport/image/`: bounded decoder, image limits, normalized raster.
- `backend/src/main/java/com/ocworkdone/passport/domain/`: photo preset, crop rectangle/calculator, statuses, framing rules.
- `backend/src/main/java/com/ocworkdone/passport/face/`: replaceable detection API/value types.
- `backend/src/main/java/com/ocworkdone/passport/layout/`: paper/config values, A4 calculator, placements, renderer, synthetic preview generator.
- `backend/src/main/java/com/ocworkdone/passport/application/PhotoCropService.java`: crop orchestration and rendering.
- `backend/src/test/java/com/ocworkdone/passport/`: deterministic image, crop, layout, and renderer tests.
- `scripts/run-a4-preview.ps1`: Windows helper for generating synthetic A4 full/preview PNGs.
- `backend/output/a4-preview/`: generated local preview artifacts (Git ignored).
- `docs/IMAGE_PROCESSING.md`: image/crop/layout formulas, demo commands, limitations.
- `docs/TESTING_STRATEGY.md` and `docs/TEST_REPORT.md`: verification plan and actual results.

## Build and test

Use Java 21. Standard Windows command from `backend/` is `.\mvnw.cmd --batch-mode clean verify`. In this environment the wrapper bootstrap fails before starting Maven; direct Maven 3.9.12 with explicit Java 21 passed the 33-test suite. Generate synthetic A4 sheets with `.\scripts\run-a4-preview.ps1`; it refuses to overwrite an existing output directory. See IMAGE_PROCESSING.md.

## Known issues

- No concrete face detector adapter or YuNet ONNX file; automatic detection and CPU performance are unverified.
- Crop framing defaults are initial heuristics and need approved visual evaluation.
- A4 previews use synthetic illustrations and validate raster geometry; they are not a print workflow or jurisdiction-specific photo compliance check.
- No upload, preview UI, or upload-specific local API protections exist.
- Python prototype remains unavailable.

## Completed phases

- Phase 1 — Architecture and Documentation.
- Phase 2 — Full-Stack Foundation.
- Phase 3 — Crop Engine Foundation.
- Phase 4 — A4 Photo Layout Engine.

## Next recommended task

Resolve the Phase 3 detector/model decision and review crop framing with approved portraits. Then plan the local upload API and frontend flow as its own phase. Do not implement printing or background removal without an approved phase.

## Outstanding decisions

- Whether/how to ship separately licensed YuNet weights and which native platforms to support.
- Jurisdiction-specific crop framing profiles.
- Upload API host/origin capability defense, request limits, cancellation, and response format.
- Any future print workflow, calibration, and paper handling.
