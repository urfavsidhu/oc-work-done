package com.ocworkdone.passport.layout;

import com.ocworkdone.passport.domain.PhotoPreset;
import java.math.BigDecimal;

/** All geometry values are physical millimeters; DPI is shared with the photo preset. */
public record LayoutConfig(PaperSize paperSize, PhotoPreset photoPreset, int dpi, int photosPerRow,
                           BigDecimal horizontalSpacingMm, BigDecimal verticalSpacingMm,
                           BigDecimal topMarginMm, BigDecimal minimumBottomMarginMm,
                           BigDecimal minimumSideMarginMm) {
    public LayoutConfig {
        if (paperSize == null || photoPreset == null || dpi < 1 || photosPerRow < 1
                || horizontalSpacingMm == null || verticalSpacingMm == null || topMarginMm == null
                || minimumBottomMarginMm == null || minimumSideMarginMm == null) {
            throw new LayoutValidationException("INVALID_CONFIGURATION", "Layout settings are required");
        }
        if (photoPreset.dpi() != dpi) throw new LayoutValidationException("DPI_MISMATCH", "Layout DPI must match the photo preset DPI");
        if (horizontalSpacingMm.signum() < 0 || verticalSpacingMm.signum() < 0 || topMarginMm.signum() < 0
                || minimumBottomMarginMm.signum() < 0 || minimumSideMarginMm.signum() < 0) {
            throw new LayoutValidationException("NEGATIVE_SPACING_OR_MARGIN", "Spacing and margins cannot be negative");
        }
    }
    public static LayoutConfig defaults() {
        return new LayoutConfig(PaperSize.a4Portrait(), PhotoPreset.defaultPassport(), 300, 5,
                new BigDecimal("3"), new BigDecimal("3"), new BigDecimal("10"),
                new BigDecimal("10"), new BigDecimal("5"));
    }
}
