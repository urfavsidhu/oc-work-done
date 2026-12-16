# Project Status

**Current phase:** Phase 2 — Full-Stack Foundation (complete and verified for the requested scope)

## Verified implementation

- Java 21 / Spring Boot 3.5.16 application exists under `backend/`, built through Maven Wrapper 3.3.4 with Maven 3.9.12.
- `GET /api/health` returns `{ "status": "ok" }`.
- `GET /api/tools` returns authoritative metadata for Passport Photo Maker with availability `COMING_SOON`.
- Shared JSON API errors, loopback binding (`127.0.0.1`), configurable port, and exact-origin development CORS are configured.
- React / strict TypeScript / Vite / Tailwind frontend exists under `frontend/` with typed UI registry, centralized API client, dashboard, status indicator, Passport Photo route, and not-found page.
- Frontend dependency versions are pinned in `package.json`; `package-lock.json` pins the full npm dependency tree.
- No image upload, crop, background removal, A4 composition, printing, database, or authentication feature is implemented.

## Verification results

- Backend: `mvnw.cmd --batch-mode clean verify` passed; Java 21 compilation completed and 5 JUnit tests passed.
- Frontend: ESLint, TypeScript check, Prettier check, and production Vite build passed.
- Live endpoints passed on configured development port `18081`; the listener was accessed through `127.0.0.1`.
- Frontend API smoke check passed for health, tool metadata, and allowed development origin.
- `netstat` confirmed the live listener used `127.0.0.1`; a separate Windows listener-inspection cmdlet was permission-denied.

## Remaining blockers and open decisions

- The Python prototype remains unavailable; no original behavior or dependencies have been inspected.
- Local browser request protections beyond loopback binding and dev CORS (including Host/Origin validation and a future upload CSRF/capability design) are not implemented.
- Image resource limits, detector/model selection and licenses, crop rules, photo presets, and final sheet defaults remain for later approved phases.

## Next recommended task

Define and implement the next explicitly approved Passport Photo phase. Start with image input validation and decoding requirements before crop processing. Wait for the next phase prompt; do not begin the crop engine as part of Phase 2.
