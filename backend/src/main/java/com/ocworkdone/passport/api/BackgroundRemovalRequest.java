package com.ocworkdone.passport.api;

import jakarta.validation.constraints.Pattern;

public record BackgroundRemovalRequest(
        @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Use a six-digit hex color such as #2563EB.")
        String backgroundColor) {
    public String effectiveColor() { return backgroundColor == null ? "#2563EB" : backgroundColor; }
}
