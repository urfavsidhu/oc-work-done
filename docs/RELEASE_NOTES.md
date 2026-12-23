# Release Notes

## Windows preview — 2026-12-23

This is a packaging preview, not Version 1.0.0. The Phase 8 release readiness checklist is still open, and the current environment could not run the required Java 25 backend verification.

### Included

- React production frontend and Spring Boot backend in one executable JAR when built with the release profile.
- Windows PowerShell launcher with Java version check, readiness polling, browser opening, duplicate-instance recognition, port-conflict reporting, and Ctrl+C shutdown.
- Local manual crop, optional locally installed background removal, A4 sheet rendering, and preview download.

### Limitations

- Automatic face detection and face-based automatic crop are unavailable.
- MODNet model is not included. Its redistribution and third-party dataset provenance need legal review.
- Browser end-to-end tests, approved portrait visual review, clean Java 25 package testing, and clean-machine installation/uninstallation were not completed.
- Java 25 must be installed separately. Only Windows x64 is considered; no macOS or Linux release is claimed.
- Printing is not implemented.
