# ADR 0004: Local ONNX Inference

- **Status:** Accepted (direction; model selection open)
- **Date:** 2026-12-16

## Context

Passport Photo Maker is intended to offer background removal while preserving photo privacy and offline runtime operation.

## Alternatives considered

- Remote AI/image processing API.
- Manual-only background editing.
- Local inference using ONNX Runtime Java and a license-compatible model.

## Decision

The intended AI path is local ONNX Runtime Java with locally installed, license-compatible model files. Do not send photos to remote AI services. The specific model, license review, platform support, distribution method, and resource requirements remain undecided.

## Consequences

Photos can remain on-device during inference and runtime can work offline after installation. Model size, native runtime compatibility, memory use, accuracy, and license obligations need evaluation. No model or inference code is included or selected.
