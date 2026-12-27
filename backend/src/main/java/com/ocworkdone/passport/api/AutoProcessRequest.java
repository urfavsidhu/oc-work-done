package com.ocworkdone.passport.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/** Options for one local, automatic passport-photo run. Null layout values use the documented defaults. */
public record AutoProcessRequest(
        @Min(1) @Max(25) Integer quantity,
        @Min(0) @Max(9) Integer selectedFaceIndex,
        @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Use a six-digit hex color such as #2563EB.") String backgroundColor,
        @Valid LayoutRequest layout) {
    public int effectiveQuantity() { return quantity == null ? 25 : quantity; }
    public String effectiveBackgroundColor() { return backgroundColor == null ? "#2563EB" : backgroundColor; }
}
