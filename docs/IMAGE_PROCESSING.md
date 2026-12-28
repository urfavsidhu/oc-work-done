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
- Every row uses one fixed left coordinate: `x = configuredLeftMargin + column × (photoWidth + horizontalGap)`. The incomplete final row starts at exactly the same coordinate as row one and leaves unused space on the right.
- Rows start at the top margin; y increments by photo height plus vertical gap. There is no added gap after the last row. Default five full rows use 237 mm; the remaining bottom space is 50 mm, above the 10 mm minimum.

The default full row is 187 mm wide (5 × 35 + 4 × 3), beginning at the fixed 5 mm left margin and leaving 18 mm at the right edge. Capacity still reserves at least 5 mm on both sides, so five photos fit. Configurations that do not fit and photo counts over capacity are rejected; photos are never shrunk to fit. The same computed placements are used by Java2D rendering and PDF generation.

Sheet canvas and every absolute x/y position are converted independently with decimal `HALF_UP`: `roundHalfUp(mm × DPI / 25.4)`. Width/height use the same conversion. Rounding absolute positions avoids accumulating a rounded gap step; pixel gaps can differ by one pixel while millimeter geometry remains exact. Rounded placements are checked for clipping and overlap.

The renderer creates a white full-resolution sheet and a proportional preview (1240 px wide by default). Each input photo must already match its preset raster dimensions; sheet placement draws it at native size with no photo resampling. Only the preview is scaled.

To generate sample output with synthetic illustrated portraits (no personal photos), run from PowerShell:

```powershell
.\scripts\run-a4-preview.ps1
```

The full sheet and preview are written to ignored `backend/output/a4-preview/`. Pass `-OutputDirectory` to choose another new directory; the script refuses to overwrite an existing output directory.

The preview is a geometry demonstration, not a print-ready sheet guarantee. This phase does not implement print APIs, printer settings, background removal, paper calibration, or jurisdiction-specific requirements.

## Local portrait background removal (Phase 7)

### Model evaluation and selection

MODNet photographic portrait matting was selected over U²-Net for this initial portrait-specific task. MODNet produces a soft alpha matte, which is more useful for hair and semi-transparent edge pixels than a foreground saliency mask. The official Open Model Zoo describes the MODNet portrait model as 6.46 million parameters / 31.16 GFLOPs and documents a 512 × 512 RGB input contract for the original model plus a float alpha matte output. The upstream MODNet repository states that its code, models, and demos are under Apache 2.0. U²-Net is a valid Java/ONNX option, but its commonly used general model is about 176 MB and has seven saliency outputs; the smaller U²-NetP is about 4.7 MB but is a generic salient-object model rather than a portrait matting model. The U²-Net author confirms that released weights follow the code license while noting that dataset licensing is outside the authors' control. The initial MODNet ONNX file is 25,888,640 bytes.

| Candidate | Runtime/model fit | Edge behavior | Size / packaging | Decision |
| --- | --- | --- | --- | --- |
| MODNet photographic portrait matting | ONNX Runtime Java CPU artifact supports Java 8+ and Windows x64; model returns a continuous alpha matte | Portrait matting architecture is the better fit for soft hair edges; local visual quality remains unverified | 25.9 MB pinned ONNX; one local file, native CPU runtime from Maven | Selected |
| U²-Net full | ONNX Runtime Java-compatible conversions exist; common graph emits seven saliency maps, requiring output selection and normalization | General salient-object segmentation, not a portrait alpha-matting objective | About 176 MB weights; heavier packaging and memory footprint | Not selected |
| U²-NetP | Same family and multi-output integration | Lightweight mask is less tailored to hair/partial transparency than MODNet matting | About 4.7 MB | Not selected |

No comparable CPU latency or peak-native-memory benchmark for U²-Net was run, so those figures are not inferred from unrelated devices. MODNet timing measured below is for this machine only. MODNet paper-reported GPU real-time results are not treated as CPU estimates.

### Pinned model artifact

- Model: MODNet photographic portrait matting ONNX, uploaded as `models/modnet_photographic_portrait_matting.onnx` in `DavG25/modnet-pretrained-models`, repository revision `6563459` (short commit shown by the model host).
- SHA-256: `07c308cf0fc7e6e8b2065a12ed7fc07e1de8febb7dc7839d7b7f15dd66584df9`.
- Observed size: 25,888,640 bytes (25.9 MB decimal listing).
- License: Apache-2.0 as declared by the model host and upstream MODNet. The repository upstream says its released models are covered by that license. MODNet was pretrained using third-party datasets; the dataset terms are not relicensed by the model authors, so downstream distribution should preserve attribution and recheck dataset/model provenance before product release.
- The exact file hash was checked after an explicit development download. `scripts/download-modnet.ps1` is the explicit, checksum-verifying setup action. Processing never downloads the model. The model is ignored by Git and is not bundled in this repository.

U²-Net's author describes released repository weights as Apache-2.0, with a note that dataset licenses are not controlled by the authors. Open Model Zoo and upstream references: [MODNet model card](https://github.com/openvinotoolkit/open_model_zoo/blob/master/models/public/modnet-photographic-portrait-matting/README.md), [MODNet license and repository](https://github.com/ZHKKKe/MODNet), [U²-Net weights license clarification](https://github.com/xuebinqin/U-2-Net/issues/208), [U²-Net model sizes](https://github.com/xuebinqin/U-2-Net/blob/master/README.md), and [ONNX Runtime Java support](https://onnxruntime.ai/docs/get-started/with-java.html).

### ONNX Runtime and tensor contract

