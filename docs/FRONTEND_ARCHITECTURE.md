# Frontend Architecture

## Scope

The frontend is a React and TypeScript presentation layer for the Java modular monolith. The dashboard provides service discovery; each implemented workspace stays in its own feature folder. UI catalog metadata does not implement a tool or make a backend capability available.

## Current structure

- `frontend/src/app/App.tsx` owns route composition.
- `frontend/src/app/AppLayout.tsx` owns the shared navigation, backend status, page frame, and footer.
- `frontend/src/features/dashboard/` owns dashboard sections, typed catalog metadata, search, categories, and reusable cards.
- `frontend/src/features/dashboard/toolUiRegistry.ts` maps an implemented tool ID to its React component. The typed catalog owns the frontend route for an implemented service.
- `frontend/src/features/passport-photo/` owns the existing Passport Photo workflow and crop editor.
- `frontend/src/api/` owns API transport and DTO types. Its behavior is unchanged by the dashboard redesign.
- `frontend/src/styles.css` contains shared design tokens and responsive presentation styles.

## Catalog and backend metadata

The static typed catalog supplies descriptions, categories, icons, search keywords, featured placement, sort order, implementation status, and planned service entries. Planned services have no route and use `coming-soon` status. The dashboard renders this catalog synchronously and does not depend on `GET /api/tools` succeeding. A successful API response may enrich tool descriptions and backend processing availability, but does not change whether the frontend service is implemented or whether its cards render.

The current Java API supports `AVAILABLE`, `COMING_SOON`, and `UNAVAILABLE`. The frontend catalog independently supports `available`, `coming-soon`, `beta`, and `disabled`. Backend values map to a separate `backendAvailability` field; they never replace the catalog implementation status. Passport Photo Maker is implemented and keeps its route and Available card. The API currently reports `COMING_SOON` for its processing capability because automatic face detection is unavailable. If the backend is offline, the local catalog and filtering still work; the shared connection indicator shows the connectivity state and the existing workspace reports request errors.

The dashboard only renders service metadata. It never loads code or creates a route from catalog text. Adding a frontend catalog card alone cannot enable processing. `App.tsx` composes the route from the implemented catalog entry and the typed UI component registry.

The catalog order is static and search/category results preserve `sortOrder`. The hero is presentation-only and has no illustration or false processing animation. Connectivity failures do not render a dashboard alert; the compact shared status indicator reports backend state while the Passport workspace reports its own request errors.

## Navigation and privacy boundary

The shared header uses React Router for application routes and in-page anchors for dashboard sections. The local API client continues to reject non-loopback API base URLs. The project brief mentions Vercel hosting, but deployment configuration and backend origin policy were not changed: a hosted page is not currently authorized to call the local Java API. Do not describe the deployed combination as integrated or local until a separately approved deployment and origin design resolves this boundary.

No external font, analytics, image, or icon service is requested by the dashboard. The compact hero is text-only and does not represent a working processing pipeline.

## Tests

The Node test suite covers deterministic Passport Photo geometry and catalog uniqueness, search, combined category filtering, empty results, and backend metadata mapping. Browser-level route, keyboard, screen-reader, and responsive viewport tests are not currently configured.
