# API Contracts

## Status

The foundation API implements `GET /api/health` and `GET /api/tools`. No photo upload or processing endpoints exist. The response contracts below describe current foundation behavior; future image routes remain proposals.

## Principles

- JSON for metadata and options; bounded multipart upload for image bytes.
- Local-only binding and strict origin/request validation as described in [Privacy and Security](PRIVACY_AND_SECURITY.md).
- Validate file size, media type, decoded dimensions, pixel count, preset IDs, and crop coordinates server-side.
- Return stable, non-sensitive error codes. Never include image data, local paths, stack traces, or personal metadata in errors or logs.
- Avoid persisting uploads. A request/response flow should release image resources after completion.

## Implemented foundation endpoints

| Method and path | Purpose | Status |
| --- | --- | --- |
| `GET /api/health` | Return `{ "status": "ok" }` when the API is running | Implemented |
| `GET /api/tools` | List authoritative tool descriptors in `{ "tools": [...] }` | Implemented |

The Passport Photo Maker descriptor has `id`, `displayName`, `description`, `category`, `route`, and `availability`; its current availability is `COMING_SOON`.

## Proposed future endpoints

| Method and path | Purpose | Status |
| --- | --- | --- |
| `GET /api/v1/passport-photo/presets` | List supported photo-size presets | Proposed |
| `POST /api/v1/passport-photo/preview` | Validate an image and return preview/crop guidance | Proposed; privacy and response size to define |
| `POST /api/v1/passport-photo/sheet` | Compose an A4 sheet from a validated request | Proposed |

No endpoint should be considered committed until request/response schemas, size limits, lifecycle, cancellation, and error semantics are reviewed. The preview and sheet operations may need a different flow to avoid repeating large uploads; do not introduce persistent storage without explicit review.

## Implemented error shape

Application errors return JSON with `timestamp`, `status`, `code`, `title`, `detail`, and `path`. Unknown routes use `NOT_FOUND`; unsupported methods use `METHOD_NOT_ALLOWED`; unexpected exceptions use a generic `INTERNAL_ERROR` detail. Error payloads do not include stack traces or request data. Requests rejected by the Spring CORS layer may receive its plain `403 Invalid CORS request` response before controller error handling.

## Future error contract considerations

Consider whether to align future errors with RFC 9457 while retaining stable error codes and safe details. Do not echo submitted values when they can contain private data. Define field-level validation errors carefully and cap their count and size.

## Open contract questions

- How to protect a loopback API from hostile websites and DNS rebinding while keeping local setup understandable.
- Whether large image processing is synchronous, cancellable, or uses short-lived in-memory job state.
- Maximum request bytes, dimensions, decoded pixels, output dimensions, and response bytes.
- Exact crop coordinate units and whether previews are encoded images or browser-renderable geometry.
- Whether the frontend is served by Spring Boot in production or separately with an explicit allowlist.
