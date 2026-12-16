package com.ocworkdone.passport.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ManualCropRequest(@NotNull @Min(0) Integer x, @NotNull @Min(0) Integer y,
                                @NotNull @Positive Integer width, @NotNull @Positive Integer height) { }
