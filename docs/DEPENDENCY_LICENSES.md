# Dependency and Model License Notices

This inventory is a release-preparation summary, not a complete generated notice for every transitive artifact. Before public distribution, generate and review the full Maven and npm dependency/license inventories for the exact built versions and include required notices in the distribution.

## Runtime dependencies

- Java 25 runtime: the preview uses a separately installed runtime; no JDK/JRE is bundled.
- Spring Boot 3.5.16 and Spring Framework modules: Apache License 2.0. The executable JAR also includes transitive Spring and JSON dependencies whose exact licenses must be collected from the resolved Maven graph before release.
- ONNX Runtime Java 1.23.2 CPU: MIT License according to the ONNX Runtime project. Its Windows x64 native runtime is delivered through the Maven artifact; it is not an external service.

## Frontend build/runtime dependencies

- React 19.3.1, React DOM 19.3.1, and React Router 7.18.7: MIT.
- Vite 8.4.4, Tailwind CSS 4.3.5, TypeScript 5.9.3, ESLint 10.17.0, and Prettier 3.10.3: project package metadata declares MIT or MIT-compatible notices; verify exact package notices in `frontend/node_modules` / lockfile before release. Build-only dependencies are not needed by end users after packaging.
- The frontend has no separate production server dependency; compiled assets are served by Spring Boot.

## Optional model

- MODNet photographic portrait matting ONNX from `DavG25/modnet-pretrained-models`, revision `6563459`.
- Expected SHA-256: `07c308cf0fc7e6e8b2065a12ed7fc07e1de8febb7dc7839d7b7f15dd66584df9`.
- The model host and upstream MODNet declare Apache-2.0. Upstream training datasets may have separate terms; those terms are not relicensed by the code/model license. The model is not included in this preview and must not be redistributed by OC Work Done until provenance and redistribution rights receive review.

See `IMAGE_PROCESSING.md` for model source and technical details. Retain all upstream notices when redistributing any dependency or model in a future approved release.
