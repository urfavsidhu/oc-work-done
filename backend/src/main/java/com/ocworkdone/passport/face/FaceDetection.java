package com.ocworkdone.passport.face;

import com.ocworkdone.passport.domain.CropRectangle;
import java.util.List;

public record FaceDetection(CropRectangle bounds, double confidence, List<FaceLandmark> landmarks) {
    public FaceDetection { landmarks = List.copyOf(landmarks); if (confidence < 0 || confidence > 1) throw new IllegalArgumentException("Confidence must be in [0,1]"); }
}
