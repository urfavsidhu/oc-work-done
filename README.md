# OC Work Done

**Everyday tasks. One click away.**

OC Work Done is planned as a local-first, responsive productivity toolbox. Its initial tool is Passport Photo Maker. The product is being designed as a modular monolith with a React and TypeScript interface and a Java 21 / Spring Boot local backend.

> **Phase 1 status:** This repository currently contains architecture and planning documentation only. No application, processing pipeline, API, or user interface has been implemented.

## Intended technology

- Backend: Java 21, Spring Boot, Maven Wrapper, Spring Web, Jakarta Bean Validation, JUnit 5, Java2D/ImageIO; OpenCV and ONNX Runtime are planned for local processing.
- Frontend: React, strict TypeScript, Vite, Tailwind CSS, React Router, ESLint, and Prettier.
- Runtime: the backend is intended to bind to loopback. Photos are intended to remain on the user's computer.

Exact dependency versions have not yet been selected. See [development setup](docs/DEVELOPMENT_SETUP.md) for the current status.

## Documentation

Start with [AGENTS.md](AGENTS.md), then read [project structure](docs/PROJECT_STRUCTURE.md), [architecture](docs/ARCHITECTURE.md), and [project status](docs/PROJECT_STATUS.md). The [roadmap](docs/ROADMAP.md) describes proposed phases. Requirements and design are not evidence that a feature exists.

## Future setup

Build and run instructions will be added when backend and frontend projects exist. See [development setup](docs/DEVELOPMENT_SETUP.md). There are no build or test commands to run yet.

## Privacy

Local processing is a product requirement, not a security guarantee established by this documentation. See [privacy and security](docs/PRIVACY_AND_SECURITY.md) for the design requirements and open questions.
