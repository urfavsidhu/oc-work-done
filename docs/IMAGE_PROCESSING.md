# Passport Photo Crop Engine

## Current implementation status

Phase 3 implements an independently testable Java image input, preset, face-detection boundary, crop geometry, manual crop validation, and raster rendering foundation. No image upload API or advanced frontend controls exist. The tool must remain unavailable in the UI until its complete user workflow and local detector setup are integrated.

### Image input

`ImageLoader` trusts decoded content rather than a filename or claimed MIME type. It accepts JPEG and PNG only, bounds encoded bytes while reading (default 20 MiB), checks dimensions (default 8000 × 8000 and 40 million pixels) before raster decode, normalizes to RGB, and applies JPEG EXIF orientation values 1–8. The reader is disposed in all paths and the decoded source raster is flushed after normalization. Limits are configurable with `ImageLimits`; HTTP request limits still need to be configured before an upload endpoint is added.

Errors use `ImageValidationException` with safe, user-readable reasons. The loader does not persist source data or log filenames/pixels. Callers own the resulting `BufferedImage` and should flush it at the end of request processing.

### Presets and rounding

`PhotoPreset` is immutable. Physical millimeters are authoritative; integer raster dimensions are calculated with decimal arithmetic and `HALF_UP`: `roundHalfUp(mm × DPI ÷ 25.4)`. The default 35 × 45 mm at 300 DPI is 413 × 531 pixels. The intended crop geometry uses the physical 7:9 aspect ratio; the raster ratio differs slightly because both dimensions are rounded. Output pixels are exact configured dimensions; that does not claim exact physical size on a printer or display.

### Crop geometry and manual crops

`CropCalculator` is pure Java and independent of face detection. It derives a taller portrait crop from the face box, configurable face-height occupancy (default 62%), and headroom (default 8% of crop height); the crop is therefore larger than the detected face and reserves lower space for chin/shoulders. These are initial heuristics, not jurisdiction-specific passport rules. It maintains the preset aspect ratio and refuses to clip at image edges. Boundary and uncertain cases return a status and manual-adjustment warning.

Manual coordinates are integer source pixels in the EXIF-normalized image, origin at the top-left, with right/bottom exclusive. The `CropCalculator.validateManual` path checks bounds, minimum source and crop sizes, output resolution, and aspect ratio (0.5% relative tolerance). Rotation controls are not implemented; orientation normalization always precedes these coordinates.

`PhotoCropService.render` renders only a validated crop rectangle to exact output dimensions using Java2D. It never squeezes the entire source portrait into the output frame.

### A4 sheet layout and rendering

`A4LayoutCalculator` works in millimeters; `A4Renderer` handles rasters. `LayoutConfig.defaults()` uses A4 portrait 210 × 297 mm, preset 35 × 45 mm at 300 DPI, five photos per row, 3 mm horizontal/vertical gaps, 10 mm top and minimum bottom margins, and minimum 5 mm side margins.

- Row width for `n` photos is `n × photoWidth + (n - 1) × horizontalGap`.
- Column capacity is `floor((paperWidth - 2 × minimumSideMargin + horizontalGap) / (photoWidth + horizontalGap))`.
- Row capacity is `floor((paperHeight - topMargin - minimumBottomMargin + verticalGap) / (photoHeight + verticalGap))`.
- Maximum photo capacity is configured photos per row multiplied by row capacity. For defaults this is 5 × 5 = 25.
- Each actual row is independently centered: `(paperWidth - actualRowWidth) / 2`. This centers a partial last row using its own photo count.
- Rows start at the top margin; y increments by photo height plus vertical gap. There is no added gap after the last row. Default five full rows use 237 mm; the remaining bottom space is 50 mm, above the 10 mm minimum.

The default full row is 187 mm wide (5 × 35 + 4 × 3), leaving 23 mm total or 11.5 mm on each side. Configurations that do not fit and photo counts over capacity are rejected; photos are never shrunk to fit.

Sheet canvas and every absolute x/y position are converted independently with decimal `HALF_UP`: `roundHalfUp(mm × DPI / 25.4)`. Width/height use the same conversion. Rounding absolute positions avoids accumulating a rounded gap step; pixel gaps can differ by one pixel while millimeter geometry remains exact. Rounded placements are checked for clipping and overlap.

The renderer creates a white full-resolution sheet and a proportional preview (1240 px wide by default). Each input photo must already match its preset raster dimensions; sheet placement draws it at native size with no photo resampling. Only the preview is scaled.

To generate sample output with synthetic illustrated portraits (no personal photos), run from PowerShell:

```powershell
.\scripts\run-a4-preview.ps1
```

The full sheet and preview are written to ignored `backend/output/a4-preview/`. Pass `-OutputDirectory` to choose another new directory; the script refuses to overwrite an existing output directory.

The preview is a geometry demonstration, not a print-ready sheet guarantee. This phase does not implement print APIs, printer settings, background removal, paper calibration, or jurisdiction-specific requirements.

### Detection contract and YuNet evaluation

The replaceable `FaceDetector` port returns explicit statuses, all detections, confidence, bounding boxes, and available landmarks. There is currently no concrete detector adapter. The crop calculator can be tested with synthetic detections and never depends on a CV library. Multiple faces require an explicit detection index; without a selection the crop result requests manual adjustment.

YuNet was selected for evaluation. OpenCV Java exposes `FaceDetectorYN`; the 2023 ONNX model uses a fixed input shape compatible with OpenCV 4.x; the OpenCV Zoo README describes roughly 10–300 px faces, five facial landmarks, and confidence output. The upstream model directory states MIT licensing. The candidate JVM distribution `org.openpnp:opencv:4.9.0-0` packages Java bindings and native binaries for multiple platforms, but its artifact download stalled at about 36 MB in this environment. It was not added. No model was downloaded or bundled. Therefore a concrete detector adapter, real-image confidence/detection checks, and CPU timing remain deferred until a reviewed, size-acceptable native distribution and model are available. There is no runtime download behavior.

Detection boxes/landmarks are approximate observations, not identity or compliance checks. The framing confidence threshold defaults to 0.75. Low confidence, no face, small face, multiple faces, insufficient resolution, boundary conditions, and invalid crop are explicit states; no-face and uncertain results can continue by manual crop.

### Local manual crop demo

The demo processes a local image without the frontend or network endpoint. Use a non-sensitive image and provide a crop in normalized source pixels:

```powershell
.\scripts\run-crop-demo.ps1 -InputImage .\portrait.png -OutputJpeg .\output\passport.jpg -X 300 -Y 200 -Width 700 -Height 900
```

It rejects overwriting the input, creates the output directory, validates crop bounds/resolution/aspect ratio, and refuses an existing output file. Output is local and ignored by Git. Default image limits are used.

## Prototype behavior

The Python prototype source was not available during repository inspection. No behavior, dependency, image, or output has been observed or preserved; the requirements above come from the written product specification.

## Limitations and next integration work

- No HTTP upload, response, cancellation, or frontend manual crop path exists.
- No concrete detector adapter or YuNet model is present; detection accuracy on approved portraits and CPU performance remain unverified.
- Initial face framing values require visual review on approved non-sensitive images and may need preset- or jurisdiction-specific profiles.
- Input byte and decoded-pixel limits do not yet impose an explicit decode timeout.
- Color profiles are not explicitly managed; normalization is RGB and JPEG output has no copied EXIF metadata.
- Native OpenCV behavior needs smoke testing on supported Windows/macOS/Linux runtime targets.
- This engine does not remove backgrounds, create A4 layouts, or print.
