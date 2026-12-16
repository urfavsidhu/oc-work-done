# Test and Verification Report

## Phase 1 — Architecture and Documentation

- **Status:** Documentation phase complete; application verification not applicable.
- **Automated tests:** Not run. No build manifests, source code, test framework setup, or test fixtures exist.
- **Builds:** Not run for the same reason.
- **Repository inspection:** Confirmed the workspace initially contained only `.git` and `AGENTS.md`; no application files or Python prototype were found.
- **Documentation review:** Confirmed the requested architecture, module contract, six ADRs, privacy guidance, Python-reference limitation, status, and handover documents exist. This is a file-presence review, not an automated link or Markdown lint check.

For Phase 1, no application test or build was run. Future implementation phases should append or replace this report with exact commands, outcomes, and unresolved failures.

## Phase 2 — Full-Stack Foundation

- **Backend compilation and package:** Passed with Java 21.0.12.1 using `backend\mvnw.cmd --batch-mode clean verify` (Maven 3.9.12, Spring Boot 3.5.16).
- **Backend tests:** Passed: 5 tests, 0 failures, 0 errors, 0 skipped. Covered health, tool metadata/availability, standardized unknown-route and unsupported-method errors, and dev CORS allow/deny behavior.
- **Live health endpoint:** Passed on configured port `18081`: `GET http://127.0.0.1:18081/api/health` returned status `ok`.
- **Live tools endpoint:** Passed on port `18081`; Passport Photo Maker metadata returned with `COMING_SOON` availability.
- **Frontend lint:** Passed: `npm.cmd run lint`.
- **Frontend type check:** Passed: `npm.cmd run typecheck`.
- **Frontend format check:** Passed: `npm.cmd run format:check`.
- **Frontend production build:** Passed: `npm.cmd run build` (Vite 8.4.4).
- **Frontend/backend API smoke:** Passed: `npm.cmd run smoke:api` with API base `http://127.0.0.1:18081/api`; health, tools, and the allowed origin were verified.
- **Lockfile install:** Passed: `npm.cmd ci --no-audit --no-fund` installed 139 locked packages.
- **Loopback binding:** `netstat` confirmed `127.0.0.1:18081` was the listening address. `Get-NetTCPConnection` was permission-denied by Windows policy.
- **Environment:** `npm.cmd` was used because PowerShell blocked `npm.ps1`. Registry downloads required elevated network access.
- **Warnings:** Mockito reported dynamic Java-agent loading during tests. Tests still passed.

No crop engine or image-processing service was built or tested.
