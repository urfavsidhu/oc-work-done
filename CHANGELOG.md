# Changelog

## Phase 8 — Quality assurance and security audit

- Added a frontend API base URL check that rejects non-loopback destinations, so configured photo-processing requests remain local.
- Added runtime SHA-256 validation for the explicitly installed MODNet artifact.
- Re-ran frontend tests, lint, strict type checking, formatting, and production build; all passed.
- Added a test evidence matrix and release-readiness checklist. Current backend verification, real detector, browser E2E, portrait visual review, and several security/performance checks remain blocked or not run; release is not ready.

Notable repository changes are recorded here. No application releases have been made.

## Unreleased

- Upgraded the backend Java runtime/compiler target and active toolchain guidance to Java 25 LTS.
- Established Phase 1 architecture, requirements, privacy, testing, setup, and handover documentation.
- Added an explicit Phase 1 verification report and Passport Photo Maker documentation entry point.
- Recorded that no Python prototype or application implementation was present during inspection.
- Added the Java 21 / Spring Boot API foundation, local health and tools endpoints, typed tool metadata, and standardized API errors.
- Added the React/TypeScript/Vite/Tailwind dashboard shell, routes, backend status, centralized API client, and frontend lockfile.
- Added Windows setup instructions and verified backend/frontend build, test, and API smoke checks. Passport Photo processing remains unimplemented.
- Added versioned Passport Photo REST endpoints for presets, detection, automatic/manual crop, and A4 layout; added safe DTO/error contracts, local request checks, size limits, and MockMvc integration coverage.
- Added the responsive dashboard and Passport Photo workspace with local upload, accessible manual crop editing, preset metadata, A4 layout preview, cancellation, and clear detector/background capability states.
