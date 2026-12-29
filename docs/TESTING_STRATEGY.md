# Testing Strategy

## Backend

- Pure unit tests cover preset rounding, crop framing with synthetic face boxes, resolution variation, landscape/full-body sources, boundary refusal, face failure states, multiple-face selection, and manual crop bounds/aspect/resolution.
- Image adapter tests generate synthetic PNG/JPEG content in memory and cover format rejection, corruption, byte/pixel limits, RGB normalization, and EXIF orientation.
- Service tests verify exact rendered pixel dimensions.
- Layout unit tests verify millimeter formulas, configurable maximum 25-photo capacity, left-aligned incomplete rows, invalid geometry, DPI/preset variation, per-position pixel rounding, clipping, and overlap. Frontend tests verify the six-photo initial quantity and local browser-rendered positions for 1 through 25 copies.
- Renderer tests verify exact A4 and preview dimensions, white canvas margins, native-size photo placement, and rejection of mismatched photo images.
- `A4PreviewDemoTest` writes a complete temporary sheet from generated vector illustrations; these are synthetic non-sensitive samples and are not treated as visual proof of passport-photo quality.
- OpenCV/YuNet integration tests require a separately reviewed local model and should remain separate from deterministic geometry tests. No model or approved portrait fixture is checked in; detector performance/visual behavior is not yet verified.
- MockMvc tests cover multipart endpoints, valid and malformed images, mocked detection warnings/multiple faces, manual and automatic crop paths, layout PNG generation/overflow, response types, origin/host/fetch checks, and request size limits. They do not exercise real container temp-file cleanup. The production detector fallback is separately verified as `503 MODEL_UNAVAILABLE`.

## Frontend

The frontend's Node test suite covers fixed-ratio crop geometry, portrait/landscape/full-body source bounds, mapping displayed deltas back to oriented source pixels, image type/size checks, A4 capacity, absolute placement rounding, PNG density metadata, and PDF structure. Static verification runs ESLint, strict TypeScript, Prettier, and the Vite production build. `npm.cmd run test:e2e` runs Microsoft Edge through Playwright using a fully mocked API and a generated transparent PNG; it checks upload-to-result navigation, local recoloring, copy-count changes, and mobile overflow. This validates browser UI/data flow only. Real detector, model quality, deployment, and printing still require the evidence described in `TEST_REPORT.md`.

## Commands

From `backend/` on Windows with Java 25:

```powershell
.\mvnw.cmd --batch-mode clean verify
```

From `frontend/` with Node 24 or 26:

```powershell
npm.cmd test
npm.cmd run lint
npm.cmd run typecheck
npm.cmd run format:check
npm.cmd run build
npm.cmd run test:e2e
```

Standalone crop output can be generated without the frontend using `scripts/run-crop-demo.ps1`; see [Image Processing](IMAGE_PROCESSING.md#local-manual-crop-demo). Use synthetic or explicitly approved non-sensitive photos only.

Generate full-resolution and preview A4 PNGs with synthetic illustrations using `scripts/run-a4-preview.ps1`; see [A4 layout details](IMAGE_PROCESSING.md#a4-sheet-layout-and-rendering).

## Visual quality and reporting

Geometry and validation are deterministic assertions. The generated synthetic A4 preview can be reviewed for placement/spacing, but is not a photograph and is not a passport compliance test. Photo visual quality requires approved non-sensitive sample images and must report the exact preset and detector/model version. No portrait samples were available for this phase, so no photo-quality claim is made. Report exact commands and actual results in `TEST_REPORT.md`; never imply a skipped model integration check passed.
