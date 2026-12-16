# Product Requirements

## Product purpose

OC Work Done is a local-first productivity toolbox for small, repetitive tasks. A central dashboard provides access to independent tools. The first planned tool is Passport Photo Maker. The product tagline is “Everyday tasks. One click away.”

This document describes intended requirements; it does not claim that they have been implemented. See [Project Status](PROJECT_STATUS.md) for what exists.

## Product constraints

- Build from scratch with Java 21 / Spring Boot and React / TypeScript.
- Use a modular monolith, organized by feature.
- Process sensitive photos locally by default. Do not send photos to external services.
- Do not add a database, authentication system, microservices, cloud storage, paid APIs, or unrequested productivity tools.
- Printing, printer integration, and automatic print dialogs are out of scope.
- Do not treat a PWA as a replacement for the local Java backend.

## Passport Photo Maker (planned)

The initial tool is intended to support JPEG and PNG portraits, EXIF orientation correction, automatic face detection, face-aware crop suggestions, long and full-body portraits, manual crop adjustment, configurable presets, and a default 35 × 45 mm photo size. It is also intended to provide local AI background removal, selectable background colors (default blue), an individual preview, and A4 sheet composition and preview.

The proposed default A4 sheet is portrait, 210 × 297 mm, with five photos per row for the default size, rows horizontally centered and placed near the top. Spacing, margins, resolution, and pixel rounding must be configurable or documented. Proposed starting values inherited from the project brief are 300 DPI, 3 mm spacing, 10 mm top margin, and 10 mm minimum bottom margin; these are not yet validated or implemented. See [Image Processing](IMAGE_PROCESSING.md).

The tool must warn on uncertain or invalid crops and must not stretch a full-body image to fill the frame. Output dimensions must match the configured pixel dimensions exactly.

## Quality and privacy requirements

- Validate media type, upload size, source dimensions, and decoded pixel count before expensive processing.
- Bound resource use and avoid persistent photo storage unless a later, explicit requirement authorizes it.
- Do not log image contents, raw payloads, or personal information.
- Bind the backend to loopback, restrict allowed web origins, and protect local API requests against cross-origin abuse. Localhost alone is not an adequate security boundary.
- Work offline after required dependencies, native runtime components, and model files have been installed.
- Keep processing logic testable independently of HTTP and UI layers.

## Acceptance approach

Feature acceptance criteria and tests must be written before feature implementation. Planned behavior must be labeled planned; an acceptance criterion is not evidence of completion. See [Testing Strategy](TESTING_STRATEGY.md).
