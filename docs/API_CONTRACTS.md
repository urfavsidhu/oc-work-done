# API Contracts

## Status

Phase 5 exposes the existing in-memory crop and A4 engines. The photo APIs are versioned under `/api/v1/passport`. The service binds to `127.0.0.1`; requests are size-bounded, origin/host checked, and do not persist photos. The React frontend uses these contracts for manual crop and A4 layout. The older `/api/health` and `/api/tools` foundation endpoints remain.

## Security and payload limits

- Allowed browser origin is the exact configured `OC_WORK_DONE_DEV_ORIGIN` (default `http://localhost:5173`). Other origins and non-loopback Host values receive a standard JSON `403`.
- Requests without `Origin` are supported for command-line clients, but must use a loopback Host. `Sec-Fetch-Site: cross-site` is rejected.
- Multipart file maximum is 20 MiB; total multipart request maximum is 25 MiB. JPEG and PNG are identified from actual file content.
- Decoded images are bounded by the Phase 3 default 8000 × 8000 dimensions and 40 million pixels.
- Layout accepts 1–25 photos per request, requires each cropped image to match configured output dimensions, and caps sheet rasters at 20 million pixels.
- Processing is synchronous and in-memory/request-scoped. Spring multipart temporary content is cleaned by the framework after request handling; no application photo archive exists.

## Endpoints

### `POST /api/v1/passport/auto-process`

Runs the existing detection/crop, local background-composition, A4 layout, and PDF generation engines in sequence. It accepts multipart `file` (required JPEG or PNG) and an optional JSON `request` part. Request fields are `quantity` (integer 1–25, default 25), `selectedFaceIndex` (zero-based, only needed for multiple faces), `backgroundColor` (six-digit hex, default `#2563EB`), and optional `layout` with the same nullable fields/defaults as the `/layout` request. The current workflow uses the 35 × 45 mm, 300 DPI preset (413 × 531 px).

On success, the endpoint returns `200 multipart/form-data` with `manifest` (JSON), `crop` (JPEG), `photo` (background-composited PNG), `sheet` (full-resolution A4 PNG), and `pdf` (single-page A4 PDF) parts. The response is `Cache-Control: no-store`; image bytes are binary multipart fields, not Base64. A crop failure returns `422 application/json` with the existing `CropFailureResponse`, including face detections when available. Missing/invalid local models return their model-specific `503` error. No uploaded input or output is persisted by the application.

Example:

```powershell
$request = '{"quantity":25,"backgroundColor":"#2563EB"}'
curl.exe -F "file=@portrait.jpg" -F "request=$request;type=application/json" http://127.0.0.1:18080/api/v1/passport/auto-process --output result.multipart
```

The browser parses the multipart response and provides individual photo, A4 PNG, and PDF previews/downloads. The print control opens the browser print dialog; choose A4 and actual size / 100% scale. Review the generated photo before printing.

### `GET /api/health`

Returns `200 application/json`: `{ "status": "ok" }`.

### `GET /api/tools`

Returns authoritative tool metadata. Passport Photo Maker is `AVAILABLE` when both configured local model files exist; otherwise it is `COMING_SOON`. A corrupt/incompatible file can still fail at processing time with a model-specific `503`.

### `GET /api/v1/passport/presets`

Returns `200 application/json` with available preset metadata. Initial list contains the default `35x45mm` preset: 35 × 45 mm, 300 DPI, 413 × 531 px, aspect ratio 7:9. The pixel conversion is decimal `HALF_UP`.

### `POST /api/v1/passport/detect`

Consumes `multipart/form-data` with required `file` (JPEG/PNG). Returns `200 application/json` with `status`, face `detections`, source-pixel `bounds`, confidence, available landmarks, and warning codes. No-face, low-confidence, and multiple-face results are explicit statuses; the endpoint never chooses an arbitrary detection.

