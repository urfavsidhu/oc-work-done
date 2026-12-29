# Developer Handover

## Product and current state

OC Work Done is a local-first Java/Spring Boot and React/TypeScript productivity toolbox. Passport Photo Maker is the implemented tool. Local mode is the default; configured cloud mode requires HTTPS and explicit user consent before remote photo processing.

Passport Photo V3 was merged and pushed to `main` as commit `568599f`. The current smart validation and straightening work is uncommitted on local `main`; it has not been pushed or deployed. Do not assume the public site contains this current work.

## V3 data flow

1. The existing one-click API validates, detects/framing-crops, runs MODNet once, creates an alpha foreground, and returns initial individual, A4, and PDF outputs in a bounded job result.
2. The browser retains the transparent foreground in component memory. Canvas recolors it and redraws the individual image and A4 PNG/PDF as controls change; no additional API or ONNX run is needed for those edits.
3. Initial quantity is six. Every row starts at the fixed configured left margin, including the partial final row. Crop defaults now reserve more headroom and space below the face.

The local browser test mocks the backend. It validates frontend composition and responsive layout, not real portrait output or a deployment.

## Current smart-validation work

- Crop calculation clamps a desired crop at image edges only when it can retain the complete detected face, target ratio, minimum source resolution, and minimum headroom. It does not silently clip a face.
- Eye landmark roll estimation is separate from crop geometry. Moderate candidate roll is corrected with an expanded white canvas and verified using a fresh face-detection pass. The estimate only covers in-plane roll, not yaw or pitch.
- Job status exposes orientation-analysis and straightening steps from backend progress. Failed validation returns stable error codes and the UI offers manual crop only for cases where manual framing could help.
- Real-model verification on the documented public-domain portrait did not validate straightening: YuNet estimated -2.88 degrees on the source and 1.10 degrees after a generated 20-degree rotation. The detector therefore treated that visibly rotated image as within tolerance. Do not describe automatic straightening as verified until this model behavior is resolved with more approved fixtures.

## Repository navigation

- `backend/src/main/java/com/ocworkdone/passport/application/PassportPhotoApiService.java`: processing orchestration.
- `backend/src/main/java/com/ocworkdone/passport/background/`: alpha extraction, model adapter, and composition.
- `backend/src/main/java/com/ocworkdone/passport/domain/CropFraming.java`: crop framing defaults and calculations.
- `backend/src/main/java/com/ocworkdone/passport/application/FaceStraightener.java` and `backend/src/main/java/com/ocworkdone/passport/face/FaceRollAnalyzer.java`: roll correction and landmark analysis.
- `backend/src/main/java/com/ocworkdone/passport/api/`: job result DTO and multipart API response.
- `frontend/src/features/passport-photo/PassportPhotoPage.tsx`: workflow, result state, and output settings.
- `frontend/src/features/passport-photo/outputRenderer.ts`: browser-only photo/A4/PNG/PDF output.
- `frontend/e2e/passport-results.spec.ts`: mocked Playwright workflow.
- `docs/API_CONTRACTS.md`, `docs/IMAGE_PROCESSING.md`, `docs/TEST_REPORT.md`: API, processing, and evidence.

## Build and test

Frontend from `frontend/` on Node 24 or 26:

```powershell
npm.cmd test
npm.cmd run lint
npm.cmd run typecheck
npm.cmd run build
npm.cmd run test:e2e
```

Backend from `backend/` with Java 25:

```powershell
$env:MAVEN_OPTS='-Duser.home=C:\Users\sidha'
.\mvnw.cmd clean verify
```

The local model tests need the ignored installed model files and explicit properties; the exact V3 command and results are in `docs/TEST_REPORT.md`. Do not add model binaries or private photos to Git.

## Verification and limits

- Backend `mvnw test`: 76 tests, 0 failures/errors, 3 model tests skipped by default.
- Real YuNet portrait experiment: detection and eye landmarks passed, but generated 20-degree roll did not trigger correction; measured roll changed from -2.88 to 1.10 degrees. Automatic straightening is not verified on real portrait input.
- Focused installed-model suite: 4/4 passed on synthetic inputs; no real portrait visual result was tested.
- Frontend: 30 Node tests, lint, typecheck, and production build passed.
- Playwright printed PASS for both mocked upload-to-result and straightening-failure recovery scenarios. The Vite child remained alive after the tests and was interrupted during cleanup; no live backend processing was exercised.
- Production outdoor-background failure was not reproduced. There was no approved portrait, deployed output, or Render log to diagnose that artifact.
- Linux/Render ONNX peak memory, real hair-edge quality, cloud deployment of this branch, and browser print/dialog lifecycle remain unverified.

## Next recommended task

Diagnose why YuNet's real eye landmarks under-report in-plane image rotation before enabling automatic straightening as a verified path. Add more licensed, non-sensitive rotated portrait fixtures and repeat the real-model check. Separately verify live cloud processing and resource limits before claiming production correction. Merge/push/deploy only under explicit user direction.
