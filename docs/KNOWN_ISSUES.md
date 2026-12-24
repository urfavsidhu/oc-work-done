# Known Issues and Limitations

Current state after Phase 9 release preparation:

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
- Phase 9 release packaging and end-user launcher have not been executed. The available Java is 8.0.513, not the required Java 25, and Maven Wrapper bootstrap fails with a PowerShell null-array error in this environment.
- The release profile, same-origin static resource inclusion, direct `/passport-photo` refresh, Windows launcher readiness and shutdown have not been verified by a built JAR. Port behavior is fixed to 8080.
- No Windows runtime is bundled. Only Windows x64 is being prepared; jpackage/MSI and non-Windows distribution are not implemented or tested.
- The MODNet model is excluded. Its upstream model license is Apache-2.0, but third-party dataset provenance/redistribution review is unresolved. Exact transitive dependency notices are also not yet generated.
- Clean-environment installation, full upload-to-A4 workflow, model inference, offline behavior, and uninstall remain unverified. The preview must not be represented as Version 1.0.0.
- The UI redesign has unit/static/build verification only. No browser automation or visual viewport comparison was available to verify the rendered layout at mobile, tablet, and desktop sizes.
- Dashboard V2 also lacks browser-level visual and keyboard testing. Its responsive behavior has CSS breakpoints and reduced-motion styles, but mobile/tablet/desktop rendering and no-overflow behavior have not been empirically checked in a browser.
- Vercel frontend hosting is mentioned in the V2 brief, but no deployment configuration or hosted-origin support exists. The current frontend and Java API intentionally constrain calls to loopback; Vercel-to-local API integration is not verified or supported.
- GitHub `main` still points to the pre-V2 UI commit. The V2 branch is separate as requested and production deployment was not changed; any deployed URL configured to track `main` will continue showing that older UI until an approved deployment/review step selects the V2 branch.
- Visual verification for the mandatory correction could not complete: Microsoft Edge headless terminated on a GPU-process error before producing screenshots. Browser rendering at 1920, 1440, 1280, 1024, 768, and 390 px therefore remains unverified.
