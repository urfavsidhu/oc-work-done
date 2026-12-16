# ADR 0001: Local-First Web Application

- **Status:** Accepted (design direction)
- **Date:** 2026-12-16

## Context

OC Work Done needs a responsive dashboard and interactive tools, while passport photos should remain on the user's machine. A Java backend is required for planned processing.

## Alternatives considered

- JavaFX desktop application.
- Browser-only/PWA application.
- Local web frontend paired with a loopback Java service.

## Decision

Use a React/TypeScript web frontend with a local Spring Boot backend bound to loopback. A PWA may improve frontend access but does not replace Java processing.

## Consequences

The UI can use browser technologies and responsive layouts. Local API security must address malicious websites, origin/host validation, and request forgery; localhost alone is insufficient. Backend startup and lifecycle become part of setup. No implementation exists yet.
