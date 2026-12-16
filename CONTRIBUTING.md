# Contributing

Read [AGENTS.md](AGENTS.md) before making changes. Work on one explicitly approved phase at a time, inspect the existing repository, explain intended changes and acceptance criteria, preserve unrelated work, and stop at the phase boundary.

## Documentation changes

- Keep statements aligned with the actual repository state. Mark planned behavior and proposed contracts as planned or proposed.
- Record material architectural choices in `docs/adr/` using the ADR template in [Architecture](docs/ARCHITECTURE.md).
- Update project status and handover notes when phase work changes what exists or what should happen next.
- Do not add user photographs, secrets, virtual environments, generated build output, or unapproved model files.

## Code changes (when implementation begins)

Follow the feature boundaries and conventions in [Module Development Guide](docs/MODULE_DEVELOPMENT_GUIDE.md). Add focused tests for changed behavior and run the relevant build and test commands. Report commands and actual outcomes; never report an unexecuted check as passing.

## Current repository

Phase 1 establishes documentation only. Backend, frontend, scripts, and fixtures have no application code. Build and test commands are therefore not yet available.
