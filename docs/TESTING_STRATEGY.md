# Testing Strategy

## Backend

- Pure unit tests cover preset rounding, crop framing with synthetic face boxes, resolution variation, landscape/full-body sources, boundary refusal, face failure states, multiple-face selection, and manual crop bounds/aspect/resolution.
- Image adapter tests generate synthetic PNG/JPEG content in memory and cover format rejection, corruption, byte/pixel limits, RGB normalization, and EXIF orientation.
- Service tests verify exact rendered pixel dimensions.
- OpenCV/YuNet integration tests require a separately reviewed local model and should remain separate from deterministic geometry tests. No model or approved portrait fixture is checked in; detector performance/visual behavior is not yet verified.
- HTTP upload protections, request limits, and endpoint behavior are not implemented and cannot yet be tested.

## Frontend

The existing shell checks remain lint, TypeScript, formatting, and production build. Crop UI tests are deferred until that UI is approved and implemented.

## Commands

From `backend/` on Windows with Java 21:

```powershell
.\mvnw.cmd --batch-mode clean verify
```

Standalone crop output can be generated without the frontend using `scripts/run-crop-demo.ps1`; see [Image Processing](IMAGE_PROCESSING.md#local-manual-crop-demo). Use synthetic or explicitly approved non-sensitive photos only.

## Visual quality and reporting

Geometry and validation are deterministic assertions. Visual quality is a separate manual review of generated outputs with approved sample images, and must report the exact preset, source type, and detector/model version. No approved visual samples were available for this phase, so no visual-quality claim is made. Report exact commands and actual results in `TEST_REPORT.md`; never imply a skipped model integration check passed.
