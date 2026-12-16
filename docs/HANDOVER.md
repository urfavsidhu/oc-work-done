# Developer Handover

## Product purpose

OC Work Done is planned as a local-first responsive productivity toolbox. The initial tool is Passport Photo Maker. The product tagline is “Everyday tasks. One click away.”

## Current implementation status

Phase 1 documentation is established. There is no application implementation: no Java or TypeScript sources, Maven or frontend manifests, REST endpoints, image processing, or UI. No tests/builds were run. The Python prototype was not present in the inspected workspace.

## Important architectural decisions

- Java 21 / Spring Boot backend plus React / strict TypeScript frontend.
- Modular monolith, packages organized by feature, namespace `com.ocworkdone`.
- Plain Java core services; Spring controllers are adapters/orchestrators, not business-logic owners.
- Static lightweight tool registry; no dynamic plugin loading.
- Replaceable local face detection and background removal boundaries; independent A4 layout engine.
- Local-first privacy; no remote photo processing, database, cloud storage, or printing.
- Initial ADRs are in `docs/adr/`; their accepted status records design direction, not implementation.

## Repository navigation

- `AGENTS.md`: permanent rules and workflow.
- `docs/PRODUCT_REQUIREMENTS.md`: product scope and requirements.
- `docs/ARCHITECTURE.md` and `docs/PROJECT_STRUCTURE.md`: boundaries and repository map.
- `docs/API_CONTRACTS.md`, `docs/MODULE_DEVELOPMENT_GUIDE.md`: proposed API and tool registration.
- `docs/IMAGE_PROCESSING.md`, `docs/PRIVACY_AND_SECURITY.md`: processing/privacy constraints.
- `docs/TESTING_STRATEGY.md`, `docs/ROADMAP.md`, `docs/PROJECT_STATUS.md`, `docs/KNOWN_ISSUES.md`: quality and status.
- `docs/TEST_REPORT.md` and `docs/tools/passport/`: verification record and tool-specific documentation entry point.
- `reference/`, `test-fixtures/`, `scripts/`: documented empty-purpose locations; see their README files.

## Build and test instructions

There are no verified build or test commands yet. The planned stack is Java 21/Spring Boot with Maven Wrapper and React/TypeScript/Vite. Select and pin versions and record working commands during the build-foundation phase.

## Known issues and outstanding decisions

See [Known Issues](KNOWN_ISSUES.md) and [Project Status](PROJECT_STATUS.md). In brief: no source implementation or prototype; exact dependency versions are open; loopback API request protection needs a concrete design; image resource limits, model/license, crop policy, and final layout defaults remain to be specified.

## Completed phases

- Phase 1 — Architecture and Documentation: complete for the requested documentation-only scope.

## Current phase and next recommended task

Current phase is Phase 1 (complete). Phase 2 should establish pinned build foundations and verified setup instructions. Do not start it without an explicit phase prompt.
