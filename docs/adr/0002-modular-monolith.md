# ADR 0002: Modular Monolith

- **Status:** Accepted (design direction)
- **Date:** 2026-12-16

## Context

The product begins with one tool and should allow independently organized tools without unnecessary operational complexity.

## Alternatives considered

- A single unstructured application package.
- Modular monolith with explicit feature boundaries.
- Microservices with independent deployment and network contracts.

## Decision

Use a modular monolith and organize backend code primarily by feature under `com.ocworkdone`. Separate API adapters, orchestration, domain logic, and processing adapters where useful. Keep a lightweight static tool registry; do not dynamically load plugins.

## Consequences

One application is simpler to build, run, and understand. Module boundaries need discipline and tests because modules share a process. Microservice deployment and plugin discovery are not introduced. This is an architecture decision, not an existing code structure.
