# Project Status

**Current phase:** Phase 4 — A4 Photo Layout Engine (implemented and verified)

## Implemented

- Phase 2 local Spring Boot/React application foundation.
- Phase 3 bounded JPEG/PNG decoder, EXIF orientation correction, immutable photo preset, pure crop calculator, manual crop validation, exact-size crop rendering, and replaceable face detector boundary.
- Phase 4 millimeter-based A4 layout calculator, capacity validation, actual-row centering, independent absolute-position pixel rounding, clipping/overlap checks, Java2D white sheet renderer, and proportional preview renderer.
- Default sheet layout: 210 × 297 mm, five 35 × 45 mm photos per row, 3 mm gaps, 10 mm top/minimum bottom, and 5 mm minimum sides. Maximum configured capacity is 25; complete rows are 187 mm wide and centered at 11.5 mm each side.
- Synthetic preview artifacts generated at `backend/output/a4-preview/a4-sheet-full.png` (2480 × 3508) and `a4-sheet-preview.png` (1240 × 1754). These are ignored local artifacts, not personal photos or committed fixtures.

## Not implemented / limitations

- No photo upload endpoint or sheet UI; Passport Photo Maker remains `COMING_SOON`.
- No concrete YuNet/OpenCV face detector, model file, background removal, or printing.
- Synthetic preview demonstrates layout only. No approved portrait samples or jurisdiction-specific visual review were available.
- Python prototype source remains unavailable.

## Verification

Java 21.0.12.1 with Maven 3.9.12: `mvn.cmd --batch-mode -Duser.home=C:\Users\sidha clean verify` passed 33 tests (0 failures/errors/skips). Synthetic A4 artifacts were generated and inspected. Maven Wrapper bootstrap still fails in this environment before launching with a PowerShell null-array error; direct Maven was used. See `TEST_REPORT.md`.

## Next recommended task

Resolve the Phase 3 local face-detection adapter/model decision and review crop framing against approved sample images before scoping the upload API and frontend flow. Printing and background removal remain separate future work.
