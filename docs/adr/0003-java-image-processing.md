# ADR 0003: Java-Based Image Processing

- **Status:** Accepted (design direction)
- **Date:** 2026-12-16

## Context

The product stack is Java-first, and image processing must run locally with bounded resource use. A Python prototype may be a behavioral reference but should not define the Java design mechanically.

## Alternatives considered

- Make Python a permanent runtime dependency.
- Send images to remote processing services.
- Implement core orchestration and image handling in Java using Java2D/ImageIO, with OpenCV behind replaceable boundaries where needed.

## Decision

Build the product implementation in Java. Use Java2D/BufferedImage and ImageIO for appropriate raster work, with OpenCV Java for selected capabilities when justified. Keep core processing independent of Spring and isolate replaceable engines. Preserve a supplied Python prototype as reference material only.

## Consequences

The Java application has a single primary runtime and can process locally. Native OpenCV packaging and image-decoder limits require careful setup and testing. Prototype parity must be judged against documented requirements and observed behavior, not a literal translation. No processing is implemented yet.
