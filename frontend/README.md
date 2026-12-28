# OC Work Done Frontend

React 19, strict TypeScript, Vite, Tailwind CSS, React Router, ESLint, and Prettier provide the browser UI. Dashboard V2 presents the planned productivity catalog in a responsive monochrome layout. Catalog entries are not evidence of implemented tools.

## Dashboard

Routes live in `src/app/App.tsx`; shared navigation and status in `src/app/AppLayout.tsx`; dashboard data/filtering/tests in `src/features/dashboard/`. Passport Photo UI and workflow are under `src/features/passport-photo/`. The tool catalog is frontend presentation metadata; backend processing availability is separate.

## Passport Photo workflow

- The primary flow has exactly three stages: Upload Photo, Processing, and Final Result. A valid local-mode file automatically starts processing after browser validation. In remote mode, the selected image stays in the browser until the user consents for that photo; consent is revoked when selecting another image.
- Photo size, background color, and quantity are visible before upload. The frontend probes health with bounded retries/timeouts, shows an indeterminate connection state while waiting, and preserves the selected image for retry after a connection failure.
- The Processing screen uses backend-reported stages and a single-flight guard. It does not simulate successful stages. Manual crop is an advanced recovery option.
- The backend uses the selected preset (35 × 45 mm by default), local YuNet face detector, crop engine, MODNet background model, A4 layout, and A4 PDF. Both models must be present and valid. Model failures are explicit; no face or processing result is fabricated. The UI polls real backend stage states.
- Manual crop and multiple-face selection are available as review/fallback paths. Review framing and background edges; official authority compliance is not certified.
- A4 rows use the same fixed left margin in the backend, PDF source, and frontend preview. Incomplete rows are never centered. Coordinates are tested for every quantity from 1 through 25.
- The final A4 PNG/PDF can be downloaded. Print opens the browser dialog from PDF; use A4 actual size/100%.
- File limit is 20 MiB locally and 8 MiB in cloud mode.

## Privacy and deployment

Production requires `VITE_API_BASE_URL`; there is no localhost fallback. The current value is `https://oc-work-done.onrender.com/api`. A read-only production check on 2026-12-28 returned 200 for health, model availability, and the configured Vercel-origin CORS preflight. The public Vercel bundle at that time still contained the prior stepper and Generate button, so deploy the correction branch/main commit before expecting the new workflow to appear. See [Deployment](../docs/DEPLOYMENT.md), [API Contracts](../docs/API_CONTRACTS.md), and [Privacy and Security](../docs/PRIVACY_AND_SECURITY.md).

## Commands

```powershell
npm.cmd ci
npm.cmd run typecheck
npm.cmd run lint
npm.cmd test
npm.cmd run build
```
