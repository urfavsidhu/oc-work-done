# Known Issues and Limitations

Current state after Phase 6:

- The backend has no face detector/model. `/detect` and automatic `/crop` return `503 MODEL_UNAVAILABLE`; manual crop and A4 layout are usable.
- The Passport Photo Maker registry reports `COMING_SOON` while the frontend workspace exposes its current manual workflow. Only one preset (35 × 45 mm at 300 DPI) is available.
- Background removal and printing are not implemented.
- The frontend uses browser `createImageBitmap` with EXIF orientation normalization. Automated frontend tests cover coordinate mapping and geometry; browser tests for all EXIF orientations and viewports remain to be added.
- Frontend `AbortController` cancels the browser fetch and ignores stale responses. The backend processes synchronously, so it may finish work after the browser aborts.
- Frontend tests are focused Node tests, not browser-level interaction tests. No approved portrait fixtures were available for visual review.
- The Python prototype was not found in the workspace; its behavior and dependencies remain unknown.
- Local Host/Origin checks and CORS do not replace authentication or a per-session request capability. A complete local-web threat review remains open.
- Multipart cleanup/request limits are covered with MockMvc and live API smoke, but not all embedded-container edge cases have dedicated tests.
- Maven Wrapper bootstrap failed in this Windows environment before launching Maven with a PowerShell null-array error. Installed Maven 3.9.12 and Java 21 completed backend verification.
