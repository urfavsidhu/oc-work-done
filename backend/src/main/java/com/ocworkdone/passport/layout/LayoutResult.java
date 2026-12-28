package com.ocworkdone.passport.layout;

import java.math.BigDecimal;
import java.util.List;

public record LayoutResult(LayoutConfig config, int photoCount, int maximumColumnCapacity,
                           int maximumRowCapacity, int maximumPhotoCapacity,
                           BigDecimal rowWidthMillimeters, BigDecimal usedHeightMillimeters,
                           BigDecimal remainingBottomMillimeters, List<PhotoPlacement> placements) {
    public LayoutResult { placements = List.copyOf(placements); }
    public BigDecimal remainingWidthMillimeters() {
        return config.paperSize().widthMillimeters()
                .subtract(config.minimumSideMarginMm())
                .subtract(rowWidthMillimeters());
    }
}
