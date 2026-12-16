# Known Issues and Limitations

Current Phase 4 A4 layout engine limitations:

- Passport Photo Maker remains `COMING_SOON`: backend crop/layout libraries exist, but image upload and the user-facing workflow are absent.
- The Python prototype was not found in the workspace, so its behavior and dependencies are unknown.
- Loopback binding and exact-origin development CORS are in place, but Host/Origin validation and defenses against all DNS rebinding or malicious local web requests are not implemented. Do not add upload or state-changing endpoints until those controls are designed.
- Decoder byte/dimension/pixel limits are implemented, but HTTP request limits are absent because no image endpoint exists.
- No concrete face detector or model is included. YuNet/OpenCV Java was evaluated; the multi-platform native package download stalled at about 36 MB and was removed. Background removal, model packaging/licensing, and jurisdiction-specific framing remain open.
- Crop rules and presets are implemented as an initial engine foundation; they need approved visual evaluation and may require jurisdiction-specific values. A4 layout uses documented initial defaults but is not a print workflow.
- The Maven build passed with a Mockito warning about dynamic agent loading on Java 21; it did not affect the tests.
