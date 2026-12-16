# Image Processing Design and Prototype Notes

## Status

No image processing exists in this repository. No Python source or sample image was found during Phase 1 inspection. The prototype's behavior, dependencies, assumptions, outputs, and defects are therefore unobserved. Do not claim behavioral parity or treat undocumented behavior as a requirement.

If source is later supplied, preserve an untouched copy under `reference/` after checking for secrets, private images, generated environments, and large artifacts. Record observed behavior in a separate section from product requirements. Compare against synthetic or explicitly approved non-sensitive fixtures. Do not mechanically port Python functions or add Python as a runtime dependency.

## Planned processing pipeline

The eventual pipeline should validate input type and byte size before decoding; bound decoded dimensions and pixel count; apply EXIF orientation; detect faces with confidence/quality information; produce a crop suggestion or explicit uncertain result; allow manual crop adjustment; normalize to exact configured output dimensions; optionally remove/replace background using local inference; and pass prepared photos to the independent sheet layout engine. The pipeline must not silently accept invalid crops or distort the whole body into a portrait frame.

This is a design sequence, not implemented behavior. Selection of concrete face detector, model, licensing, and fallback handling remains for a later phase.

## Geometry and units

Store physical layout settings in millimeters and convert to integer pixels only at raster output. Proposed conversion policy: `pixels = roundHalfUp(mm × DPI / 25.4)`, computed with decimal/rational arithmetic rather than binary floating point. At 300 DPI, this yields 413 × 531 pixels for 35 × 45 mm. Record the chosen policy in implementation and tests; do not imply physical print accuracy from preview pixels alone.

For the proposed A4 portrait sheet (210 × 297 mm), 35 mm photo width × five columns plus four 3 mm gaps uses 187 mm. With 10 mm side margins, 190 mm is available, so the proposed row fits. Center each row using its actual occupied width. Proposed values (300 DPI, 3 mm horizontal/vertical spacing, 10 mm top and minimum bottom margins) need validation before becoming defaults.

## Resource and metadata handling

Treat file headers as untrusted; do not rely on filename or client MIME type. Set limits for encoded bytes, dimensions, decoded pixels, processing time, and output size before allocation. Strip or avoid propagating unnecessary EXIF and personal metadata in generated outputs. Do not log filenames, image metadata, payloads, or pixel data. Prefer bounded in-memory processing and deterministic cleanup if temporary files become necessary.

## Test data

Use synthetic generated portraits or explicitly approved non-sensitive examples. Keep expected geometry and outcome metadata separate from image content. Do not check private photographs into `test-fixtures/`.
