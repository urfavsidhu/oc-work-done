# API Contracts

## Smart validation and straightening updates (2026-12-29)

Automatic crop and one-click job failures use stable codes in both `code` and `status` fields. New/clarified codes are:

- `INSUFFICIENT_FRAMING`: the requested crop cannot include the detected face and required headroom within source bounds.
- `LOW_LANDMARK_CONFIDENCE`: both eye landmarks cannot be validated as a plausible eye pair.
- `EXCESSIVE_HEAD_TILT`: the measured in-plane roll exceeds the configured correction range or post-correction verification fails.
- `MULTIPLE_FACES_DETECTED`: automatic mode needs an explicit selected face index.
- `LOW_IMAGE_RESOLUTION`: source dimensions cannot supply the configured output pixels.

The one-click job's `steps` list includes `ANALYZE_HEAD_ORIENTATION` and `STRAIGHTEN_PHOTO`. These statuses are written by the backend; a skipped straightening stage means no correction was attempted. The UI hides that skipped correction row while retaining analysis.

The eye-landmark estimator measures in-plane roll only. It does not infer yaw, pitch, or whether a portrait meets an issuing authority's pose rules. The configured model's real-image roll accuracy is not verified; see [Test Report](TEST_REPORT.md) and [Known Issues](KNOWN_ISSUES.md).

## Modes and security

All app endpoints use `/api`. Passport Photo contracts are under `/api/v1/passport`.

- Local mode is the default. It binds to `127.0.0.1`, allows the exact `OC_WORK_DONE_DEV_ORIGIN` (default `http://localhost:5173`), checks loopback Host, and rejects `Sec-Fetch-Site: cross-site`.
- Cloud mode is explicit. It binds to `0.0.0.0:${PORT:8080}` and requires exact comma-separated `OC_WORK_DONE_ALLOWED_ORIGINS` and `OC_WORK_DONE_ALLOWED_HOSTS`. Forwarded headers are not trusted. CORS has credentials disabled and allows GET/POST/DELETE/OPTIONS, `Accept` and `Content-Type`.
- The frontend requires a current, versioned informed consent before sending a photo to a remote HTTPS URL. The choice is stored in browser localStorage; only the policy version is saved, not photos. Consent is specific to remote photo processing, can be reviewed/revoked, and must be reaccepted after a material policy version change. The backend is public and has no authentication; direct clients can still call it. CORS is not authentication.
- Local request limits: 20 MiB per file, 25 MiB per request, 8000 pixels per side and 40 million decoded pixels. Cloud: 8 MiB per file, 12 MiB per request, 4000 pixels per side and 8 million decoded pixels.
- Cloud mode permits one concurrent Passport Photo POST per instance; busy requests receive `429 PROCESSING_CAPACITY_REACHED`. This is a concurrency bound, not a rate limiter.
- Photos are not intentionally persisted by the application. Spring-managed multipart temporary files are request-scoped and cleaned after handling. All success image responses use `Cache-Control: no-store`.

## `GET /api/health`

Returns `200 application/json` `{ "status": "ok" }`. This is basic HTTP application health only; it does not initialize or validate AI models.

## `GET /api/tools`

Returns the authoritative tool registry. Passport Photo Maker is `AVAILABLE` if both configured model files exist and are nonempty; otherwise it is `COMING_SOON`. File presence does not validate model checksum or metadata. The processing adapters can still return a model error.

## `GET /api/v1/passport/presets`

Returns the currently exposed 35 × 45 mm, 300 DPI preset, 413 × 531 pixels, 7:9 ratio. Millimeter-to-pixel conversion uses decimal `HALF_UP` rounding.

## `POST /api/v1/passport/detect`

Consumes multipart `file` (JPEG/PNG). Returns `200 application/json` with a status, oriented source dimensions, detected face bounds/confidence/landmarks, and warning codes. Multiple faces are returned without arbitrarily choosing one. Missing/invalid YuNet model returns `503 MODEL_UNAVAILABLE`.

```powershell
curl.exe -F "file=@portrait.jpg" http://127.0.0.1:18080/api/v1/passport/detect
```

## `POST /api/v1/passport/crop`

Consumes multipart `file` plus a JSON `request` part. `mode` is `AUTO` or `MANUAL`; `presetId` defaults to `35x45mm`. Optional `selectedFaceIndex` is a zero-based face index for AUTO. MANUAL requires integer `manualCrop` coordinates in the EXIF-normalized source raster, top-left origin, right/bottom exclusive. Invalid bounds, resolution, and aspect ratio are rejected.

