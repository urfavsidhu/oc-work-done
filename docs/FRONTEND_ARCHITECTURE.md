# Frontend Architecture

## Scope

The frontend is a React and TypeScript presentation layer for the Java modular monolith. The dashboard provides service discovery; each implemented workspace stays in its own feature folder. UI catalog metadata does not implement a tool or make a backend capability available.

## Current structure

- `frontend/src/app/App.tsx` owns route composition.
- `frontend/src/app/AppLayout.tsx` owns the shared navigation, backend status, page frame, and footer.
- `frontend/src/features/dashboard/` owns dashboard sections, typed catalog metadata, search, categories, and reusable cards.
- `frontend/src/features/dashboard/toolUiRegistry.ts` maps an implemented tool ID to its React component and route.
- `frontend/src/features/passport-photo/` owns the existing Passport Photo workflow and crop editor.
- `frontend/src/api/` owns API transport and DTO types. Its behavior is unchanged by the dashboard redesign.
- `frontend/src/styles.css` contains shared design tokens and responsive presentation styles.

## Catalog and backend metadata

The static typed catalog supplies descriptions, categories, icons, search keywords, featured placement, and planned service entries. Planned services have no route and use `coming-soon` status. The backend remains authoritative for metadata and availability of registered processing tools. Its descriptor overrides the matching frontend catalog entry after `GET /api/tools` succeeds.

The current Java API supports `AVAILABLE`, `COMING_SOON`, and `UNAVAILABLE`. The frontend presentation type also permits `beta` and `disabled` for future catalog use. Backend values map to `available`, `coming-soon`, and `disabled`; the redesign does not change the Java contract. If the API cannot be reached, catalog cards still render, but planned services remain non-interactive. The Passport Photo route remains the existing real workspace, whose current API availability is `COMING_SOON` while face detection is unavailable.

The dashboard only renders service metadata. It never loads code or creates a route from catalog text. Adding a frontend catalog card alone cannot enable processing.

## Navigation and privacy boundary

The shared header uses React Router for application routes and in-page anchors for dashboard sections. The local API client continues to reject non-loopback API base URLs. The project brief mentions Vercel hosting, but deployment configuration and backend origin policy were not changed: a hosted page is not currently authorized to call the local Java API. Do not describe the deployed combination as integrated or local until a separately approved deployment and origin design resolves this boundary.

No external font, analytics, image, or icon service is requested by the dashboard. The hero workflow graphic is local decorative SVG/HTML and does not represent a working processing pipeline.

## Tests

The Node test suite covers deterministic Passport Photo geometry and catalog uniqueness, search, combined category filtering, empty results, and backend metadata mapping. Browser-level route, keyboard, screen-reader, and responsive viewport tests are not currently configured.
