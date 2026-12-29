package com.ocworkdone.passport.domain;

/** Configurable heuristic: face height as a fraction of crop height, plus headroom above the face. */
public record CropFraming(double faceHeightFraction, double headroomFraction, double minimumHeadroomFraction,
                          int minimumFacePixels, int minimumCropWidth, int minimumCropHeight, double minimumConfidence) {
    public CropFraming {
        if (!(faceHeightFraction > 0 && faceHeightFraction < 1) || headroomFraction < 0
                || minimumHeadroomFraction < 0 || minimumHeadroomFraction > headroomFraction || minimumFacePixels < 1
                || minimumCropWidth < 1 || minimumCropHeight < 1 || minimumConfidence < 0 || minimumConfidence > 1)
            throw new IllegalArgumentException("Invalid framing configuration");
    }
    public static CropFraming defaults() { return new CropFraming(0.48, 0.18, 0.10, 40, 160, 200, 0.75); }
}
