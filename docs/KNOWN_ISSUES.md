# Known Issues and Limitations

Current state after the Phase 8 audit:

- The backend has no face detector/model. `/detect` and automatic `/crop` return `503 MODEL_UNAVAILABLE`; manual crop and A4 layout are usable.
- The Passport Photo Maker registry reports `COMING_SOON` while the frontend workspace exposes its current manual workflow. Only one preset (35 × 45 mm at 300 DPI) is available.
- Local background replacement requires separately installing the pinned MODNet model; real portrait/hair-edge quality is not visually verified. Printing is not implemented.
- The frontend uses browser `createImageBitmap` with EXIF orientation normalization. Automated frontend tests cover coordinate mapping and geometry; browser tests for all EXIF orientations and viewports remain to be added.
- Frontend `AbortController` cancels the browser fetch and ignores stale responses. The backend processes synchronously, so it may finish work after the browser aborts.
- Frontend tests are focused Node tests, not browser-level interaction tests. No approved portrait fixtures were available for visual review.
- The Python prototype was not found in the workspace; its behavior and dependencies remain unknown.
- Local Host/Origin checks and CORS do not replace authentication or a per-session request capability. A complete local-web threat review remains open.
- Multipart cleanup/request limits are covered with MockMvc and live API smoke, but not all embedded-container edge cases have dedicated tests.
- Maven Wrapper bootstrap failed in this Windows environment before launching Maven with a PowerShell null-array error. Installed Maven 3.9.12 and Java 21 completed backend verification.
- The current project targets Java 25, but the Phase 8 environment only exposed Java 21. Existing `backend/target` artifacts were compiled for Java 25 and could not be cleaned because workspace access/locking blocked Maven clean. Current backend verification and the newly added runtime model checksum check therefore remain unverified.
- The configurable frontend API base URL is now restricted to HTTP(S) loopback addresses. This received static/type/build checks but no browser network interception test; local API Host/Origin controls still lack a per-session capability and full local-web threat validation.
- Phase 8 did not run Playwright/browser E2E, approved portrait visual evaluation, backend stress/resource tests, current online dependency scans, or full offline workflow verification. The test report marks each limitation explicitly.
