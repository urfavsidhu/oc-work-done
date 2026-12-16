# Architecture

## Status and goals

The modular monolith direction is established. Phases 2–4 implement the Spring Boot shell, React dashboard, bounded crop engine, and A4 layout engine. Phase 5 exposes the backend processing services through versioned multipart REST endpoints; the frontend photo workflow remains unimplemented. The design favors local processing, feature ownership, and replaceable image engines without a dynamic plugin loader.

## Runtime shape

```text
Browser (React + TypeScript)
  ├─ dashboard and typed tool UI registry
  └─ same-origin or explicitly allowed local API requests
             │ REST / JSON + bounded image upload
             ▼
Spring Boot adapter (loopback only)
  ├─ shared request validation, error mapping, local-origin protections
  ├─ authoritative tool metadata registry
  └─ Passport Photo feature orchestration
       ├─ framework-independent Java processing services
       ├─ replaceable face detection port → OpenCV implementation (planned)
       ├─ replaceable background removal port → local ONNX implementation (planned)
       └─ independent A4 layout engine and renderer
```

**Implemented:** the Phase 2 API/UI foundation; Phase 3 bounded decoder, preset, pure crop calculator, manual validation, exact-size photo renderer; Phase 4 independent A4 layout calculation, capacity checks, full-resolution sheet rendering, and scaled preview; and Phase 5 preset/detect/crop/layout REST endpoints with DTO validation, binary output, request limits, and loopback-origin checks. There is no concrete face detection adapter or photo UI; automatic detection returns an explicit unavailable-model error. A per-session request capability remains unimplemented.

The browser handles presentation and user interaction. Spring Boot exposes REST endpoints, validates requests, coordinates feature services, and serializes responses. Core rules and image transformations belong in plain Java services and value types, not controllers or React components. The A4 layout engine is independent of face detection and background removal.

## Backend package boundaries

Use a consistent root namespace `com.ocworkdone` and organize by feature rather than broad technical layers alone. A future source tree could look like:

```text
com.ocworkdone
├── application/                 # application bootstrap and composition
├── shared/api/                  # common error response and HTTP concerns
├── tools/                       # authoritative tool descriptors and registry
└── passport/
    ├── api/                     # REST request/response adapters
    ├── application/             # use-case orchestration
    ├── domain/                  # crop, preset, and layout rules/value types
    ├── image/                   # decoding/encoding boundary and validation
    ├── face/                    # face detection port and adapters
    ├── background/              # background removal port and adapters
    └── layout/                  # A4 geometry and placement
```

This is a logical guide, not a requirement to create empty packages now. Keep the domain and image logic independent of Spring where practical. Use constructor injection and explicit interfaces only at genuine replacement boundaries. Avoid circular dependencies and unnecessary abstractions.

## Tool registration contract

Each tool has a stable descriptor with `id`, `displayName`, `description`, `category`, `route`, and `availability`. IDs are unique, stable machine identifiers; routes are frontend paths. Availability should be a closed enum such as `AVAILABLE`, `COMING_SOON`, or `UNAVAILABLE`, with clear UI behavior. Do not expose a descriptor as available until its backend capability is usable.

The backend registry is authoritative for processing capability and metadata. It should be a lightweight, statically composed registry for this modular monolith, not a dynamic classpath/module loader. The frontend keeps a typed registry mapping supported tool IDs to UI components and routes. The frontend registry controls presentation; it cannot make a backend capability available. Unknown IDs and mismatched metadata should fail safely.

Initial entries should describe only the dashboard and the explicitly scoped Passport Photo Maker. Do not invent future tools.

## Replaceable processing boundaries

- Face detection: a `FaceDetector`-like port accepts a decoded image and returns normalized detections plus confidence/quality information. A face-unavailable or low-confidence outcome is explicit. OpenCV is a planned adapter, not part of Phase 1.
- Background removal: a `BackgroundRemover`-like port accepts an image and returns a mask/transformed result or a typed failure. ONNX Runtime with a locally installed compatible model is planned. Model loading and licensing require a later decision.
- A4 layout: implemented in `passport.layout`. Independent geometry and placement logic receives photo presets and sheet settings and returns validated placements. Java2D rendering consumes already-cropped preset-sized rasters; it does not detect faces, decode images, or call HTTP APIs.

Use ordinary constructor composition. No remote AI service and no dynamic plugin loading are part of the design.

## Validation and errors

Validate at the HTTP boundary and again at domain boundaries where invariants matter. Set limits for request bytes, dimensions, and decoded pixels before allocating large rasters. Use stable error codes and a common problem response that does not reveal file paths, payloads, stack traces, or sensitive metadata. Controllers adapt requests and responses; they do not own crop or layout algorithms.

## Local security boundary

The service is intended to listen only on `127.0.0.1` (and, if required, `::1`), not all interfaces. Define exact allowed browser origins and validate `Host`/`Origin` on state-changing and upload requests. Browser same-origin deployment or a narrowly configured development proxy is preferred. A local API may need a per-session capability/CSRF defense; the exact bootstrap mechanism remains an open design item. CORS by itself does not prevent DNS rebinding or all local cross-origin attacks. See [Privacy and Security](PRIVACY_AND_SECURITY.md).

## Frontend boundaries

Use React for presentation and interaction, TypeScript strict mode for contracts, and React Router for tool routes. A typed registry maps tool IDs to components. Keep tool-specific UI under its feature directory; shared dashboard/layout primitives live in shared UI. API transport and error decoding live in a small shared client. The browser is not trusted to enforce backend validation.

## Architecture Decision Records

ADRs in `docs/adr/` capture the initial choices. Status `Accepted` means the direction is approved as a design constraint, not implemented. New evidence may supersede an ADR with a new record rather than silently rewriting history.

Suggested ADR format: title and status; context; alternatives considered; decision; consequences; date and links to superseding ADRs.
