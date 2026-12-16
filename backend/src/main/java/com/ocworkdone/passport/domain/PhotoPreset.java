package com.ocworkdone.passport.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Physical dimensions are authoritative; integer output dimensions use decimal HALF_UP rounding. */
public record PhotoPreset(String id, String displayName, BigDecimal widthMillimeters,
                          BigDecimal heightMillimeters, int dpi) {
    public PhotoPreset {
        if (id == null || id.isBlank() || displayName == null || displayName.isBlank()
                || widthMillimeters == null || heightMillimeters == null
                || widthMillimeters.signum() <= 0 || heightMillimeters.signum() <= 0 || dpi <= 0)
            throw new IllegalArgumentException("Preset fields must be valid and positive");
    }
    public int outputWidthPixels() { return pixels(widthMillimeters); }
    public int outputHeightPixels() { return pixels(heightMillimeters); }
    public double targetAspectRatio() { return widthMillimeters.divide(heightMillimeters, 12, RoundingMode.HALF_UP).doubleValue(); }
    private int pixels(BigDecimal mm) { return mm.multiply(BigDecimal.valueOf(dpi)).divide(BigDecimal.valueOf(25.4), 0, RoundingMode.HALF_UP).intValueExact(); }
    public static PhotoPreset defaultPassport() { return new PhotoPreset("35x45mm", "35 × 45 mm", new BigDecimal("35"), new BigDecimal("45"), 300); }
}
