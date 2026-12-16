# Developer Handover

## Product purpose

OC Work Done is a local-first toolbox for everyday tasks. Passport Photo Maker is the first tool. Uploaded photos are sent only to the user's loopback Java backend for bounded processing; application code does not retain them.

## Current implementation status

Phases 1–6 deliver architecture and documentation, Spring Boot/React foundations, Java crop and A4 engines, versioned REST APIs, and a responsive dashboard/photo workspace. The workspace supports JPEG/PNG input, manual 35 × 45 mm crop, crop preview, A4 layout preview, and PNG download. The Passport Photo Maker registry status remains `COMING_SOON` because automatic detection and background processing are unavailable; the workspace exposes only the implemented manual workflow. Printing is absent.

## Important architectural decisions

- Java 21/Spring Boot modular monolith under `com.ocworkdone`; React and strict TypeScript handle presentation and interaction.
- Feature-specific UI components map through the typed registry. Backend `/api/tools` remains authoritative for availability.
- Controllers adapt DTOs and delegate through application services; crop geometry and A4 calculation remain Java processing modules.
- Browser crop coordinates use oriented source-image pixels, origin at top-left, right/bottom exclusive. This matches backend EXIF-normalized coordinates.
- API requests are local, bounded, and request-scoped. No cloud processing, photo database, print API, or persistent photo storage exists.
- Detection and automatic crop return `MODEL_UNAVAILABLE` until a local face detector/model is installed and configured.

## Repository navigation

- `frontend/src/app/`: app shell and React Router routes.
- `frontend/src/api/`: typed centralized API client and DTO contracts.
- `frontend/src/features/dashboard/`: backend-driven tool cards and typed UI registry.
- `frontend/src/features/passport-photo/`: upload workflow, crop editor, geometry helpers, and focused Node tests.
- `backend/src/main/java/com/ocworkdone/passport/api/`: versioned multipart endpoints and DTOs.
- `backend/src/main/java/com/ocworkdone/passport/application/`: orchestration and processing services.
- `docs/API_CONTRACTS.md`: exact REST request and response contract.
- `frontend/README.md`: frontend behavior, API integration, tests, and current capability limits.
- `docs/TEST_REPORT.md`: executed verification by phase.

## Build and test

Use Node.js 24 or 26 and Java 21. From `frontend/`, run `npm.cmd ci`, `npm.cmd test`, `npm.cmd run lint`, `npm.cmd run typecheck`, `npm.cmd run format:check`, and `npm.cmd run build`. Start Spring Boot from `backend/` with `.\mvnw.cmd spring-boot:run` and run `npm.cmd run smoke:api` to verify local health/tools CORS. Photo endpoint examples are in `docs/API_CONTRACTS.md`.

In this Windows environment, Maven Wrapper bootstrap failed before Maven launch. Installed Maven 3.9.12 with Java 21 was used for backend verification. Frontend/browser results are recorded in `TEST_REPORT.md`.

## Known issues

- No production face detector/model, so face detection and automatic crop are unavailable.
- Only the 35 × 45 mm, 300 DPI preset is currently exposed.
- No background replacement, printing, authentication, server-side cancellation, or full browser/device E2E suite.
- MockMvc verifies backend APIs; frontend unit tests verify crop/capacity/coordinate helpers. Approved real-person portrait fixtures were not available.
- Frontend `AbortController` cancels the browser request; synchronous backend work may continue until its current request finishes.

## Completed phases

Phases 1–6: architecture/documentation; full-stack foundation; crop engine; A4 layout engine; REST integration; dashboard and Passport Photo frontend.

## Current phase and next recommended task

Phase 6 frontend integration is complete after verification. Next, evaluate and integrate a reviewed local face detector/model and add browser-level tests using approved non-sensitive fixtures. Keep background processing and printing in separately scoped phases.
