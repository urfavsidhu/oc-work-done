# Known Issues and Limitations

## Passport Photo quality

- The new 48% face occupancy and 18% headroom framing values have deterministic geometry coverage but no approved portrait visual review. Full-body, edge-positioned, hair, and shoulder results still need non-sensitive portrait evaluation.
- No approved portrait fixture, current deployed output, or Render runtime logs were available. The reported outdoor-background artifact was not reproduced, so its production-specific cause is unknown.
- Local MODNet tests use generated synthetic content. They prove ONNX execution and alpha output, not segmentation quality on complex scenery, hair, similar foreground/background colors, or uneven light.
- Browser Playwright uses mocked API results. It does not prove a real image can complete face detection, MODNet, crop framing, or final job retrieval in the deployed service.
- Automatic straightening is not verified on real portraits. On the documented public-domain portrait, the YuNet eye-line estimate moved only from -2.88° to 1.10° after a generated 20° rotation, so a visibly rotated fixture was accepted as within tolerance. This blocks a claim that model-backed straightening is reliable. YuNet provides no per-landmark confidence and the current guard checks only eye-pair geometry.

## Runtime and deployment

- Local Windows synthetic MODNet timing was 843 ms for one inference; two compositing operations took 76 ms. A 19 MiB JVM-used heap sample excludes native allocations and is not peak memory.
- Linux inference timing, peak native memory, container cold start, and Render limits remain unmeasured.
- The smart-validation changes currently on local `main` are not pushed or deployed. The live site should not be expected to include them.
- Public cloud APIs retain the previously documented lack of authentication and user-level rate limiting. A single in-flight job guard is a capacity bound, not user authentication.

## Output and browser

- The browser keeps transparent output only in current page memory. Refreshing or resetting requires another processing job.
- Only the existing 35 × 45 mm preset is currently wired to the one-click background pipeline.
- Edge automation tested mocked upload, recolor, quantity, and responsive behavior. Live backend use, cloud consent dialog, actual downloads, print dialog cancellation, and physical printing remain unverified for this V3 work.
- A4 output depends on the user choosing A4 and actual size / 100% in the browser print dialog. No physical printer validation was performed.
