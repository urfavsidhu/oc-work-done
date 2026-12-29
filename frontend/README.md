# OC Work Done Frontend

React 19, strict TypeScript, Vite, Tailwind CSS, React Router, ESLint, and Prettier provide the browser UI. Dashboard V2 presents the planned productivity catalog in a responsive monochrome layout. Catalog entries are not evidence of implemented tools.

## Dashboard

Routes live in `src/app/App.tsx`; shared navigation and status in `src/app/AppLayout.tsx`; dashboard data/filtering/tests in `src/features/dashboard/`. Passport Photo UI and workflow are under `src/features/passport-photo/`. The tool catalog is frontend presentation metadata; backend processing availability is separate.

## Passport Photo workflow

- The primary flow has exactly three stages: Upload Photo, Processing, and Final Result. A valid local-mode file automatically starts processing after browser validation. In cloud mode, first use shows an informed consent dialog for remote photograph processing; consent is versioned and stored in localStorage, survives photo replacement/reload, and can be reviewed or revoked. Uploaded photographs are never stored in localStorage. Increment `REMOTE_PHOTO_CONSENT_POLICY_VERSION` after a material change to the processing purpose, destination, or handling terms.
- Photo size can be selected in the crop step. Quantity defaults to six and background color defaults to blue for the completed result. The Passport Photo page starts a shared health probe on entry. It reuses a healthy response for 60 seconds and retries startup failures at most three times, each bounded to 25 seconds, with 3- and 8-second backoff. The selected image remains in the browser while the server wakes and is preserved if connection fails.
- The Processing screen uses backend-reported stages and a single-flight guard. It does not simulate successful stages. Manual crop is an advanced recovery option.
- The backend uses the selected preset (35 × 45 mm by default), local YuNet face detector, crop engine, MODNet background model, A4 layout, and A4 PDF. Both models must be present and valid. Model failures are explicit; no face or processing result is fabricated. The UI polls real backend stage states.
- Manual crop and multiple-face selection are available as review/fallback paths. Review framing and background edges; official authority compliance is not certified.
- A4 rows use the same fixed left margin in the backend, PDF source, and frontend preview. Incomplete rows are never centered. Coordinates are tested for every quantity from 1 through 25.
- The final A4 PNG/PDF can be downloaded. Print opens the browser dialog from PDF; use A4 actual size/100%.
- File limit is 20 MiB locally and 8 MiB in cloud mode.

### Client-side result customization

The asynchronous backend job returns the crop, an initially composited photo, and a temporary transparent foreground produced by one MODNet inference. After completion, background color, quantity, and spacing updates are rendered from the foreground using Canvas; they do not post the original photo, call the background or layout endpoint, rerun YuNet, or rerun MODNet. The default count is 6, with a maximum capacity of 25. Browser-generated PNG exports carry the configured DPI, and the PDF is rebuilt from the same A4 canvas. These temporary image blobs live only in page memory and object URLs are revoked when replaced or cleared.

## Privacy and deployment

Production requires `VITE_API_BASE_URL`; there is no localhost fallback. The current value is `https://oc-work-done.onrender.com/api`. On 2026-12-28, read-only checks returned 200 for health, model-file availability, and the configured Vercel-origin CORS preflight. A generated non-person synthetic image received HTTP 202 from the job endpoint and real YuNet returned `NO_FACE_DETECTED`. This did not exercise MODNet or successful portrait framing. See [Deployment](../docs/DEPLOYMENT.md), [API Contracts](../docs/API_CONTRACTS.md), and [Privacy and Security](../docs/PRIVACY_AND_SECURITY.md).

## Commands

```powershell
npm.cmd ci
npm.cmd run typecheck
npm.cmd run lint
npm.cmd test
npm.cmd run test:e2e
npm.cmd run build
```
