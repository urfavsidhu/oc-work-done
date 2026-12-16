# Project Structure

## Intended repository map

```text
oc-work-done/
├── AGENTS.md                         # permanent project instructions
├── README.md                         # product entry point and current status
├── CHANGELOG.md
├── CONTRIBUTING.md
├── .gitignore
├── .editorconfig
├── backend/                          # Java / Spring Boot application
├── frontend/                         # React / TypeScript application
├── docs/                             # product, architecture, operations, ADRs
│   ├── adr/
│   └── tools/passport/              # Passport Photo Maker documentation
├── reference/                        # preserved prototype/source materials
├── test-fixtures/                    # synthetic/approved non-sensitive data
└── scripts/                          # small local development utilities
```

This Phase 1 repository contains documentation and directory explanations only. It has no Maven project, frontend package, Java source, or application scripts. Do not add empty implementation classes just to make this diagram concrete.

## Backend growth

When approved, put the Maven project under `backend/`. Use `com.ocworkdone` and organize code by feature. Within a feature, separate API adapters, application orchestration, domain rules, and replaceable processing adapters as justified. Keep shared code small and genuinely shared.

## Frontend growth

When approved, put the Vite project under `frontend/`. Organize UI by feature, keep the shared shell and API client separate, and type the registry and API payloads. Avoid creating components or routes for unspecified future tools.

## Data and reference policy

`reference/` is for reviewed source material, not runtime dependencies. `test-fixtures/` must contain only synthetic or explicitly approved non-sensitive examples. Do not put private photographs, credentials, virtual environments, generated outputs, or unapproved large AI models in this repository. `.gitignore` is a safeguard, not a substitute for checking staged files.
