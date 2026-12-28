package com.ocworkdone.passport.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/** Options for a local or explicitly consented automatic passport-photo run. Nulls use defaults. */
public record AutoProcessRequest(
        @Min(1) @Max(25) Integer quantity,
        @Min(0) @Max(9) Integer selectedFaceIndex,
        @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Use a six-digit hex color such as #2563EB.") String backgroundColor,
        @Valid LayoutRequest layout,
        String presetId,
        CropMode mode,
        @Valid ManualCropRequest manualCrop) {
    public int effectiveQuantity() { return quantity == null ? 25 : quantity; }
    public String effectiveBackgroundColor() { return backgroundColor == null ? "#2563EB" : backgroundColor; }
    public String effectivePresetId() { return presetId == null ? "35x45mm" : presetId; }
    public CropMode effectiveMode() { return mode == null ? CropMode.AUTO : mode; }
}
