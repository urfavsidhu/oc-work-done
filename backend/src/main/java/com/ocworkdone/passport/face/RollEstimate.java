package com.ocworkdone.passport.face;

/** Eye-line roll estimate. YuNet does not provide a calibrated yaw or pitch estimate. */
public record RollEstimate(Status status, double degrees) {
    public enum Status {
        NO_LANDMARKS,
        LOW_FACE_CONFIDENCE,
        LOW_LANDMARK_CONFIDENCE,
        WITHIN_TOLERANCE,
        CORRECTION_REQUIRED,
        FEASIBILITY_EVALUATION_REQUIRED,
        EXCESSIVE
    }

    public RollEstimate {
        if (status == null || !Double.isFinite(degrees)) {
            throw new IllegalArgumentException("A finite roll estimate and status are required.");
        }
    }
}
