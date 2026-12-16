# Known Issues and Limitations

Current Phase 2 foundation limitations:

- Passport Photo Maker is metadata and a UI placeholder with `COMING_SOON` status; image upload and all processing are absent.
- The Python prototype was not found in the workspace, so its behavior and dependencies are unknown.
- Loopback binding and exact-origin development CORS are in place, but Host/Origin validation and defenses against all DNS rebinding or malicious local web requests are not implemented. Do not add upload or state-changing endpoints until those controls are designed.
- Backend request and decoded-image limits have not been set because no image endpoint exists.
- Face detection, background model selection/license, crop rules, presets, and final A4 defaults remain open.
- The Maven build passed with a Mockito warning about dynamic agent loading on Java 21; it did not affect the tests.
