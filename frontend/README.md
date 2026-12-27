# OC Work Done Frontend

React 19, strict TypeScript, Vite, Tailwind CSS, React Router, ESLint, and Prettier provide the browser UI. Dashboard V2 presents the planned productivity catalog in a responsive monochrome layout. Catalog entries are not evidence of implemented tools.

## Dashboard

Routes live in `src/app/App.tsx`; shared navigation and status in `src/app/AppLayout.tsx`; dashboard data/filtering/tests in `src/features/dashboard/`. Passport Photo UI and workflow are under `src/features/passport-photo/`. The tool catalog is frontend presentation metadata; backend processing availability is separate.

## Passport Photo workflow

- Local mode processes on the local Java backend. A valid local upload starts the automatic flow.
- If the app is built with a remote HTTPS API URL, it shows cloud disclosure and holds the selected image in the browser. It does not send the image until the user explicitly consents. Consent is memory-only for the loaded page.
- The backend uses the default 35 × 45 mm, 300 DPI preset, local YuNet face detector, crop engine, MODNet background model, A4 layout, and A4 PDF. Both models must be present and valid. Model failures are explicit; no face or processing result is fabricated.
- Manual crop and multiple-face selection are available as review/fallback paths. Review framing and background edges; official authority compliance is not certified.
- The final A4 PNG/PDF can be downloaded. Print opens the browser dialog from PDF; use A4 actual size/100%.
- File limit is 20 MiB locally and 8 MiB in cloud mode.

## Privacy and deployment

Production requires `VITE_API_BASE_URL`; there is no localhost fallback. `https://<render-service>.onrender.com/api` is the expected cloud shape. Remote photo processing requires explicit consent and is not on-device processing. See [Deployment](../docs/DEPLOYMENT.md), [API Contracts](../docs/API_CONTRACTS.md), and [Privacy and Security](../docs/PRIVACY_AND_SECURITY.md). No live Vercel or Render service was configured or verified in this task.

## Commands

```powershell
npm.cmd ci
npm.cmd run typecheck
npm.cmd run lint
npm.cmd test
npm.cmd run build
```
