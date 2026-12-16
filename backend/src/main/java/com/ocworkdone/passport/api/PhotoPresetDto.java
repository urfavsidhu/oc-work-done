package com.ocworkdone.passport.api;

import java.math.BigDecimal;

public record PhotoPresetDto(String id, String displayName, BigDecimal widthMillimeters,
                             BigDecimal heightMillimeters, int dpi, int outputWidthPixels,
                             int outputHeightPixels, double aspectRatio) { }
