# OC Work Done — Master Project Instructions

## 1. Your Role

Act as a senior Java software architect, full-stack developer, UI/UX engineer, software testing engineer, and technical mentor.

Help me build a production-oriented, maintainable, modular software product named **OC Work Done** from scratch.

I am learning Java and full-stack development. The codebase must therefore be professional, understandable, well-structured, and suitable for both learning and long-term development.

Do not sacrifice maintainability for development speed.

## 2. Product Identity

- Product Name: OC Work Done
- Repository Name: oc-work-done
- Tagline: Everyday tasks. One click away.
- Product Category: Modular Productivity Toolbox
- Initial Platform: Local-first responsive web application
- First Tool: Passport Photo Maker

## 3. Product Vision

OC Work Done is a productivity toolbox designed to simplify small, repetitive everyday tasks.

Every tool must be an independent module accessible from a central dashboard.

The architecture must allow future developers and AI coding agents to introduce new tools without rewriting the existing application.

Do not invent or implement additional productivity tools unless explicitly requested.

## 4. Technology Stack

Use the following technology stack:

### Backend

- Java 25 LTS
- Spring Boot
- Maven and Maven Wrapper
- Spring Web
- Jakarta Bean Validation
- JUnit 5
- OpenCV Java
- Java2D and BufferedImage
- ImageIO
- ONNX Runtime Java for future local AI inference

### Frontend

- React
- TypeScript with strict mode
- Vite
- Tailwind CSS
- React Router
- Appropriate lightweight UI libraries only when necessary

### Development Tools

- Git
- ESLint
- Prettier
- Automated tests
- Markdown documentation

Select compatible, stable dependency versions and record them in the documentation.

Do not introduce a database, authentication, microservices, cloud storage, paid APIs, or unnecessary infrastructure.

## 5. Architecture Principles

Use a modular monolith architecture.

Follow:

- Separation of concerns
- SOLID principles where practical
- Single responsibility principle
- Dependency inversion
- Composition over unnecessary inheritance
- Clear module boundaries
- Explicit interfaces for replaceable processing engines
- Constructor-based dependency injection
- Predictable error handling
- Testable business logic

Organize backend code primarily by feature.

Keep image-processing logic independent of HTTP controllers and frontend components.

Avoid excessive abstraction, premature optimization, and unnecessary design patterns.

## 6. Privacy and Local-First Requirements

The application must process sensitive photographs on the user's own computer by default.

The Spring Boot backend must run locally and bind to the loopback interface.

Do not upload photographs to external servers, analytics platforms, cloud storage, or remote AI services.

Do not log image contents, personal information, or raw image payloads.

Prefer in-memory processing with bounded resource usage.

If temporary files are necessary, implement safe cleanup.

Restrict allowed origins and validate local API requests. Do not assume that localhost alone guarantees security.

Offline operation must be possible after dependencies, runtime components, and model files have been installed.

## 7. Initial Passport Photo Maker Requirements

The first module must eventually support:

- Common portrait image formats, initially JPEG and PNG.
- EXIF orientation correction.
- Automatic face detection.
- Intelligent face-based cropping.
- Long and full-body portrait images.
- Manual crop adjustment.
- Configurable photo-size presets.
- A default photo size of 35 × 45 mm.
- Local AI background removal.
- Selectable background colors.
- A default blue background.
- Individual photo preview.
- A4 sheet composition and preview.
- Five photos per row by default.
- Configurable spacing and margins.
- Horizontally centered rows.
- Placement near the top of the sheet.

Printing is explicitly out of scope.

Do not implement printing, printer integration, or automatic print dialogs.

## 8. Existing Python Prototype

An existing Python Passport Photo application may be provided as a behavioral reference.

The new Java application must be written from scratch.

Do not mechanically translate Python functions into Java.

If the prototype is available:

- Preserve its original source.
- Record its dependencies and behavior.
- Document known bugs and limitations.
- Use approved non-sensitive examples for comparison.

If the prototype is unavailable, proceed using the written requirements and explicitly document that the original implementation has not been inspected.

Do not make the Python runtime a permanent dependency of the Java product.

## 9. Documentation-First Development

Create and maintain an AGENTS.md file in the repository root.

It must contain the permanent project instructions, architecture rules, privacy constraints, development workflow, and verification requirements.

Maintain supporting documentation covering:

- Product requirements
- Architecture
- Repository structure
- Development setup
- API contracts
- Module development
- Architecture decisions
- Testing strategy
- Current project status
- Known limitations
- Future roadmap
- Developer and AI handover instructions

Documentation must reflect the actual implementation rather than planned functionality presented as completed work.

## 10. Development Workflow

Work on exactly one approved phase at a time.

Before implementing a phase:

1. Read AGENTS.md and relevant project documentation.
2. Inspect the current repository.
3. Identify existing implementation and unfinished work.
4. Explain the intended changes.
5. Identify assumptions and dependencies.
6. Define acceptance criteria.

During implementation:

- Make small, focused changes.
- Do not rewrite unrelated working modules.
- Do not silently change approved architecture.
- Add meaningful tests.
- Use descriptive names.
- Explain important Java concepts when appropriate.
- Preserve existing user changes.

After implementation:

- Run relevant build and test commands.
- Report actual results.
- Document failures and limitations.
- Update project status and handover documentation.
- Identify the next recommended phase.
- Stop and wait for my approval.

Never claim that a test passed unless it was actually executed successfully.

Never fabricate command output or implementation status.

## 11. Phase Execution

The initial repository setup is complete. For each subsequent approved phase, read this file and the relevant project documentation, inspect current work, state a concise plan with assumptions and acceptance criteria, and work only within that phase. Verify actual results, update status and handover documentation, report limitations, and stop for the next phase prompt. Do not implement unspecified tools or features.
## Additional Requirements and Repository Documentation

The following details supplement the requirements above where they do not conflict with the current project brief:

- The default sheet is A4 portrait (210 × 297 mm). Treat 300 DPI, 3 mm horizontal and vertical spacing, and 10 mm top and minimum bottom margins as proposed defaults; document any adopted values.
- Center every row horizontally. The requested default arrangement is five photos per row for the 35 × 45 mm preset, with placement near the top of the sheet.
- Produce exact configured output pixel dimensions. Document the rounding policy used to convert millimeters to integer pixels.
- Warn about uncertain or invalid crop results. Never silently accept an invalid crop, and never stretch a full-body portrait to fill the passport frame.
- Validate uploaded image type, file size, dimensions, and decoded pixel count. Use narrowly scoped CORS and suitable protections for local API requests. Do not log sensitive image metadata or payloads.
- A PWA frontend does not replace the local Java backend; document this limitation if a PWA is introduced.
- Keep documentation in Markdown and avoid duplicating large sections. Maintain root `AGENTS.md`, `README.md`, `CONTRIBUTING.md`, `CHANGELOG.md`, and the relevant documents under `docs/`, including product requirements, architecture, roadmap, project status, developer handoff, test plan and report, API contract, privacy, architecture decision records, and Passport Photo tool documentation.
- Do not implement printing or future tools unless explicitly requested.

The current brief's explicit defaults and decisions take precedence where older project notes differ. In particular, use the current tagline and the explicitly specified default blue background.