The backend uses `com.microsoft.onnxruntime:onnxruntime:1.23.2` (CPU). This artifact packages native CPU support for Windows x64, Linux x64, and macOS x64. `OnnxBackgroundRemover` is the only ONNX-aware implementation of the `BackgroundRemover` port. It lazily opens one long-lived session from `OC_WORK_DONE_MODNET_PATH` or, when started from `backend/`, `models/modnet_photographic_portrait_matting.onnx`. Missing, corrupt, oversized, or metadata-incompatible models fail with `BACKGROUND_MODEL_UNAVAILABLE`; no runtime retrieval or fallback to remote inference exists. The shared inference permit allows one active inference at a time. The session is closed at application shutdown; per-call tensors and result values use try-with-resources.

The actual pinned graph reports dynamic NCHW shapes: input `input` = `[-1,3,-1,-1]`, output `output` = `[-1,1,-1,-1]`, both float32. The adapter checks this graph metadata. Input channels are RGB, normalized per value as `(channel - 127.5) / 127.5` into `[-1,1]`. The source ONNX inference implementation converts BGR image reads back to RGB and uses dimensions divisible by 32. The Java adapter preserves the crop aspect by fitting inside a 512-pixel reference bound, then centers that resized image in the smallest stride-32-aligned tensor (neutral normalized-zero padding). It records the resized raster and padding, removes padding from the output matte, and maps the soft matte back to the exact crop dimensions with bilinear resampling. This differs from the upstream example's independent axis rounding so the crop itself is not stretched.

The official Open Model Zoo conversion documentation describes a fixed 512 × 512 converted model whose input channels are BGR after its OpenVINO conversion step. That is a different converted artifact; the selected upstream ONNX file is RGB, as confirmed by its source ONNX inference implementation. The Java adapter follows the selected ONNX graph and must not copy the OpenVINO channel convention. References: [MODNet ONNX inference](https://github.com/ZHKKKe/MODNet/blob/master/onnx/inference_onnx.py), [Open Model Zoo metadata](https://github.com/openvinotoolkit/open_model_zoo/blob/master/models/public/modnet-photographic-portrait-matting/model.yml).

### Pipeline and composition

The current pipeline is **crop first, then matte the exact crop**. This fits the passport-frame subject and bounds inference size; it also avoids matting irrelevant source areas. That selection is based on module boundaries and bounded input size, not a measured before/after-crop quality comparison. There is no background-color decontamination or edge-guided refinement yet. The model's floating-point alpha is clamped to `[0,1]`, resampled through an 8-bit grayscale matte, and linearly composited over a solid color. There is no hard binary threshold. Output is PNG, exact input crop dimensions, and the default background is blue `#2563EB`. Users can select another solid color, compare both previews, and choose whether the result or original crop feeds the A4 layout.

### Actual verification and limits

- Pinned model checksum matched after downloading to a local ignored model directory.
- ONNX Runtime opened the graph and the adapter validated observed input/output names, rank, channels, float32 type, and dynamic spatial dimensions.
- The real-model test processed a generated geometric silhouette twice: 413 × 531 output dimensions were preserved; observed first inference was 746 ms and warm repeat was 271 ms on the available Windows development machine using Java 21 and ONNX Runtime 1.23.2 CPU. This is one synthetic input, not a representative portrait benchmark.
- The test's sampled JVM heap use was 44 MiB after inference. This does not include native ONNX Runtime allocations and is not a peak-memory measurement. CPU model, total process peak memory, and U²-Net latency were not measured.
- No approved non-sensitive real portrait set was available. Complex backgrounds, hair, shoulders, similar colors, uneven lighting, and visual quality therefore remain unverified. The interface warns users to inspect and accept/reject results; no professional-quality guarantee is made.
- Offline behavior is established by local ONNX Runtime inference and the absence of network calls in processing code. A clean offline reinstall still requires Maven dependencies and the separately installed local model file to already be present.

### Detection contract and YuNet evaluation

The replaceable `FaceDetector` port returns explicit statuses, all detections, confidence, bounding boxes, and available landmarks. `YuNetFaceDetector` now uses ONNX Runtime Java directly and decodes the pinned YuNet 2023mar tensor outputs, avoiding an additional OpenCV native dependency. The crop calculator remains pure Java and independent of the detector. Multiple faces require an explicit detection index; without a selection the crop result requests manual adjustment.

YuNet 2023mar is downloaded only by an explicit setup/build-time provisioning step from the pinned OpenCV Zoo revision `d4938dfc9d4ec5d098bfa33e98b3f3345a236586`; SHA-256 is `8f2383e4dd3cfbb4553ea8718107fc0423210dc964f9f4280604804ed2552fa4`. The model directory declares MIT. The Java adapter validates the model hash/metadata and uses ONNX Runtime's Linux/Windows CPU native runtime. A gated real-model test processes a synthetic blank image and confirms NO_FACE; this does not verify positive portrait detection or crop framing. No approved portrait fixture is available. Inference never downloads model files.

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
- YuNet is implemented, but positive detection, confidence and crop framing on approved portraits and Linux cloud CPU performance remain unverified.
- Initial face framing values require visual review on approved non-sensitive images and may need preset- or jurisdiction-specific profiles.
- Input byte and decoded-pixel limits do not yet impose an explicit decode timeout.
- Color profiles are not explicitly managed; normalization is RGB and JPEG output has no copied EXIF metadata.
- Native OpenCV behavior needs smoke testing on supported Windows/macOS/Linux runtime targets.
- This engine does not remove backgrounds, create A4 layouts, or print.
