# Passport Photo Maker

Choose a JPEG or PNG and press **Generate passport photos** to start the one-click Java workflow: local YuNet detection, 35 × 45 mm crop, local MODNet blue-background composite, 25-photo A4 layout, and A4 PDF. The interface displays processing states reported by the backend. Manual crop and face selection stay available if automatic processing returns a safe-to-review failure.

Model files are not stored in Git. Local development installs them with the documented setup scripts; the Docker image downloads checksum-pinned models at build time by default. Image processing never downloads models. Missing models stop processing with an actionable error. The registry reports `AVAILABLE` only when both model files exist. Review framing and matte edges: no approved portrait was provided for visual validation, and the app does not certify passport authority compliance. Print opens the browser dialog from the generated PDF; choose A4 and 100% scale.

- User-facing implementation and limitation guide: [Frontend README](../../../frontend/README.md).
- Product requirements: [Product Requirements](../../PRODUCT_REQUIREMENTS.md).
- Crop and layout behavior: [Image Processing](../../IMAGE_PROCESSING.md).
- Privacy: [Privacy and Security](../../PRIVACY_AND_SECURITY.md).
- REST contracts and coordinate units: [API Contracts](../../API_CONTRACTS.md).
