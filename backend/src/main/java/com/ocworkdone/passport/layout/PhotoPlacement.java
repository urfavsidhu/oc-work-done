package com.ocworkdone.passport.layout;

import java.math.BigDecimal;

/** Sheet coordinate and extent; pixel position is rounded from absolute millimeter positions. */
public record PhotoPlacement(int photoIndex, int row, int column,
                             BigDecimal xMillimeters, BigDecimal yMillimeters,
                             BigDecimal widthMillimeters, BigDecimal heightMillimeters,
                             int xPixels, int yPixels, int widthPixels, int heightPixels) { }
