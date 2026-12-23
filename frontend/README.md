# OC Work Done Frontend

React 19, strict TypeScript, Vite, Tailwind CSS, React Router, ESLint, and Prettier provide the responsive local application UI.

## Visual system

The dashboard and Passport Photo workspace share the dark navy/slate and blue OC Work Done palette. Reusable surface, field, button, status, navigation, and layout styles are centralized in `src/styles.css` as design tokens and semantic component classes. The shell adapts from a compact horizontal mobile navigation to a sticky desktop sidebar. Motion is restrained and reduced-motion preferences are respected.

The visual redesign changes presentation only. The typed tool registry, API client, Dashboard data loading, Passport Photo state/hooks, crop geometry and coordinate mapping remain the existing implementations. Crop editor visual changes are limited to styling; its image box remains sized by the same source aspect ratio and 650 px maximum width.

## Workspace flow

1. Choose or drop a JPEG/PNG (up to 20 MiB); the browser validates the oriented dimensions and shows the source preview.
2. Review a fixed-ratio 35 × 45 mm crop. Drag or resize it with pointer controls, or focus the crop and use arrow keys. Shift + arrow moves farther; plus/minus resizes. The browser submits integer coordinates in the EXIF-oriented source raster to the backend manual crop API.
3. Review the rendered 413 × 531 crop. Configure quantity, row width, gaps, and top margin, then request a real A4 render from the backend and preview/download its PNG.

Face detection is connected to the API. The current Java runtime has no detector model, so the interface reports `MODEL_UNAVAILABLE` and leaves manual cropping available. It does not guess a face. The tool registry therefore retains the backend's `COMING_SOON` availability. After creating a crop, users may run local MODNet background removal, choose a solid color, compare original/result, accept or restore the original, and send the selected crop to A4 layout. The background model must be explicitly installed as documented in [Image Processing](../docs/IMAGE_PROCESSING.md). Processing stays on the local backend; quality is photo-dependent and must be reviewed. Printing is not implemented.

The frontend API base is configured with `VITE_API_BASE_URL` (default `http://127.0.0.1:8080/api`). Requests are cancellable in the browser, stale responses are ignored, and temporary image object URLs are revoked when replaced or cleared. Aborting a fetch does not guarantee cancellation of synchronous work already running in the backend.

Face detection remains unavailable when no detector is configured. The interface reports the backend result and allows the existing manual crop workflow. Local MODNet background removal is optional and requires the separately installed model; this redesign does not add or complete Phase 7 processing.

## Commands

```powershell
npm.cmd ci
npm.cmd test
npm.cmd run lint
npm.cmd run typecheck
npm.cmd run format:check
npm.cmd run build
npm.cmd run smoke:api
```

`npm.cmd test` uses Node's built-in test runner (Node 24+) for deterministic crop-ratio, source-coordinate mapping, image-validation, and A4-capacity tests. Backend crop/layout and failure cases are covered by Spring MockMvc tests. Browser interaction across viewport sizes and visual portrait review still require a browser test setup and approved non-sensitive photos.

See [Development Setup](../docs/DEVELOPMENT_SETUP.md), [API Contracts](../docs/API_CONTRACTS.md), and [Privacy and Security](../docs/PRIVACY_AND_SECURITY.md).
