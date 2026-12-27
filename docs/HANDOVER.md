# Developer Handover

## Product purpose

OC Work Done is a local-first productivity toolbox. Passport Photo Maker is the first tool. The Spring Boot server binds to loopback; the app has no accounts, database, or cloud processing.

## Current implementation and release status

Phases 1–7 implementation is present. Phase 8 audit and Phase 9 release preparation are documented. A single-origin Spring Boot release profile and Windows launcher have been added, but the JAR was not built or tested because this environment has Java 8 on PATH instead of Java 25. **This is not a Version 1.0.0 release; release readiness is NOT READY.**

Upload automatically runs local YuNet detection, crop, MODNet background replacement, A4 layout, and PDF generation through `POST /api/v1/passport/auto-process`. Manual crop and face selection remain available when automation cannot safely continue. Both local model files must be installed. Portrait framing and background edge quality have not been visually checked using an approved real portrait; do not promise official photo compliance.

The latest UI redesign refreshed the presentation layer only. Shared visual tokens and semantic styles are in `frontend/src/styles.css`; the responsive app shell and dashboard markup are in `frontend/src/app/AppLayout.tsx` and `frontend/src/features/dashboard/DashboardPage.tsx`. Passport Photo workflow markup only received presentation class updates and a corrected footer sentence. The API client, feature state/hooks, event handlers, registry, and crop geometry were preserved.

Dashboard V2 and its mandatory correction are on branch `premium-dashboard-v2`, based on the clean `main` checkpoint. The correction removed legacy dark/blue CSS and the old sidebar rules, centered and compacted the hero, moved search/category filters directly below it, and made the catalog independent of backend availability. Passport Photo Maker is implemented in the frontend catalog with its real workspace route; backend processing availability is a separate field and the shared connection indicator reports outages. All planned entries have no route. API behavior and crop logic remain unchanged. See `FRONTEND_ARCHITECTURE.md`, `DESIGN_SYSTEM.md`, `TOOL_CATALOG.md`, and `ADDING_NEW_TOOLS.md` for the UI boundaries.

Vercel deployment remains unconfigured. The browser API client accepts loopback addresses only and the backend origin allowlist does not include a hosted Vercel origin. Do not claim hosted integration until this separately approved privacy/security architecture issue is addressed.

## Important decisions

- Modular monolith: Spring Boot orchestration/API, pure Java processing modules, React/TypeScript frontend.
- The `release` Spring profile serves the built Vite assets from the JAR and forwards `/passport-photo` to `index.html`. Development still uses separate frontend/backend processes.
- Windows preview uses loopback `127.0.0.1:8080`; this fixed port matches the production frontend API URL.
- Java runtime and MODNet model are not bundled. The model has a pinned checksum, but third-party dataset provenance and redistribution review remain open.
- No PWA was added; it cannot launch the local Java backend and is unnecessary for this launcher workflow.
- Print opens the browser print dialog from the generated PDF; it does not print silently. Use A4 at actual size / 100%.
- Gemini and other remote photo-analysis services are excluded by the local-only privacy requirement.

## Repository navigation

- `backend/src/main/java/com/ocworkdone/passport/`: Passport Photo API, application services, processing engines and background adapter.
- `backend/src/main/resources/application-release.yml`: production static resource and same-origin API settings.
- `frontend/src/features/passport-photo/`: upload, manual crop, background review and A4 workflow.
- `frontend/src/styles.css`: shared OC Work Done visual tokens and responsive component styling.
- `scripts/build-release.ps1`: builds frontend and runs backend Maven Wrapper verification.
- `scripts/package-windows.ps1`: assembles the Windows preview after a successful Java 25 build.
- `docs/TEST_REPORT.md`: phase evidence and release gates.
- `docs/INSTALLATION.md`, `docs/USER_GUIDE.md`, `docs/TROUBLESHOOTING.md`: preview user documentation.

## Build and run

Build and assemble with Java 25 and Node 24 or 26:

```powershell
powershell.exe -ExecutionPolicy Bypass -File .\scripts\package-windows.ps1
```

Run the assembled preview with `Start-OC-Work-Done.cmd`. Leave its console open and press Ctrl+C for shutdown. Details and limitations are in `docs/INSTALLATION.md`.

Development still uses the separate commands in `docs/DEVELOPMENT_SETUP.md`. The current environment has Java 8 on PATH and Maven Wrapper bootstrap failure, so Phase 9 Java build/packaging could not be verified here.

## Known issues and next task

- Real-portrait detection and visual crop quality have not been verified with approved test photos.
- No approved portrait set or browser E2E coverage verifies portrait quality or the complete workflow.
- Current backend code and runtime model checksum check have no clean Java 25 verification from the Phase 8 environment.
- Release profile, direct route refresh, launcher readiness/conflict/shutdown, offline behavior, and clean-machine install/uninstall remain untested.
- Dependency notices are not a complete transitive inventory; model redistribution review is open.

Next, run the Windows package build with Java 25, test the JAR and launcher in a clean Windows VM, and resolve all release blockers before assigning 1.0.0. Do not publish externally without explicit approval.
