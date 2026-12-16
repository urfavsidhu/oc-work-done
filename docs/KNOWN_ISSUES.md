# Known Issues and Limitations

Current state after Phase 5:

- The Passport Photo Maker UI remains `COMING_SOON`; the REST processing APIs exist, but no upload, crop-review, or sheet workflow is available in the frontend.
- No concrete face detector or model is packaged. `/detect` and automatic `/crop` return `503 MODEL_UNAVAILABLE`. Manual crop and layout work independently.
- The Python prototype and approved portrait fixtures were not found in the workspace. Prototype behavior and visual passport-photo quality are therefore unverified.
- Loopback Host/Origin checks and restricted CORS are implemented. These do not replace authentication or a per-session request capability; resistance to every DNS-rebinding and local-web threat is not claimed.
- Multipart behavior is covered with MockMvc. Real embedded-container checks for temporary-file cleanup and request-size enforcement remain outstanding.
- Background removal, printing, authentication, persistence, async jobs, and cancellation are outside the implemented scope.
- In this Windows environment, Maven Wrapper bootstrap failed before launching Maven with a PowerShell null-array error. Installed Maven 3.9.12 with Java 21 completed `verify`. Accessing the dependency cache/build under the restricted runner required elevated execution.
- Mockito emits a non-fatal dynamic-agent warning on Java 21 during tests.
