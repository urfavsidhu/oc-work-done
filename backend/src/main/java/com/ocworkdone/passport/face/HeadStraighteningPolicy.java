package com.ocworkdone.passport.face;

/** Heuristic roll thresholds, in degrees. These are not authority acceptance rules. */
public record HeadStraighteningPolicy(double noCorrectionDegrees,
                                      double normalCorrectionLimitDegrees,
                                      double correctionEvaluationLimitDegrees,
                                      double minimumFaceConfidence) {
    public HeadStraighteningPolicy {
        if (!Double.isFinite(noCorrectionDegrees) || !Double.isFinite(normalCorrectionLimitDegrees)
                || !Double.isFinite(correctionEvaluationLimitDegrees) || !Double.isFinite(minimumFaceConfidence)
                || noCorrectionDegrees < 0 || normalCorrectionLimitDegrees <= noCorrectionDegrees
                || correctionEvaluationLimitDegrees <= normalCorrectionLimitDegrees
                || minimumFaceConfidence < 0 || minimumFaceConfidence > 1) {
            throw new IllegalArgumentException("Invalid head-straightening thresholds.");
        }
    }

    public static HeadStraighteningPolicy defaults() {
        return new HeadStraighteningPolicy(3.0, 15.0, 30.0, 0.75);
    }
}
