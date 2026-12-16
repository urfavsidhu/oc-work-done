package com.ocworkdone.passport.layout;

import java.math.BigDecimal;

/** Physical sheet dimensions. */
public record PaperSize(String id, String displayName, BigDecimal widthMillimeters, BigDecimal heightMillimeters) {
    public PaperSize {
        if (id == null || id.isBlank() || displayName == null || displayName.isBlank()
                || widthMillimeters == null || heightMillimeters == null
                || widthMillimeters.signum() <= 0 || heightMillimeters.signum() <= 0) {
            throw new IllegalArgumentException("Paper dimensions must be positive");
        }
    }
    public static PaperSize a4Portrait() { return new PaperSize("A4", "A4 portrait", new BigDecimal("210"), new BigDecimal("297")); }
}
