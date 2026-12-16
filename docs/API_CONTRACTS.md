# API Contracts

## Status

No API is implemented. This document sets design constraints for a future local REST API; routes and schemas below are illustrative starting points, not a published or supported contract. Revisit them during the backend phase.

## Principles

- JSON for metadata and options; bounded multipart upload for image bytes.
- Local-only binding and strict origin/request validation as described in [Privacy and Security](PRIVACY_AND_SECURITY.md).
- Validate file size, media type, decoded dimensions, pixel count, preset IDs, and crop coordinates server-side.
- Return stable, non-sensitive error codes. Never include image data, local paths, stack traces, or personal metadata in errors or logs.
- Avoid persisting uploads. A request/response flow should release image resources after completion.

## Candidate endpoints

| Method and path | Purpose | Status |
| --- | --- | --- |
| `GET /api/v1/tools` | List authoritative tool descriptors | Proposed |
| `GET /api/v1/passport-photo/presets` | List supported photo-size presets | Proposed |
| `POST /api/v1/passport-photo/preview` | Validate an image and return preview/crop guidance | Proposed; privacy and response size to define |
| `POST /api/v1/passport-photo/sheet` | Compose an A4 sheet from a validated request | Proposed |

No endpoint should be considered committed until request/response schemas, size limits, lifecycle, cancellation, and error semantics are reviewed. The preview and sheet operations may need a different flow to avoid repeating large uploads; do not introduce persistent storage without explicit review.

## Candidate error shape

An RFC 9457-style problem response may include `type`, `title`, `status`, stable `code`, and a safe `detail`. Do not echo submitted values when they can contain private data. Define field-level validation errors carefully and cap their count and size.

## Open contract questions

- How to protect a loopback API from hostile websites and DNS rebinding while keeping local setup understandable.
- Whether large image processing is synchronous, cancellable, or uses short-lived in-memory job state.
- Maximum request bytes, dimensions, decoded pixels, output dimensions, and response bytes.
- Exact crop coordinate units and whether previews are encoded images or browser-renderable geometry.
- Whether the frontend is served by Spring Boot in production or separately with an explicit allowlist.
