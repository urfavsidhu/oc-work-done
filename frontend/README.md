# OC Work Done Frontend

React 19, strict TypeScript, Vite, Tailwind CSS, React Router, ESLint, and Prettier provide the browser UI. Dashboard V2 presents the planned productivity catalog in a responsive monochrome layout. Catalog entries are not evidence of implemented tools.

## Dashboard

Routes live in `src/app/App.tsx`; shared navigation and status in `src/app/AppLayout.tsx`; dashboard data/filtering/tests in `src/features/dashboard/`. Passport Photo UI and workflow are under `src/features/passport-photo/`. The tool catalog is frontend presentation metadata; backend processing availability is separate.

## Passport Photo workflow

- Local mode processes on the local Java backend. Selecting a file validates and previews it; the user starts the automatic flow with the primary generate action.
- If the app is built with a remote HTTPS API URL, it shows cloud disclosure and holds the selected image in the browser. It does not send the image until the user explicitly consents. Consent is memory-only for the loaded page.
- The backend uses the selected preset (35 × 45 mm by default), local YuNet face detector, crop engine, MODNet background model, A4 layout, and A4 PDF. Both models must be present and valid. Model failures are explicit; no face or processing result is fabricated. The UI polls real backend stage states.
- Manual crop and multiple-face selection are available as review/fallback paths. Review framing and background edges; official authority compliance is not certified.
- The final A4 PNG/PDF can be downloaded. Print opens the browser dialog from PDF; use A4 actual size/100%.
- File limit is 20 MiB locally and 8 MiB in cloud mode.

## Privacy and deployment

Production requires `VITE_API_BASE_URL`; there is no localhost fallback. The currently identified backend is `https://oc-work-done.onrender.com/api`. Remote photo processing requires explicit consent and is not on-device processing. See [Deployment](../docs/DEPLOYMENT.md), [API Contracts](../docs/API_CONTRACTS.md), and [Privacy and Security](../docs/PRIVACY_AND_SECURITY.md). A read-only production registry request on 2026-12-28 returned `COMING_SOON`; this feature branch has not been deployed.

## Commands

```powershell
npm.cmd ci
npm.cmd run typecheck
npm.cmd run lint
npm.cmd test
npm.cmd run build
```
