# Testing Strategy

## Backend

- Pure unit tests cover preset rounding, crop framing with synthetic face boxes, resolution variation, landscape/full-body sources, boundary refusal, face failure states, multiple-face selection, and manual crop bounds/aspect/resolution.
- Image adapter tests generate synthetic PNG/JPEG content in memory and cover format rejection, corruption, byte/pixel limits, RGB normalization, and EXIF orientation.
- Service tests verify exact rendered pixel dimensions.
- Layout unit tests verify millimeter formulas, configurable capacity, default 25-photo capacity, full/partial row centering, invalid geometry, DPI/preset variation, per-position pixel rounding, clipping, and overlap.
- Renderer tests verify exact A4 and preview dimensions, white canvas margins, native-size photo placement, and rejection of mismatched photo images.
- `A4PreviewDemoTest` writes a complete temporary sheet from generated vector illustrations; these are synthetic non-sensitive samples and are not treated as visual proof of passport-photo quality.
- OpenCV/YuNet integration tests require a separately reviewed local model and should remain separate from deterministic geometry tests. No model or approved portrait fixture is checked in; detector performance/visual behavior is not yet verified.
- MockMvc tests cover multipart endpoints, valid and malformed images, mocked detection warnings/multiple faces, manual and automatic crop paths, layout PNG generation/overflow, response types, origin/host/fetch checks, and request size limits. They do not exercise real container temp-file cleanup. The production detector fallback is separately verified as `503 MODEL_UNAVAILABLE`.

## Frontend

The frontend's Node test suite covers fixed-ratio crop geometry, portrait/landscape/full-body source bounds, mapping displayed deltas back to oriented source pixels, image type/size checks, and A4 capacity under default and changed settings. Static verification runs ESLint, strict TypeScript, Prettier, and the Vite production build. Browser interaction/responsiveness and end-to-end upload-to-preview automation are not covered without a browser automation environment and approved photo fixtures.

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
```

Standalone crop output can be generated without the frontend using `scripts/run-crop-demo.ps1`; see [Image Processing](IMAGE_PROCESSING.md#local-manual-crop-demo). Use synthetic or explicitly approved non-sensitive photos only.

Generate full-resolution and preview A4 PNGs with synthetic illustrations using `scripts/run-a4-preview.ps1`; see [A4 layout details](IMAGE_PROCESSING.md#a4-sheet-layout-and-rendering).

## Visual quality and reporting

Geometry and validation are deterministic assertions. The generated synthetic A4 preview can be reviewed for placement/spacing, but is not a photograph and is not a passport compliance test. Photo visual quality requires approved non-sensitive sample images and must report the exact preset and detector/model version. No portrait samples were available for this phase, so no photo-quality claim is made. Report exact commands and actual results in `TEST_REPORT.md`; never imply a skipped model integration check passed.
