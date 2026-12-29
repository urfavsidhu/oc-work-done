# Project Status

**Current task:** Passport Photo Maker V3 crop framing, one-inference alpha output, and instant A4 customization.

**Work location:** `fix/passport-photo-v3-workflow`, based on local `main` before V3 changes. V3 changes are uncommitted and are not merged, pushed, or deployed.

## Current implementation

- OC Work Done remains a modular Java 25 / Spring Boot backend and React 19 / TypeScript frontend. Passport Photo Maker is the implemented tool.
- Automatic crop framing now uses 48% face-height occupancy and 18% headroom, retaining manual-adjustment errors when a safe crop is not possible.
- The auto-process result includes the cropped photo, transparent alpha foreground, initial colored photo, A4 sheet, PDF, and manifest. Background inference occurs once per completed job.
- Browser Canvas applies color choices and regenerates the individual photo, A4 PNG, and PDF from the in-memory transparent foreground. Quantity begins at six. A4 rows remain left aligned at the configured fixed margin.
- No user photo or foreground image is saved to browser storage. Backend job assets stay in bounded in-memory state and expire under the existing job policy.
- No print behavior or unrelated productivity tool was added by this task.

## Verification performed

- Backend `mvnw clean verify`: 65 tests, 0 failures, 0 errors, 2 opt-in model tests skipped.
- Local model tests with installed ignored YuNet/MODNet files: 4/4 passed. Generated synthetic input only; MODNet inference 843 ms, two composites 76 ms, sampled JVM-used memory 19 MiB (not native/peak memory).
- Frontend Node tests: 30/30 passed; ESLint, strict TypeScript check, and Vite production build passed.
- Playwright in installed Microsoft Edge passed one mocked upload-to-result flow: six to seven copies, white/blue local color composition, one processing job, no additional processing API calls, and 390 px viewport check.
- The browser test uses synthetic transparent pixels and intercepted API output. It is not a real portrait or live backend quality test.

## Remaining issues

- No approved portrait fixture, current deployed output, or Render logs were available. The reported outdoor background artifact and its production-specific cause remain unverified.
- Real face detection and MODNet visual quality (hair, shoulders, difficult lighting/backgrounds) have not been reviewed on approved portraits.
- Playwright verifies the result UI against a mock service; live browser-to-backend processing, cloud consent behavior in-browser, download/print lifecycle, and deployed revision are not covered here.
- Linux inference latency and peak native memory remain unmeasured.

See [Test Report](TEST_REPORT.md), [Image Processing](IMAGE_PROCESSING.md), and [Known Issues](KNOWN_ISSUES.md) for evidence and limits.