If the local detector model is missing or invalid, returns `503 application/json` with code `MODEL_UNAVAILABLE`. No model is downloaded by the server.

Example:

```powershell
curl.exe -F "file=@portrait.jpg" http://127.0.0.1:8080/api/v1/passport/detect
```

### `POST /api/v1/passport/crop`

Consumes multipart `file` and required JSON `request` part:

```json
{
  "mode": "MANUAL",
  "presetId": "35x45mm",
  "manualCrop": { "x": 240, "y": 180, "width": 700, "height": 900 }
}
```

`mode` is required: `AUTO` or `MANUAL`. `presetId` is optional and defaults to `35x45mm`. `selectedFaceIndex` is optional and applies only to `AUTO`; multiple faces without a selection return a warning response instead of selecting one. `manualCrop` is required for `MANUAL` and rejected for invalid bounds, minimum resolution, or aspect ratio.

Coordinates are integer pixels in the EXIF-normalized source raster, origin top-left, right/bottom exclusive. Successful results return `200 image/jpeg` at the exact preset pixel dimensions. Response headers include `X-Processing-Mode`, `X-Photo-Width-Px`, and `X-Photo-Height-Px`. Automatic detection failures that need user action return `422 application/json` with crop status and warning codes. Detector absence returns `503`.

The crop `422` body contains `code`, a human-readable `message`, processing `status`, `warnings`, and (for automatic detection) `detections`.

Example:

```powershell
$request = '{"mode":"MANUAL","presetId":"35x45mm","manualCrop":{"x":240,"y":180,"width":700,"height":900}}'
curl.exe -F "file=@portrait.jpg" -F "request=$request;type=application/json" http://127.0.0.1:8080/api/v1/passport/crop --output crop.jpg
```

### `POST /api/v1/passport/layout`

Consumes `multipart/form-data` with 1–25 repeated `photos` file parts (already cropped) and an optional JSON `request` part. With no request part, Phase 4 defaults are used. Optional fields override paper width/height, photo width/height, DPI, photos per row, horizontal/vertical spacing, top margin, minimum bottom margin, and minimum side margin. Millimeter settings use decimal numbers. DPI is limited to 600 and paper dimensions to 5000 mm; preset dimensions, row count, and margins are validated through the layout engine.

Example:

```powershell
$request = '{"photosPerRow":5,"horizontalSpacingMm":3,"verticalSpacingMm":3}'
curl.exe -F "photos=@crop-1.jpg" -F "request=$request;type=application/json" http://127.0.0.1:8080/api/v1/passport/layout --output sheet.png
```

Success returns `200 image/png` containing the full-resolution sheet and headers `X-Sheet-Width-Px` and `X-Sheet-Height-Px`. It never resizes tile images. Invalid or overflowing layouts return `422 application/json`.

### `POST /api/v1/passport/background`

Runs the installed local MODNet ONNX model on one already-cropped passport photo. Consumes `multipart/form-data` with required `file` (JPEG or PNG, exactly 413 × 531 px for the current preset) and optional JSON `request` part:

```json
{ "backgroundColor": "#2563EB" }
```

`backgroundColor` is optional, defaults to blue `#2563EB`, and must be a six-digit hex RGB color. The API does not store the image. The local model is configured with `OC_WORK_DONE_MODNET_PATH` or the default `backend/models/modnet_photographic_portrait_matting.onnx`; it must be installed explicitly with `scripts/download-modnet.ps1`. Image processing never downloads it.

Success returns `200 image/png` with the same 413 × 531 pixel dimensions and `Cache-Control: no-store`. Missing, invalid, incompatible, or oversized model files return `503 application/json` with code `BACKGROUND_MODEL_UNAVAILABLE`. Invalid colors return `400 VALIDATION_FAILED`; wrong photo dimensions return `422 PHOTO_DIMENSIONS_MISMATCH`; malformed or unsupported uploads use common image errors. The result is a matte composite, not a transparent PNG. Inspect the result before using it.

