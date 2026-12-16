package com.ocworkdone.passport.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;

/** Nullable fields use the documented Phase 4 defaults. */
public record LayoutRequest(
        @DecimalMin("1") @DecimalMax("5000") BigDecimal paperWidthMm,
        @DecimalMin("1") @DecimalMax("5000") BigDecimal paperHeightMm,
        @DecimalMin("1") @DecimalMax("500") BigDecimal photoWidthMm,
        @DecimalMin("1") @DecimalMax("500") BigDecimal photoHeightMm,
        @Min(1) @Max(600) Integer dpi,
        @Min(1) @Max(25) Integer photosPerRow,
        @DecimalMin("0") @DecimalMax("500") BigDecimal horizontalSpacingMm,
        @DecimalMin("0") @DecimalMax("500") BigDecimal verticalSpacingMm,
        @DecimalMin("0") @DecimalMax("5000") BigDecimal topMarginMm,
        @DecimalMin("0") @DecimalMax("5000") BigDecimal minimumBottomMarginMm,
        @DecimalMin("0") @DecimalMax("2500") BigDecimal minimumSideMarginMm) { }
