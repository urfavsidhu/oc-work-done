# Developer Handover

## Product purpose

OC Work Done is a local-first productivity toolbox. Passport Photo Maker is its first planned tool; all photo processing is intended to stay on the user's computer.

## Current implementation status

Phases 1–5 provide the architecture/docs, Spring/React foundation, bounded crop engine, A4 layout/rendering engine, and versioned local REST APIs. Endpoints expose presets, face detection, automatic/manual crop, and A4 layout. There is no photo UI; the tool remains `COMING_SOON`. A concrete face detector is missing, so detection/AUTO crop return `MODEL_UNAVAILABLE`. Background removal and printing are absent.

## Important decisions and limits

- Java 21 / Spring Boot modular monolith under `com.ocworkdone`; React remains presentation-only.
- HTTP controllers are adapters over `PassportPhotoApiService`, crop services, and layout engine; no image algorithms live in controllers.
- Photo requests are multipart and bounded; successful crop/sheet outputs are binary JPEG/PNG, not Base64.
- Local APIs bind to `127.0.0.1`, check Host/Origin/Fetch Metadata, and use exact-origin CORS. A per-session request capability remains an open security design item.
- Multipart is 20 MiB/file and 25 MiB/request; decoded source and generated raster sizes are capped. No photo database or permanent file storage exists.
- Automatic detection has no default implementation. YuNet was evaluated but no native dependency/model was shipped.

## Repository navigation

- `backend/src/main/java/com/ocworkdone/passport/api/`: versioned REST controller and DTOs.
- `backend/src/main/java/com/ocworkdone/passport/application/PassportPhotoApiService.java`: HTTP use-case orchestration and DTO mapping.
- `backend/src/main/java/com/ocworkdone/passport/image/`: bounded JPEG/PNG loading and EXIF orientation.
- `backend/src/main/java/com/ocworkdone/passport/domain/` and `face/`: crop geometry and detector boundary.
- `backend/src/main/java/com/ocworkdone/passport/layout/`: A4 calculator and renderer.
- `backend/src/main/java/com/ocworkdone/config/LocalApiSecurityFilter.java`: loopback host/origin request checks.
- `backend/src/test/java/com/ocworkdone/passport/api/`: MockMvc photo API tests.
- `docs/API_CONTRACTS.md`: exact multipart, JSON, response, error, and test contracts.
- `docs/PRIVACY_AND_SECURITY.md`: data lifecycle and local threat model.
- `docs/TEST_REPORT.md`: executed checks by phase.

## Build and test

Use Java 21. Standard Windows command from `backend/` is `.\mvnw.cmd --batch-mode clean verify`. The wrapper bootstrap fails in this environment before launching Maven; direct Maven 3.9.12 with explicit Java 21 is used as a workaround. Full `clean verify` passed (44 tests). Restricted system-temp cleanup required demo tests to write under ignored `backend/target/test-output`. API request examples and allowed-origin testing steps are in API_CONTRACTS.md.

## Known issues and next task

- No face-detector adapter/model; detection works only with a configured implementation.
- No user-facing upload/crop/layout workflow.
- Host/Origin and CORS protections are not full authentication; per-session request capability remains undecided.
- Embedded-container request-limit and temp-cleanup tests are not included; current integration tests use MockMvc.
- No visual portrait quality or jurisdiction-specific compliance review.

Next, select and verify a local detector/model and test security/size limits through a real embedded server. Then scope the frontend upload flow separately. Do not add background removal or printing without a separate approved phase.

## Completed phases

- Phase 1 — Architecture and Documentation.
- Phase 2 — Full-Stack Foundation.
- Phase 3 — Crop Engine Foundation.
- Phase 4 — A4 Photo Layout Engine.
- Phase 5 — REST API Integration.
