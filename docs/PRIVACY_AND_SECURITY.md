# Privacy and Security

## Processing modes and photo consent

Local mode is the default for development and the Windows preview. The Java backend binds to loopback and processes photos on the same computer. It does not send photos to analytics, cloud storage, or a remote AI provider.

When the frontend is built with a non-loopback `VITE_API_BASE_URL`, it identifies the remote backend and will not send a photo until the user explicitly agrees to remote photograph processing in the first-use privacy flow. This is separate from general privacy-policy acceptance. The browser stores only the current consent policy version in `localStorage`; it never stores photographs there. Material changes to the destination, processing purpose, or handling terms require incrementing the policy version so the UI asks again. Users can review or revoke consent near the upload area. Revocation prevents further requests and cancels an active job where possible. Detection, crop, background, layout, and one-click endpoints all enforce the consent gate in the frontend client. Only HTTPS remote URLs are allowed. Vercel hosts static frontend assets; the photo is sent directly from the browser to the explicitly configured Render backend.

Cloud mode means the selected photograph and derived images are transmitted to and processed by the configured backend. The application does not intentionally persist photos or log request bodies, names, pixels, or image content. The one-click job holds the input in bounded process memory while processing and retains up to 40 MiB of result artifacts for at most five minutes; cancellation/expiry removes result references. Multipart requests may use framework-managed temporary files, which are cleaned by Spring after request handling. Render uses an ephemeral filesystem, but platform-level network/service metadata may still be processed under Render's terms. Do not upload a photo unless the user has consented to this remote handling.

## Local request protection

- Local profile binds to `127.0.0.1`; it validates loopback Host, exact configured local Origin, and rejects `Sec-Fetch-Site: cross-site`.
- The API uses bounded multipart request sizes and decoded image limits. The local image maximum is 20 MiB / 40 million pixels.
- CORS is narrowly configured and credentials are disabled. CORS is not a complete local-web security boundary; no per-session API capability/authentication exists.

## Cloud request protection

- Cloud profile is opt-in and binds to `0.0.0.0` on `${PORT:8080}`. It requires exact comma-separated `OC_WORK_DONE_ALLOWED_ORIGINS` and `OC_WORK_DONE_ALLOWED_HOSTS`; configure the actual Vercel origin and Render service hostname. Do not use wildcards.
- The filter validates the direct Host header and exact Origin before multipart/controller processing. It does not trust `Forwarded` or `X-Forwarded-*` headers. Valid cross-site browser requests are accepted only for configured origins; preflight supports GET, POST, DELETE and OPTIONS with only required headers. Credentials are disabled.
- Cloud upload limits are 8 MiB per image, 12 MiB per request, and 8 million decoded pixels, with 4000-pixel side bounds. Tomcat has two worker threads and a four-request accept queue. A global per-instance semaphore permits one active Passport Photo POST at a time and returns 429 when busy.
- There is no user-level rate limiter, authentication, or per-session request capability. Direct clients can call the public API; Host/Origin/CORS are not authentication. Do not treat these settings as a complete public-service abuse defense.
- Java uses a 45% maximum heap ratio in Docker to leave headroom for native ONNX and Java2D allocations. This is a conservative starting limit, not a measured guarantee that a free Render instance can complete model inference.

## Models and dependencies

Model files are not committed. YuNet and MODNet adapters verify expected checksums and model metadata on initialization. Docker defaults to checksum-verified model provisioning during build; `INCLUDE_LOCAL_MODELS=false` deliberately creates a model-free image. Upstream declares the MODNet artifact Apache-2.0 and the YuNet model directory MIT; review license notices, source terms, and training-data provenance before redistribution. Processing never downloads model files.

## Health and capability accuracy

`GET /api/health` performs no image processing and exposes no model paths or personal information. HTTP 200 is only application health. `GET /api/tools` reports the Passport Photo module unavailable/coming soon unless configured model files are present; the processing adapters may still reject corrupt or incompatible model files explicitly.

## Remaining security work

- A public cloud deployment needs threat review and an abuse/rate-limiting strategy appropriate to Render's proxy chain. The app does not trust proxy headers to infer client identity.
- Free Render RAM/cold start and real Linux ONNX peak memory are not tested here. Real portrait quality is not visually verified.
- Vercel and Render deployment credentials are not available to this task; no hosted environment has been changed.
