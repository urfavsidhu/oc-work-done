# Testing Strategy

## Status

No production code, build manifests, test frameworks, or test fixtures exist yet. No tests were run in Phase 1. The strategy below is planned.

## Backend (planned)

- Unit tests for framework-independent domain rules, crop validation, unit conversion, row centering, and layout fit.
- Adapter tests for image decoding, EXIF orientation, format validation, and processing engine boundaries.
- Spring integration tests for request validation, response/error contracts, tool metadata, origin protections, and upload limits.
- Security/resource tests for oversized bytes, excessive decoded pixels, malformed formats, cancellation, cleanup, and redacted errors.
- Deterministic synthetic or approved non-sensitive test images only.

## Frontend (planned)

- Type-check, lint, and unit tests for typed tool registry, routing, API error handling, and crop interaction.
- Component/accessibility tests for dashboard and tool UI.
- Browser integration tests for local API interaction, upload errors, and responsive preview behavior, without external services.

## Cross-component acceptance

When capabilities are implemented, verify the configured photo dimensions, physical-unit conversion and rounding policy, EXIF orientation, crop uncertainty warnings, long/full-body handling, row centering, A4 fit/margins, local background inference, and absence of photo network egress. Keep functional requirements separate from a prototype's observed behavior.

## Reporting

Record exact commands and actual results in `docs/TEST_REPORT.md` or an equivalent phase report. Mark checks as passed, failed, skipped, or not run. Never claim success for unexecuted commands. Phase 1 did not run tests because there is no application code or build setup.
