# Module Development Guide

## Adding a tool (future workflow)

Only add a tool when it is explicitly requested and its phase is approved. Keep the tool self-contained and register it through the static module metadata contract; do not build a dynamic plugin loader.

1. Define the user problem, scope, privacy impact, and acceptance criteria.
2. Add a stable tool ID and descriptor: `id`, `displayName`, `description`, `category`, `route`, and `availability`.
3. Add backend capability and authoritative descriptor only when the backend can actually serve it. An unavailable or planned module must not be advertised as ready.
4. Add the typed frontend registry entry and route/component for the implemented tool. Type the association between known tool IDs and components so mismatches are compile-time visible where practical.
5. Keep UI, API adapter, orchestration, domain rules, and replaceable engines in their appropriate boundaries.
6. Add unit and integration tests for validation, behavior, errors, and privacy-sensitive paths. Document API changes.
7. Update status, handover, changelog, and relevant requirements; verify the approved phase and stop.

## Descriptor concept

```text
ToolDescriptor {
  id: stable unique string
  displayName: human-readable string
  description: concise user-facing string
  category: defined category identifier
  route: local frontend path
  availability: AVAILABLE | COMING_SOON | UNAVAILABLE
}
```

The exact Java and TypeScript types are not implemented. Prefer a controlled category set and validate uniqueness/routes at application startup. Backend metadata is authoritative for processing availability; frontend metadata binds supported IDs to UI components. Do not let arbitrary remote metadata cause code loading.

## Passport feature boundary

Passport Photo Maker is the only planned processing tool. Its API layer should parse and validate requests, then call application services. Processing engines should be injected behind small replaceable interfaces. A4 layout should remain independent and deterministic. See [Architecture](ARCHITECTURE.md) and [Image Processing](IMAGE_PROCESSING.md).