```json
{"mode":"MANUAL","presetId":"35x45mm","manualCrop":{"x":240,"y":180,"width":700,"height":900}}
```

Success is `200 image/jpeg` at exact preset dimensions with `X-Processing-Mode`, `X-Photo-Width-Px`, and `X-Photo-Height-Px`. Uncertain automatic framing returns `422 application/json` with failure code, status, warnings, and detections. Missing model returns 503.

## `POST /api/v1/passport/background`

Consumes multipart `file` (cropped 413 × 531 photo) and optional JSON `{ "backgroundColor": "#2563EB" }`. Color defaults to blue and must be a six-digit hex RGB value. Runs the configured local Java ONNX model, whether the API host is the user's local computer or an explicitly consented cloud backend. Missing/invalid MODNet returns `503 BACKGROUND_MODEL_UNAVAILABLE`. Success is `200 image/png`, exact dimensions, no-store.

## `POST /api/v1/passport/layout`

Consumes 1–25 repeated `photos` file parts already at configured output dimensions and an optional JSON `request`. Nullable layout fields use defaults: A4 portrait, 300 DPI, 35 × 45 mm, five per row, 3 mm gaps, 10 mm top/bottom margins, and a 5 mm fixed left margin. Optional fields are paper width/height, photo width/height, DPI, photos per row, horizontal/vertical spacing, top margin, minimum bottom margin, and minimum side margin. Placement is row-major: `row = index / photosPerRow`, `column = index % photosPerRow`, `x = minimumSideMarginMm + column × (photoWidthMm + horizontalSpacingMm)`, `y = topMarginMm + row × (photoHeightMm + verticalSpacingMm)`. Partial rows are left-aligned with the same X coordinate as full rows.

Success is full-resolution `200 image/png` with `X-Sheet-Width-Px` and `X-Sheet-Height-Px`. The renderer does not resize tiles. Invalid/overflowing layouts return 422.

## Legacy `POST /api/v1/passport/auto-process`

Consumes multipart `file` and optional JSON `request` with:

- `quantity`: integer 1–25, default 6. Twenty-five remains the default A4 capacity, not the initial copy count.
- `selectedFaceIndex`: zero-based integer for a multi-face source; no arbitrary face selection occurs.
- `backgroundColor`: six-digit RGB hex, default `#2563EB`.
- `layout`: optional layout overrides from `/layout`.

The current one-click sequence uses the default 35 × 45 mm preset and existing detection/crop, background, A4, and PDF engines. A crop failure returns `422 application/json` with the existing crop failure shape. Missing/invalid models return 503; the pipeline does not fabricate or skip required stages.

Successful response is `200 multipart/form-data` with `manifest` JSON, `crop` JPEG, `foreground` transparent PNG with the model alpha, `photo` initially composited PNG, full-resolution `sheet` PNG, and one-page A4 `pdf` bytes. The manifest includes `cropBounds` in EXIF-normalized source pixels (top-left origin, right/bottom exclusive), allowing the UI to reopen the actual crop without coordinate drift. Image parts are binary, not Base64. Response is no-store.

`POST /api/v1/passport/auto-process/jobs` uses the same result parts. The frontend retains the transparent foreground only in page memory. Later background-color, quantity, and spacing changes are composited and arranged in browser Canvas from that foreground; they do not call `/background`, `/layout`, or the job endpoint again. Reprocessing occurs only after a new upload or crop adjustment. Generated browser PNG files include a `pHYs` chunk for the selected DPI; the browser PDF and PNG share the same visible sheet raster.

```powershell
$request = '{"quantity":6,"backgroundColor":"#2563EB"}'
curl.exe -F "file=@portrait.jpg" -F "request=$request;type=application/json" http://127.0.0.1:18080/api/v1/passport/auto-process --output result.multipart
```

The frontend presents an individual photo, A4 PNG, and A4 PDF. The PDF and PNG are regenerated locally when settings change. The browser print action opens a print dialog; choose A4 and actual size/100%.

## Asynchronous one-click jobs

### `POST /api/v1/passport/auto-process/jobs`

