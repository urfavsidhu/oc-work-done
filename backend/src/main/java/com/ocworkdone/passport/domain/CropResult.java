package com.ocworkdone.passport.domain;

import java.util.List;

public record CropResult(CropStatus status, CropRectangle crop, List<ProcessingWarning> warnings) {
    public CropResult { warnings = List.copyOf(warnings); }
    public boolean successful() { return status == CropStatus.SUCCESS && crop != null; }
}
