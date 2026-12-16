# Privacy and Security

## Requirements

Portrait photographs can contain sensitive personal data. The product is intended to process them locally on the user's computer. It must not upload photos to external servers, analytics, cloud storage, or remote AI services. Do not add persistent storage without explicit approval. Prefer in-memory operations with bounded resources and safe temporary-file cleanup if files are unavoidable.

Do not log image contents, raw request bodies, filenames, personal information, or sensitive metadata. Avoid diagnostic traces that serialize request objects containing uploads. Minimize metadata in output files.

## Local web threat model

Loopback binding reduces network exposure but does not by itself protect a local service from a malicious website. CORS is not an authentication mechanism and is not a complete defense against DNS rebinding or all browser request patterns. Phase 2 binds the API to `127.0.0.1` and configures an exact-origin development CORS allowlist; these controls are a foundation only, and Host/Origin validation plus a future upload request capability/CSRF design remain open.

Future implementation must:

- Bind only to loopback addresses; never default to `0.0.0.0` or a LAN interface.
- Validate `Host` and `Origin` for browser-facing requests and allow only exact expected origins.
- Use same-origin serving or a narrowly configured development proxy where practical.
- Define a CSRF/request capability strategy for uploads and state-changing endpoints, with a safe bootstrap and lifecycle. This remains an unresolved design item.
- Reject unexpected content types and oversized requests before expensive decoding.
- Validate actual decoded format, dimensions, pixel count, and resource use; do not trust client validation.
- Return non-sensitive error details and avoid exposing filesystem paths, stack traces, or model internals.
- Keep dependencies and local models pinned, reviewed, and licensed for offline use.

## Data lifecycle

The target lifecycle is request-scoped processing with prompt release of byte buffers and image objects. If temporary files are necessary, use restrictive permissions, non-predictable names, bounded storage, and cleanup on success, failure, and cancellation. Do not retain originals or results without an explicit opt-in requirement and documented retention behavior.

## Offline operation

After Java/Node dependencies, native libraries, and model files have been installed, runtime image processing should not require internet. Installation-time downloads and update behavior need separate documentation. A PWA can cache the frontend, but it does not replace the local Java processing backend.

## Verification

Security behavior is unverified until implementation exists and tests exercise hostile origins, host validation, upload limits, malformed images, resource exhaustion boundaries, error redaction, and cleanup. No security certification is implied by this design document.
