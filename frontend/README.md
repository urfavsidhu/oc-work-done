# OC Work Done Frontend

React 19, TypeScript strict mode, Vite, Tailwind CSS, React Router, ESLint, and Prettier provide the browser UI. Dashboard V2 presents the planned productivity catalog in a responsive monochrome layout. A card in the catalog is not evidence that a service has been implemented.

## Dashboard and service catalog

The shared responsive header, backend connection indicator, and footer live in `src/app/AppLayout.tsx`. Routes are composed in `src/app/App.tsx`. Dashboard components, catalog metadata, filtering, and tests live in `src/features/dashboard/`. The Passport Photo workspace remains under `src/features/passport-photo/` and keeps its existing API client, workflow state, and crop coordinate calculations.

The typed catalog includes 37 services and renders immediately without waiting for the backend. It starts with the 12 services in the approved order. Planned services have no route and display a neutral Coming Soon state. Passport Photo Maker is marked implemented, remains Available in the catalog, and opens its existing workspace even when the backend is offline. Backend processing availability is tracked separately; the Java API currently reports `COMING_SOON` because automatic face detection is unavailable. Manual crop, optional local background model, and A4 preview remain available as described below.

Search instantly checks tool name, description, category, and keywords. Search and the five category filters are combined. A clear action and empty-results state are provided. Feature cards, how-it-works steps, benefit copy, and the local SVG hero illustration do not claim future processing features are working. Backend errors do not create a blocking dashboard banner; connectivity stays in the compact header indicator and processing errors stay inside the relevant workspace.

## Passport Photo workflow

1. Choose or drop a JPEG/PNG (up to 20 MiB); the browser validates oriented dimensions and shows the source preview.
2. Review a fixed-ratio 35 × 45 mm crop. Drag or resize it with pointer controls, or use the existing keyboard crop controls. The browser submits integer coordinates in the EXIF-oriented source raster.
3. Review the rendered crop. Configure quantity, row width, gaps, and top margin, then request a real A4 render and preview/download its PNG.
4. Optionally run local MODNet background removal after the model has been explicitly installed. Review, accept, reject, or restore the result before A4 layout.

Automatic face detection remains unavailable and does not guess a face. Background-removal quality must be reviewed. Printing is not implemented.

## Privacy and hosting

When run locally, photo processing uses the local Java backend. The frontend API client rejects API base URLs outside loopback addresses. The brief mentions Vercel hosting, but no Vercel configuration or hosted-origin authorization was added; a Vercel page cannot currently call this backend under its configured origin restrictions. Do not advertise the hosted frontend/backend combination as integrated.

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

Tests cover deterministic crop geometry, source-coordinate mapping, image validation, A4 capacity, catalog filtering, and metadata merging. Browser end-to-end interaction and viewport rendering are not currently automated.

See [Frontend Architecture](../docs/FRONTEND_ARCHITECTURE.md), [Design System](../docs/DESIGN_SYSTEM.md), [Tool Catalog](../docs/TOOL_CATALOG.md), and [Adding New Tools](../docs/ADDING_NEW_TOOLS.md).
