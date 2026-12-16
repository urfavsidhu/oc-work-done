package com.ocworkdone.passport.domain;

/** Configurable heuristic: face height as a fraction of crop height, plus headroom above the face. */
public record CropFraming(double faceHeightFraction, double headroomFraction, int minimumFacePixels, int minimumCropWidth, int minimumCropHeight, double minimumConfidence, double edgeMarginFraction) {
    public CropFraming {
        if (!(faceHeightFraction > 0 && faceHeightFraction < 1) || headroomFraction < 0 || minimumFacePixels < 1
                || minimumCropWidth < 1 || minimumCropHeight < 1 || minimumConfidence < 0 || minimumConfidence > 1 || edgeMarginFraction < 0)
            throw new IllegalArgumentException("Invalid framing configuration");
    }
    public static CropFraming defaults() { return new CropFraming(0.62, 0.08, 40, 160, 200, 0.75, 0.025); }
}
