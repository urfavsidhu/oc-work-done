# Developer Handover

## Product and current state

OC Work Done is a local-first Java/Spring Boot and React/TypeScript productivity toolbox. Passport Photo Maker is the implemented tool. Local mode is the default; configured cloud mode requires HTTPS and explicit user consent before remote photo processing.

V3 work is on `fix/passport-photo-v3-workflow`, based on local `main` before these changes. The work is currently uncommitted, unmerged, and undeployed. Do not assume the public site contains it.

## V3 data flow

1. The existing one-click API validates, detects/framing-crops, runs MODNet once, creates an alpha foreground, and returns initial individual, A4, and PDF outputs in a bounded job result.
2. The browser retains the transparent foreground in component memory. Canvas recolors it and redraws the individual image and A4 PNG/PDF as controls change; no additional API or ONNX run is needed for those edits.
3. Initial quantity is six. Every row starts at the fixed configured left margin, including the partial final row. Crop defaults now reserve more headroom and space below the face.

The local browser test mocks the backend. It validates frontend composition and responsive layout, not real portrait output or a deployment.

## Repository navigation

- `backend/src/main/java/com/ocworkdone/passport/application/PassportPhotoApiService.java`: processing orchestration.
- `backend/src/main/java/com/ocworkdone/passport/background/`: alpha extraction, model adapter, and composition.
- `backend/src/main/java/com/ocworkdone/passport/domain/CropFraming.java`: crop framing defaults and calculations.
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

- `clean verify`: 65 tests, 0 failures/errors, 2 model tests skipped by default.
- Focused installed-model suite: 4/4 passed on synthetic inputs; no real portrait visual result was tested.
- Frontend: 30 Node tests, lint, typecheck, and production build passed.
- Playwright: mocked Edge workflow passed with local recolor and 390 px viewport checks.
- Production outdoor-background failure was not reproduced. There was no approved portrait, deployed output, or Render log to diagnose that artifact.
- Linux/Render ONNX peak memory, real hair-edge quality, cloud deployment of this branch, and browser print/dialog lifecycle remain unverified.

## Next recommended task

Review the V3 branch diff and test report, then use approved non-sensitive portrait fixtures to evaluate crop framing and MODNet edges. Separately verify live cloud processing and resource limits before claiming production correction. Merge/push/deploy only under explicit user direction.
