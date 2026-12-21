# Passport Photo Maker

The responsive frontend workspace integrates the existing Java crop and A4 layout APIs. Users can upload JPEG/PNG, adjust a fixed-ratio manual crop in oriented source-image pixels, review the rendered photo, configure an A4 sheet, and preview/download the generated PNG.

Face detection is connected but returns `MODEL_UNAVAILABLE` with the current backend configuration. Automatic crop therefore cannot complete; the interface leaves the manual path available and does not guess a face. Only the 35 × 45 mm, 300 DPI (413 × 531 px) preset is currently exposed. Local MODNet background replacement is available after the separately installed model is configured; inspect results because portrait edge quality has not been visually verified. Printing is not implemented. The backend tool registry correctly remains `COMING_SOON`.

- User-facing implementation and limitation guide: [Frontend README](../../../frontend/README.md).
- Product requirements: [Product Requirements](../../PRODUCT_REQUIREMENTS.md).
- Crop and layout behavior: [Image Processing](../../IMAGE_PROCESSING.md).
- Privacy: [Privacy and Security](../../PRIVACY_AND_SECURITY.md).
- REST contracts and coordinate units: [API Contracts](../../API_CONTRACTS.md).
