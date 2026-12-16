# Development Setup

## Current state

The repository is documentation-only. Java, Maven Wrapper, Node project manifests, dependencies, and launch scripts have not been established. There are currently no build or run commands. Do not infer successful setup from the planned stack.

## Intended prerequisites (to confirm during implementation setup)

- Java 21 LTS.
- Maven Wrapper, which will pin the Maven distribution for the backend.
- A supported Node.js LTS release and the package manager selected for the frontend.
- Git.

Exact versions and installation links should be recorded after compatibility is checked and project manifests are created. The browser app is intended to call a Java process running locally; a static/PWA frontend alone cannot perform the required Java processing.

## Future setup documentation checklist

Once implementation begins, document the exact verified commands for installing dependencies, running backend and frontend in development, building production artifacts, and running each test suite. Explain whether the frontend dev server proxies to the local backend and how that origin is protected. Runtime image processing must work without internet access after dependencies, native libraries, and model files are installed.

No dependency versions are selected in Phase 1. Choose compatible stable versions and pin them in build manifests before claiming reproducible setup.
