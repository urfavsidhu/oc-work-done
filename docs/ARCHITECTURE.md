# Architecture

## Runtime modes

OC Work Done is a Java-centered modular monolith with a React/TypeScript frontend. It has two deliberately separate backend modes:

- **Local (default):** Spring Boot binds to `127.0.0.1`; photos are processed on the user's computer. The frontend uses the local API URL from `VITE_API_BASE_URL` or the development default.
- **Cloud (explicit):** the `cloud` Spring profile binds to `0.0.0.0`, uses Render's `PORT`, and requires exact configured frontend origins and request Host names. Before any image request, the frontend clearly identifies remote processing and asks the user to consent. A cloud request is not processing on the user's device.

```text
React / TypeScript
  ├─ Dashboard and typed tool registry
  ├─ Local API or explicitly configured HTTPS cloud API
  └─ Versioned, persistent cloud-photo consent gate before sending a photo remotely
          │ REST / JSON and bounded multipart image bytes
          ▼
Spring Boot REST adapter
  ├─ Local profile: loopback Host/origin checks
  ├─ Cloud profile: exact configured Host/origin checks, CORS, one active photo request
  └─ Passport Photo orchestration
       ├─ Image validation and EXIF normalization
       ├─ YuNet face detection via ONNX Runtime Java
       ├─ Pure Java crop calculator / manual validation
       ├─ MODNet background matte via ONNX Runtime Java
       └─ Independent A4 layout, Java2D renderer, PDFBox output
```

Health (`GET /api/health`) confirms only that the HTTP application is serving. It does not prove that YuNet or MODNet model files exist or are valid. Tool availability reflects model file presence; processing adapters perform integrity and metadata checks and return explicit errors if those checks fail.

## One-click progress jobs

One-click processing uses an in-memory job service with one active job per backend process. The frontend polls ordered processing states and retrieves binary result artifacts after completion. Job identifiers are unguessable bearer tokens; completed results expire after five minutes. This does not use a database, but it requires the job start, polling, and result requests to reach the same process.

## Module boundaries

Backend code uses `com.ocworkdone` and is organized by feature. The `passport` module owns its REST DTOs, orchestration, crop and image rules, face and background adapters, and A4 layout. Controllers validate/adapt transport data and do not duplicate business logic. Image processing remains independent of React and HTTP where practical. `FaceDetector` and `BackgroundRemover` are replaceable processing interfaces. The UI uses a typed frontend tool registry; backend tool metadata remains authoritative for server processing availability.

The application does not use a database, authentication system, dynamic plugin loader, external AI provider, or remote photo storage. User images are not intentionally persisted. Spring multipart temporary files and generated in-memory rasters are request-scoped and bounded.

## API and error boundaries

REST APIs live under `/api` and Passport Photo endpoints under `/api/v1/passport`. DTOs are separate from internal crop, image, and placement values. Image format is checked from file content. Uploaded bytes, decoded dimensions, layout capacity, model sizes, and cloud concurrency have explicit limits. Errors do not return stack traces, local paths, or image payloads.

## Security boundaries

Local mode stays loopback-only and checks exact origin, Host, and browser fetch metadata. Cloud mode is opt-in. It requires nonempty `OC_WORK_DONE_ALLOWED_ORIGINS` and `OC_WORK_DONE_ALLOWED_HOSTS`; forwarded headers are not used to authorize requests. Cloud CORS is credential-free and allows only configured origins and required methods/headers. One in-memory semaphore limits photo processing to one active request per instance. This is a capacity guard, not authentication or a request-rate limiter. Public direct API calls remain possible; review abuse controls before production use. CORS does not prevent direct API abuse.

## Docker and hosted deployment

The backend Docker build context is `backend/`. Its multi-stage Java 25 image runs headless and as a non-root user, reads the runtime `PORT`, and uses a conservative heap ceiling. The image build provisions checksum-pinned models by default; set `INCLUDE_LOCAL_MODELS=false` for an intentionally model-free build. The Java application never downloads models at request time. Render's live service must rebuild from this branch before it can use the models.

Vercel serves the static Vite build; it never handles image requests through a Vercel function. On the Passport Photo page, the frontend starts a shared health readiness probe before upload, then reuses a successful result for 60 seconds. It uses at most three 25-second health attempts with 3- and 8-second backoff delays. Browser photo requests go to the configured HTTPS Render API only after the current versioned remote-photo consent is present. See [Deployment](DEPLOYMENT.md) for exact configuration and known hosting constraints.

## Decisions

- Modular monolith rather than microservices.
- Java core processing and Java2D for deterministic A4 placement.
- ONNX Runtime Java for local YuNet and MODNet inference; inference itself never downloads models.
- No database or persistent photo store.
- Crop/layout measurements use millimeters; raster positions convert absolute millimeter positions to pixels with the documented rounding policy to avoid accumulated spacing error.
- Local mode remains the default; cloud mode requires explicit deployment configuration and current informed consent for remote photo processing before image transmission.

See [ADRs](adr/) for alternatives and consequences. See [Privacy and Security](PRIVACY_AND_SECURITY.md) for the photo handling disclosure.
