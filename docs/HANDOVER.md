# Developer Handover

## Product purpose

OC Work Done is a local-first responsive productivity toolbox. Its first planned tool is Passport Photo Maker. The tagline is “Everyday tasks. One click away.”

## Current implementation status

Phase 2 full-stack foundation is implemented and verified. The Java/Spring API shell and React/TypeScript shell run locally. Passport Photo Maker is deliberately reported as `COMING_SOON`; no photo processing capability exists.

## Important architecture and decisions

- Java 21 / Spring Boot 3.5.16 backend, React 19.3.1 / TypeScript 5.9.3 frontend.
- Modular monolith with backend namespace `com.ocworkdone`; code is organized by feature.
- Maven Wrapper 3.3.4 pins Maven 3.9.12. Spring Boot's parent POM manages backend dependency versions.
- npm direct dependencies are exact-pinned and transitive dependencies are locked in `frontend/package-lock.json`.
- Static backend tool registry is authoritative; typed frontend registry maps known IDs to UI routes/components. There is no dynamic plugin loader.
- Backend binds to `127.0.0.1`; dev CORS has one exact allowed origin, configurable by environment.
- Shared API error JSON avoids exposing stack traces or request content.
- No database, authentication, remote image processing, photo uploads, printing, OpenCV, or ONNX model is included.
- Six initial ADRs in `docs/adr/` document architectural direction, not implemented photo processing.

## Repository navigation

- `AGENTS.md`: permanent project workflow and privacy rules.
- `backend/`: Maven/Spring application. Start at `src/main/java/com/ocworkdone/application/OcWorkDoneApplication.java`.
- `frontend/`: Vite application. Routes are in `src/app/App.tsx`; API client in `src/api/client.ts`; typed UI registry in `src/features/dashboard/toolUiRegistry.ts`.
- `scripts/verify-local-api.mjs`: Node smoke check for the live local API and configured dev origin.
- `docs/PRODUCT_REQUIREMENTS.md`, `docs/ARCHITECTURE.md`, `docs/API_CONTRACTS.md`: requirements, boundaries, and current API behavior.
- `docs/DEVELOPMENT_SETUP.md`: versions and verified Windows setup commands.
- `docs/TESTING_STRATEGY.md`, `docs/TEST_REPORT.md`, `docs/PROJECT_STATUS.md`, `docs/KNOWN_ISSUES.md`: verification and current state.
- `docs/tools/passport/`, `reference/`, `test-fixtures/`: tool docs and safe reference/fixture locations.

## Build and test instructions

Follow [Development Setup](DEVELOPMENT_SETUP.md). In brief, use Java 21, `backend\mvnw.cmd clean verify`, and Node 24+ with `npm.cmd ci`, `npm.cmd run lint`, `npm.cmd run typecheck`, `npm.cmd run build`, and `npm.cmd run smoke:api`. Run the smoke check while the backend is running.

Latest results are recorded in [Test Report](TEST_REPORT.md). Backend test logs include a Mockito dynamic-agent warning from the test dependency; all 5 tests passed.

## Known issues and outstanding decisions

See [Known Issues](KNOWN_ISSUES.md). Key items: prototype unavailable; no photo-processing feature; no complete defense against malicious websites targeting loopback; and image limits/model/crop/layout rules remain undecided.

## Completed phases

- Phase 1 — Architecture and Documentation.
- Phase 2 — Full-Stack Foundation.

## Current phase and next recommended task

Phase 2 is complete. Wait for the next phase prompt. A reasonable next step is to specify and implement safe image input validation/decoding before crop processing. Do not add the crop engine without its own approved phase.
