# Privacy and Security

## Requirements

Portrait photographs can contain sensitive personal data. Processing is local to the user's computer. Photos are not sent to external servers, analytics, cloud storage, or remote AI services. The application has no persistent photo store and does not log image contents, request bodies, filenames, personal information, or sensitive metadata.

## Local API boundary

The server binds to `127.0.0.1`. A servlet filter checks API `Host` and `Origin` before multipart parsing: Host must be `localhost` or `127.0.0.1`; a supplied Origin must exactly match the configured `OC_WORK_DONE_DEV_ORIGIN`; `Sec-Fetch-Site: cross-site` is rejected. Origin-less local command-line clients are supported. CORS allows only the configured origin and the API's read/write methods, without credentials.

These controls reduce browser-based cross-origin risk but do not provide authentication or fully prevent DNS rebinding. A per-session request capability/CSRF mechanism and deployment threat review remain open.

The frontend API client also validates its configured base URL as HTTP(S) on a loopback hostname before sending requests. This prevents a mistaken or malicious `VITE_API_BASE_URL` from directing photo requests to a remote host. It has static and build verification only; browser-level network interception has not been tested in the Phase 8 audit.

## Request limits and data lifecycle

- Spring multipart maximum: 20 MiB per file and 25 MiB per request. Tomcat request workers, connections, and queued accepts are capped in the application configuration.
- Spring may use a temporary file above its 1 MiB memory threshold; the multipart resolver owns and removes request temp files after handling. Application code does not copy uploads into persistent locations.
- Decoded images are limited to 8000 × 8000 and 40 million pixels. JPEG/PNG format is identified from content.
- Layout accepts at most 25 photos, caps decoded tile pixels cumulatively, sheet raster size at 20 million pixels, and encoded PNG response size at 32 MiB.
- Processing is synchronous. Image/raster references are flushed/released after response generation. The frontend can abort fetch requests, but this does not guarantee cancellation of backend work already in progress.
- Generated crops and sheets are binary responses with `Cache-Control: no-store`; the server does not retain outputs.

## Errors and logging

Errors do not echo input values, image names, filesystem paths, stack traces, pixels, or model internals. Multipart DTOs and file objects are not logged. Unexpected processing exceptions return a generic `INTERNAL_ERROR` response.

## Verification and limitations

Earlier MockMvc integration tests cover hostile Origin/Host and cross-site Fetch Metadata, oversized image bytes, malformed content, field validation, and response types. These were not rerun cleanly against the current tree during Phase 8. Spring/Tomcat container parsing limits and cleanup behavior rely on framework behavior and were not independently tested at the servlet-container level. No security certification is implied.

YuNet and OpenCV native files are not included; no remote inference is used. After dependencies and any reviewed local model are installed, runtime processing should not require internet. A PWA would not replace the local Java backend.
