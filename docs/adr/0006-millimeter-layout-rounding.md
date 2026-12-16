# ADR 0006: Millimeter-Based Layout and Pixel Rounding

- **Status:** Accepted (proposed calculation policy; implementation pending)
- **Date:** 2026-12-16

## Context

Photo presets and A4 sheet geometry are physical dimensions, while raster output requires integer pixels. Independent conversion can accumulate placement error or change requested output dimensions.

## Alternatives considered

- Store all geometry in pixels and infer physical size later.
- Use binary floating-point conversions with implicit rounding.
- Keep canonical geometry in millimeters and convert with a documented decimal rounding rule at raster boundaries.

## Decision

Keep physical layout dimensions in millimeters. Proposed pixel conversion is `roundHalfUp(mm × DPI / 25.4)` using decimal/rational arithmetic. Compute layout placements in physical units and rasterize at the boundary. Output photo dimensions must equal the configured integer pixel dimensions exactly. The conversion rule and any adopted defaults must be covered by tests when implemented.

## Consequences

Physical layout remains understandable and configurable, and rounding behavior is reproducible. Rounding introduces sub-pixel physical error which must be documented. At 300 DPI, the proposed rule maps 35 × 45 mm to 413 × 531 pixels. Proposed A4/spacing/margin defaults are not validated implementation settings. Printing accuracy is out of scope.
