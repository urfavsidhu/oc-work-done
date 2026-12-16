# Project Status

**Current phase:** Phase 3 — Intelligent Passport Photo Crop Engine (implemented with detector integration blocker)

## Implemented

- Java 21/Spring Boot foundation and React/TypeScript shell from Phase 2.
- Bounded JPEG/PNG decoding, content validation, dimensions/pixel limits, RGB normalization, and JPEG EXIF orientation correction.
- Immutable physical-size preset with decimal HALF_UP conversion; default 35 × 45 mm at 300 DPI produces 413 × 531 pixels.
- Pure Java crop geometry and manual crop validation with explicit statuses and warnings.
- Replaceable face detection contract and result types for boxes, confidence, landmarks, no face, low confidence, and multiple faces.
- Exact-dimension Java2D crop rendering, deterministic synthetic tests, and a frontend-independent manual crop runner.

## Not implemented / limitations

- No upload API, frontend crop UI, background removal, A4 layout, or printing.
- YuNet and OpenCV Java were evaluated, but no native dependency/adapter was retained: its multi-platform package stalled at about 36 MB while resolving. No model file was downloaded or bundled. See IMAGE_PROCESSING.md.
- Real face detection and CPU performance remain unverified. No approved non-sensitive photos were available; visual quality is unreviewed.
- No Python prototype source was found in the repository.
- Passport Photo tool metadata remains `COMING_SOON` because there is no end-to-end user workflow.

## Verification

`mvn.cmd --batch-mode -Duser.home=C:\Users\sidha clean verify` passed using Java 21.0.12.1 and Maven 3.9.12: 22 tests passed, 0 failed. The standalone runner generated a temporary output from synthetic pixels. The Maven Wrapper bootstrap failed before launching in this environment with a PowerShell null-array error. See `TEST_REPORT.md` for scope and limits. No detector integration or visual review was run.

## Next recommended task

Select an acceptable Java/OpenCV native distribution and reviewed local YuNet model, then add detector integration and visual crop review using approved sample images. Design image upload API and UI separately.