Starts a bounded asynchronous processing job. Multipart parts are `file` and optional JSON `request` with `quantity` (1–25, default 6), `selectedFaceIndex` (zero-based optional AUTO selection), `backgroundColor` (six-digit RGB, default `#2563EB`), `layout` (optional `/layout` overrides), and `presetId` (currently `35x45mm`, default). `mode` is `AUTO` by default or `MANUAL`; MANUAL requires `manualCrop` in oriented source pixels, top-left origin, right/bottom exclusive. Manual jobs legitimately mark face detection skipped and continue at crop validation. Success is `202 application/json` with a random `jobId`. Only one job can run per backend instance; a second start receives `429 PROCESSING_BUSY`.

### `GET /api/v1/passport/auto-process/jobs/{jobId}`

Returns `200 application/json` with status, ordered stage statuses and safe failure information. The ten stages are `VALIDATE_UPLOAD`, `NORMALIZE_ORIENTATION`, `DETECT_FACE`, `CALCULATE_FRAMING`, `CROP_PHOTO`, `REMOVE_BACKGROUND`, `APPLY_BACKGROUND_COLOR`, `RENDER_PHOTO`, `ARRANGE_A4`, and `PREPARE_PREVIEW`. Each stage is `PENDING`, `RUNNING`, `COMPLETED`, `FAILED`, or `SKIPPED`. State transitions come from backend processing callbacks; the frontend does not synthesize completion percentages. A crop failure includes the existing crop failure payload and face detections.

### `GET /api/v1/passport/auto-process/jobs/{jobId}/result`

Returns `409 PROCESSING_JOB_NOT_COMPLETE` until successful completion. Success is the same no-store multipart response documented for the synchronous endpoint: JSON manifest, crop JPEG, transparent foreground PNG, initially processed photo PNG, full-resolution sheet PNG and A4 PDF.

### `DELETE /api/v1/passport/auto-process/jobs/{jobId}`

Requests cancellation and returns `204`. The worker stops at the next processing boundary; a native ONNX call may not be interruptible in the middle.

The Passport Photo page starts one shared `GET /api/health` readiness probe on entry so the service can wake while the user reviews settings or selects a photo. The upload workflow reuses a successful probe for 60 seconds. The probe allows three attempts, each bounded to 25 seconds, with 3- and 8-second backoff delays; the maximum is about 86 seconds. The UI distinguishes initial connection, waiting for startup, connected, and failure. Job creation is separately bounded to 30 seconds, and its sanitized HTTP error is shown after a successful health check rather than leaving the connection stage active. Readiness does not check model validity; `/api/tools` reports file-presence availability only.

Job IDs are 256-bit random bearer tokens. Keep them private. Upload bytes and results live only in bounded process memory; total retained result artifacts are capped at 40 MiB and completed/failed jobs expire after five minutes. No database or application-managed photo file is used. The job endpoints are process-local and require polling/result requests to reach the same backend instance.

## Errors

Standard errors include `timestamp`, HTTP `status`, `code`, `title`, safe human-readable `detail`, `path`, and field validation details where applicable. They omit stack traces, local paths, filenames, request bodies, and image data.

| HTTP | Representative codes |
| --- | --- |
| 400 | `VALIDATION_FAILED`, `CORRUPTED_IMAGE`, `MISSING_REQUEST_PART` |
| 403 | `ORIGIN_NOT_ALLOWED`, `HOST_NOT_ALLOWED`, local `CROSS_SITE_REQUEST` |
| 413 | `REQUEST_TOO_LARGE`, `IMAGE_TOO_LARGE`, `IMAGE_DIMENSIONS_EXCEEDED`, `LAYOUT_OUTPUT_TOO_LARGE` |
| 415 | `UNSUPPORTED_IMAGE_FORMAT` |
| 422 | `PHOTO_CAPACITY_EXCEEDED`, crop statuses, `PHOTO_DIMENSIONS_MISMATCH` |
| 429 | `PROCESSING_CAPACITY_REACHED` (cloud in-flight cap), `PROCESSING_BUSY` (job already running) |
| 503 | `MODEL_UNAVAILABLE`, `BACKGROUND_MODEL_UNAVAILABLE` |

## Verification limits

MockMvc verifies API adaptation and cloud allowlist/preflight behavior. Actual local YuNet/MODNet tests and the live Render job smoke use non-person synthetic inputs. No approved real portrait, browser remote-consent E2E, or container smoke has been verified. Live health, tools, CORS, and synthetic job responses are recorded in [Test Report](TEST_REPORT.md). See [Deployment](DEPLOYMENT.md) for the remaining hosting checks.
