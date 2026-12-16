# ADR 0005: No Database for the Initial Release

- **Status:** Accepted (initial scope)
- **Date:** 2026-12-16

## Context

The initial product can be designed around request-scoped local processing. Persistent storage would add complexity and create photo retention/privacy questions.

## Alternatives considered

- Add a relational or embedded database at the start.
- Persist photo jobs and results in a local database.
- Begin without a database and retain no user photos by default.

## Decision

Do not introduce a database for the initial release. Prefer bounded in-memory processing and avoid persistent photo storage unless a later requirement explicitly authorizes it.

## Consequences

There is no database setup or migration burden. Persistent history and saved projects are not implied. Any future persistence proposal must document consent, retention, deletion, security, and migration needs. No storage implementation exists.
