# Adding a Tool to OC Work Done

This guide describes the dashboard-facing path. A catalog entry is discovery metadata only; it does not implement a service.

1. Define the user problem, scope, privacy constraints, input/output, errors, and acceptance tests.
2. Create an independent frontend feature module for the approved service. Keep API handling in the shared API boundary and service-specific state in that feature.
3. Implement the Java module under the feature-based `com.ocworkdone` namespace when processing is required. Keep business logic out of controllers and React components.
4. Add the real frontend route to the typed catalog and map the implemented tool ID to its React component in `toolUiRegistry.ts`; verify the route composition in `App.tsx`.
5. Register authoritative backend metadata only when its processing capability is actually usable. The backend's `GET /api/tools` response controls availability.
6. Add one typed catalog entry in `toolCatalog.ts` with stable ID, category, concise description, icon, keywords, status, feature flag, and order. Give it a route only after a real route is registered.
7. Add unit and integration coverage, update the relevant API/privacy/developer documentation, then run the affected backend and frontend checks.

The dashboard derives cards, featured cards, search, and category filtering from catalog data. New planned services do not need dashboard markup edits. New implemented services also need the existing typed UI route/component registration and backend metadata; a catalog card cannot activate a feature by itself.

Do not add dynamic module loading, a database, remote AI processing, or unrelated tools. Keep photos on the local Java API unless a separately approved architecture decision changes the privacy boundary. The current frontend API client only accepts loopback addresses; Vercel origin integration is not configured.
