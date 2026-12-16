package com.ocworkdone.passport.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record PassportCropRequest(@NotNull CropMode mode,
                                  @Pattern(regexp = "35x45mm", message = "Unsupported preset identifier") String presetId,
                                  @Min(0) Integer selectedFaceIndex,
                                  @Valid ManualCropRequest manualCrop) { }
