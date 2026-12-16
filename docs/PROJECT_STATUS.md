# Project Status

**Current phase:** Phase 6 — Dashboard and Passport Photo Frontend (implemented and verified)

## Implemented

- Responsive dark navy/slate application shell, typographic OC mark, dashboard, mobile navigation, backend status, and typed tool UI registry.
- Dashboard loads authoritative availability from `GET /api/tools`. The Passport Photo Maker stays `COMING_SOON`; its route opens a clearly scoped workspace for capabilities already supported by the backend.
- Local JPEG/PNG upload, size/dimension checks, original preview, replacement/reset, EXIF-oriented dimensions, fixed-ratio keyboard/pointer crop adjustment, manual crop request and result preview.
- Detection API integration with explicit unavailable/error warnings and multiple-face selection UI when detections are returned.
- API-driven preset list and A4 configuration, browser capacity estimate, generated sheet preview and PNG download.
- Request cancellation, abort on reset/unmount, stale response guards, and object URL cleanup.
- Backend manual crop and A4 layout are usable. Automatic face detection is unavailable in the current runtime. Background editing and printing are not implemented.

## Limitations

- There is only one backend photo preset: 35 × 45 mm at 300 DPI (413 × 531 px).
- No concrete face detector/model is shipped; the detect and auto-crop endpoints return `MODEL_UNAVAILABLE`.
- The background panel is explanatory only. There is no background processing.
- Preview tests are deterministic utility tests plus backend API integration coverage; full browser/device end-to-end tests and portrait visual review are not available in this environment.
- Browser crop coordinates use the image decoder's EXIF-oriented source dimensions, matching the backend normalized coordinate contract. Orientation consistency is covered by documented behavior; the frontend has no browser fixture test for every EXIF orientation.

## Verification

Phase 6 frontend verification passed: 8 Node tests, ESLint, strict TypeScript, Prettier, and Vite production build. Local API smoke passed. A live synthetic manual-crop → A4-layout API workflow returned a 413 × 531 JPEG and 2480 × 3508 PNG; face detection returned the documented `503 MODEL_UNAVAILABLE`. Full browser/device E2E testing was not available. See `TEST_REPORT.md`.

## Next recommended task

Choose and verify a local face detector/model. Then add browser-level integration coverage with approved non-sensitive portrait fixtures before considering background processing.