Example:

```powershell
$request = '{"backgroundColor":"#2563EB"}'
curl.exe -F "file=@cropped-photo.jpg" -F "request=$request;type=application/json" http://127.0.0.1:8080/api/v1/passport/background --output background-preview.png
```

## Error contract

API errors retain the foundation fields `timestamp`, numeric HTTP `status`, `code`, `title`, human-readable `detail`, and `path`, plus an `errors` array for safe field-validation details (`field`, `code`, `message`). Crop-processing results requiring manual action use the distinct 422 shape above. Errors do not echo submitted values, filenames, local paths, image bytes, stack traces, or model internals.

| HTTP | Example codes | Meaning |
| --- | --- | --- |
| 400 | `VALIDATION_FAILED`, `CORRUPTED_IMAGE`, `MISSING_REQUEST_PART` | Invalid JSON/fields, malformed image, or missing multipart part |
| 403 | `ORIGIN_NOT_ALLOWED`, `HOST_NOT_ALLOWED`, `CROSS_SITE_REQUEST` | Local API request protection rejected the request |
| 413 | `REQUEST_TOO_LARGE`, `IMAGE_TOO_LARGE`, `IMAGE_DIMENSIONS_EXCEEDED`, `LAYOUT_INPUT_PIXELS_EXCEEDED`, `LAYOUT_OUTPUT_TOO_LARGE` | Encoded request/image, decoded bounds, aggregate tile pixels, or generated output cap exceeded |
| 415 | `UNSUPPORTED_IMAGE_FORMAT` | Content is not supported JPEG or PNG |
| 422 | `PHOTO_CAPACITY_EXCEEDED`, `PHOTO_DIMENSIONS_MISMATCH`, `INSUFFICIENT_SOURCE_RESOLUTION`, `MULTIPLE_FACES`, `NO_FACE_DETECTED`, `LOW_CONFIDENCE`, `INVALID_CROP_REGION` | Validly parsed request cannot produce the requested result without user action |
| 503 | `MODEL_UNAVAILABLE`, `BACKGROUND_MODEL_UNAVAILABLE` | Automatic face detection or local background removal has no configured working model |
| 500 | `INTERNAL_ERROR` | Unexpected processing failure with generic detail |

Detection/crop warning codes are `MANUAL_ADJUSTMENT_REQUIRED`, `MULTIPLE_FACES_REQUIRE_SELECTION`, `LOW_DETECTION_CONFIDENCE`, `FACE_TOO_SMALL`, `INSUFFICIENT_SOURCE_RESOLUTION`, `FACE_NEAR_IMAGE_BOUNDARY`, `INVALID_CROP_REGION`, and `ASPECT_RATIO_MISMATCH`.

## Local API testing

Start the backend from `backend/` with Java 25 and `.\mvnw.cmd spring-boot:run`. Run the full MockMvc suite with `.\mvnw.cmd --batch-mode clean verify`. The earlier verification run used Java 21 and installed Maven 3.9.12 after the wrapper failed to bootstrap in that environment. For browser requests, send the exact allowed `Origin` (`http://localhost:5173` by default); other origins, non-loopback Host values, and `Sec-Fetch-Site: cross-site` are rejected. Multipart limits are 20 MiB per file and 25 MiB per request; Tomcat request workers and queued accepts are bounded.

## Limitations

- YuNet is implemented using ONNX Runtime Java and the pinned OpenCV Zoo YuNet 2023mar tensor format. The API uses deterministic mock detectors for route tests; a separate blank-image test exercises real ONNX inference. No approved portrait fixture is available for a positive detection, crop framing, or visual-quality evaluation.
- No async job API, server-side cancellation, rate limiting, authentication, print endpoint, or persistence is included. Background removal is synchronous, local, and separately model-configured.
- Origin/Host validation and CORS are local protections, not a substitute for OS-level isolation or a fully designed per-session request capability.
