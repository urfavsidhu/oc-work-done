package com.ocworkdone.passport.api;

import java.util.List;

public record FaceDetectionDto(FaceBoundsDto bounds, double confidence, List<FaceLandmarkDto> landmarks) {
    public FaceDetectionDto { landmarks = List.copyOf(landmarks); }
}
