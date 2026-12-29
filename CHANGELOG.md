# Changelog

## Unreleased - Passport Photo Maker V3 correction

- Widened face-based framing to 48% face-height occupancy and 18% headroom; geometry tests assert additional space above the detected face and below it for neck/shoulder context. Boundary cases still require manual adjustment.
- Added the transparent foreground PNG from the same MODNet inference to the one-click multipart job result. A failed inference stays failed; the pipeline does not silently fall back to the original outdoor background.
- Added client-side Canvas compositing and A4 rendering. Background color, quantity, and spacing now update the individual photo, A4 PNG, and A4 PDF without another upload, network request, YuNet run, or MODNet run.
- Changed the initial A4 quantity from 25 to 6; retained the 25-photo maximum, fixed 5 mm left alignment, 413 x 531 default output, and 300 DPI.
- Production outdoor-background behavior was not reproduced in this environment; real portrait and browser workflow verification remain outstanding.

## Unreleased - Automatic upload processing and backend readiness

- Added a first-use, versioned cloud-photo consent dialog with local consent-version storage, review/revoke controls, and renewal after policy version changes. Photo data is not stored in localStorage; consent no longer resets per photo.
- Added a shared Passport Photo page-entry health probe. Upload processing reuses readiness for 60 seconds, uses bounded 25-second probes with 3/8-second backoff, distinguishes startup waits from failures, and surfaces job-creation errors after a healthy probe.
- Kept the existing three-stage workflow, backend-owned processing timeline, manual crop path, A4 left alignment, and existing output controls.

## Unreleased - Passport Photo workflow and A4 alignment correction

- Simplified the primary Passport Photo journey to Upload Photo, Processing, and Final Result; local valid uploads now start processing automatically, while configured cloud processing waits for per-photo consent.
- Kept recoverable processing failures in the processing step with backend stage details, bounded connection/status retries, cancellation, retry, and advanced manual crop recovery.
- Added oriented-source crop bounds to the job result manifest so the confirmed crop can be reopened accurately.
- Aligned every A4 row and frontend preview to the configured fixed left margin, including incomplete final rows; verified exact coordinates for quantities 1 through 25.
- Improved network error diagnostics and documented production settings and verification limits. A post-push read-only check confirmed the updated Vercel bundle is live.

## Unreleased - Passport Photo Maker V2 automation

- Changed upload selection to validate and preview only; the user starts generation with one primary action after cloud consent when remote mode is configured.
- Added process-local asynchronous jobs with bounded one-at-a-time execution, random bearer job IDs, real backend stage updates, cancellation, and five-minute result expiry.
- Added job status and result endpoints; output remains binary multipart data with individual photo, sheet and A4 PDF.
- Wired the selected preset into the pipeline and added selected face, color, quantity and layout settings to the generated result.
- Provisioned pinned YuNet and MODNet model artifacts by default in the Docker build stage. Model binaries remain outside Git.
- Added job lifecycle/API tests and documented the production finding that the deployed backend currently reports `COMING_SOON`.

## Unreleased — Vercel/Render deployment repair

- Fixed the print iframe lifecycle using `contentWindow`'s typed `afterprint` event and cleanup fallback; TypeScript remains enabled.
- Added remote HTTPS API URL validation and production configuration with no localhost fallback, plus explicit pre-send cloud photo consent.
- Added an isolated Spring `cloud` profile, exact host/origin checks, cloud CORS/preflight support, conservative request limits, and a per-instance processing concurrency cap. Local loopback profile remains separate.
- Added multi-stage Java 25 Docker configuration, Vercel SPA routing, backend environment example, and opt-in checksum-verified Linux model provisioning.
- Added cloud CORS/security tests, API base URL tests, deployment/privacy documentation, and updated current project handover/status.
- Docker build and hosted connectivity remain unverified because Docker and deployment access are unavailable in the current environment.

## Mandatory dashboard redesign correction (2026-12-24)

- Replaced the accumulated dark/blue stylesheet and removed all old sidebar styling; the Passport Photo workspace now uses monochrome presentation styles while retaining its handlers and crop behavior.
- Made the hero centered and compact without a large illustration, and moved search and category filters directly below it.
- Made Passport Photo Maker's implemented status independent from backend processing availability. The static catalog and its filters render when the API is offline; only the compact connection indicator reports backend state.
- Applied the requested initial 12-service order and made only Passport Photo Maker's featured card black.
- Identified that the V2 branch is separate from `main`; no main-branch change or production deployment change was made.
- Visual screenshots remain unverified because Edge headless failed before capture in this environment.

## Premium Productivity Toolbox Dashboard V2 (2026-12-24)

- Replaced the sidebar landing shell with a responsive monochrome horizontal navigation and a new dashboard homepage.
- Added a decorative original workflow illustration, typed 37-service discovery catalog, featured cards, combined text/category filtering, clear and empty states, how-it-works section, and product benefits.
- Registered no new processing routes. Planned services remain Coming Soon; Passport Photo availability continues to follow backend metadata and the real existing workspace remains accessible.
- Added frontend architecture, design system, tool catalog, and new-tool workflow documentation. Backend, API transport, and photo-processing logic were not changed.
- Browser viewport/E2E checks and hosted Vercel integration remain unverified.

## UI redesign and visual enhancement (2026-12-23)

- Refreshed the responsive application shell, dashboard, navigation, tool card, privacy panel, and Passport Photo workspace surfaces using centralized design tokens.
- Preserved the typed tool registry, API client, processing state/hooks, event handlers, and crop geometry. Styling around the crop editor does not change its source-coordinate mapping or rendered dimensions.
- Kept Phase 7 incomplete functionality explicit; no face detector or background processing capability was added.

## Phase 9 — Packaging and release preparation (2026-12-23)

- Added a Spring Boot `release` profile and Maven resource step to include the Vite production build in the executable JAR.
- Added Windows preview build/package scripts and a launcher with Java 25 check, readiness polling, browser opening, duplicate-instance recognition, port conflict handling, and clean Ctrl+C shutdown.
- Added installation, user, troubleshooting, release notes, and dependency/model license preparation documents.
- Release verification is blocked in this environment (Java 8 is on `PATH`; Java 25 is required). This is not a 1.0.0 release and no distribution artifact was produced.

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
