# Project Status

**Current task:** Smart photo validation, crop-boundary handling, and automatic in-plane straightening.

**Work location:** `main`. Passport Photo V3 was merged and pushed in commit `568599f`. The current smart-validation changes are local, uncommitted, and not pushed or deployed.

## Current implementation

- OC Work Done remains a modular Java 25 / Spring Boot backend and React 19 / TypeScript frontend. Passport Photo Maker is the implemented tool.
- Automatic crop framing keeps the 48% face-height occupancy and 18% headroom policy. Boundary clamping now preserves the target aspect ratio and rejects crops that cannot retain the complete face and minimum headroom.
- A replaceable roll analyzer reads YuNet eye landmarks, expanded-canvas rotation preserves the full source, and a fresh detection verifies an attempted straightening. It only estimates in-plane roll; it does not assess yaw or pitch.
- Automatic job progress now includes backend-owned orientation analysis and straightening stages. The UI presents specific recovery guidance and avoids retrying deterministic photo failures.
- The auto-process result includes the cropped photo, transparent alpha foreground, initial colored photo, A4 sheet, PDF, and manifest. Background inference occurs once per completed job.
- Browser Canvas applies color choices and regenerates the individual photo, A4 PNG, and PDF from the in-memory transparent foreground. Quantity begins at six. A4 rows remain left aligned at the configured fixed margin.
- No user photo or foreground image is saved to browser storage. Backend job assets stay in bounded in-memory state and expire under the existing job policy.
- A public-domain portrait fixture is documented for opt-in real-model verification. The installed YuNet model detected it, but its estimated eye-line changed only about 4 degrees after a 20-degree raster rotation; real portrait straightening is therefore not verified and remains a known limitation.
- No unrelated productivity tool was added by this task.

## Verification performed

- Backend `mvnw test`: 76 tests, 0 failures, 0 errors, 3 opt-in model tests skipped.
- Opt-in YuNet integration against the documented public-domain portrait: base face/eye detection passed; generated 20-degree rotation test failed its correction expectation because the model roll estimate was 1.10 degrees (base was -2.88 degrees). This is recorded as a real-model limitation, not a pass.
- Local model tests with installed ignored YuNet/MODNet files: 4/4 passed. Generated synthetic input only; MODNet inference 843 ms, two composites 76 ms, sampled JVM-used memory 19 MiB (not native/peak memory).
- Frontend Node tests: 30/30 passed; ESLint, strict TypeScript check, and Vite production build passed.
- Frontend Node tests: 30/30; ESLint, strict TypeScript, and production build passed. Both mocked Playwright tests printed PASS, including the existing upload-to-result flow and the new specific-error recovery screen. The Vite child remained alive after test completion and was interrupted during cleanup.
- The browser test uses synthetic transparent pixels and intercepted API output. It is not a real portrait or live backend quality test.

## Remaining issues

- No approved portrait fixture, current deployed output, or Render logs were available. The reported outdoor background artifact and its production-specific cause remain unverified.
- Real face detection and MODNet visual quality (hair, shoulders, difficult lighting/backgrounds) have not been reviewed on approved portraits.
- Playwright verifies the result UI against a mock service; live browser-to-backend processing, cloud consent behavior in-browser, download/print lifecycle, and deployed revision are not covered here.
- Linux inference latency and peak native memory remain unmeasured.

See [Test Report](TEST_REPORT.md), [Image Processing](IMAGE_PROCESSING.md), and [Known Issues](KNOWN_ISSUES.md) for evidence and limits.
