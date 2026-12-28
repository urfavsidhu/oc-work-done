# Known Issues and Limitations

## Deployment

- Docker is not installed in the current Windows environment. The model-including multi-stage image and cloud profile have not been built or started in a container.
- On 2026-12-28 Render health and tool-list returned 200 and the registry reported `AVAILABLE`. A synthetic job returned 202 and real YuNet ended with `NO_FACE_DETECTED`; this did not verify successful framing or background removal. Render logs and the deployed image revision are not accessible from this environment.
- Free Render is 0.1 CPU / 512 MB RAM and spins down. Linux ONNX peak-native memory, cold start, and full image pipeline were not measured there. Do not advertise that plan as reliably supporting inference.
- Public API has exact Host/Origin checks and one in-flight image request per instance, but no authentication, user-level rate limit, or per-session request capability. Direct clients can call it.

## Photos and models

- The live registry currently reports `AVAILABLE` and the synthetic production request executed YuNet. Dockerfile defaults `INCLUDE_LOCAL_MODELS=true` and verifies model hashes at image build. The deployed image revision, MODNet inference, container runtime, and Render resource use are unverified.
- Upstream declares YuNet MIT and MODNet Apache-2.0. This project has not independently resolved training-data provenance or obtained legal review for redistribution.
- The registry checks model file presence. Invalid files can still fail checksum/metadata checks during processing.
- No approved portrait fixture was supplied. Positive real-portrait detection, face framing (full-body, edge, multiple-person cases), and hair/shoulder matting quality remain unverified.
- Only the 35 × 45 mm preset is wired through the current one-click background-processing path.

## One-click jobs

- Jobs are process-local and retain completed assets for five minutes. Polling and result requests must reach the same backend process; multiple instances need sticky routing or shared job state.
- The manual crop remains an advanced recovery path. A successful real portrait job, then manual crop through actual MODNet/A4/PDF on production, has not been verified with an approved portrait fixture.
- The production synthetic no-face job verifies multipart job creation, genuine YuNet execution, and backend stage polling, but it cannot verify positive face detection, successful framing, MODNet portrait output, or final artifact retrieval.

## Frontend and print

- Frontend tests are Node-level rather than browser E2E. Versioned consent persistence/revocation and request gating have unit coverage, but the consent dialog, automatic upload, cold-start UI, responsive layouts, download and print lifecycle still need browser verification.
- `afterprint` listener code is type-safe and the production build passes, but print/cancel lifecycle has not been verified in Chrome/Edge or an operating system dialog.
- Printed output depends on the user choosing A4 and actual size / 100%; no physical printer validation was performed.

## Historical notes

Earlier Phase 8/9 test-report rows describe snapshots before YuNet, one-click processing, PDF, and cloud configuration were added. The current task evidence at the top of `docs/TEST_REPORT.md` takes precedence for this branch. The Python prototype was not found in the repository.
