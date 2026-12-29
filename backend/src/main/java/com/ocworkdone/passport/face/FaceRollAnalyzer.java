package com.ocworkdone.passport.face;

import com.ocworkdone.passport.domain.CropRectangle;
import java.util.List;

/** Estimates in-plane roll from validated eye coordinates; it does not infer yaw or pitch. */
public final class FaceRollAnalyzer {
    private final HeadStraighteningPolicy policy;

    public FaceRollAnalyzer(HeadStraighteningPolicy policy) {
        this.policy = policy;
    }

    public FaceRollAnalyzer() {
        this(HeadStraighteningPolicy.defaults());
    }

    public RollEstimate analyze(FaceDetection face) {
        if (face == null) return new RollEstimate(RollEstimate.Status.LOW_LANDMARK_CONFIDENCE, 0);
        List<FaceLandmark> landmarks = face.landmarks();
        FaceLandmark leftEye = findUnique(landmarks, "leftEye");
        FaceLandmark rightEye = findUnique(landmarks, "rightEye");
        if (face.confidence() < policy.minimumFaceConfidence()) {
            return new RollEstimate(RollEstimate.Status.LOW_FACE_CONFIDENCE, 0);
        }
        if (landmarks.stream().noneMatch(point -> point.name().equals("leftEye") || point.name().equals("rightEye"))) {
            return new RollEstimate(RollEstimate.Status.NO_LANDMARKS, 0);
        }
        if (leftEye == null || rightEye == null || !validEyeGeometry(face.bounds(), leftEye, rightEye)) {
            return new RollEstimate(RollEstimate.Status.LOW_LANDMARK_CONFIDENCE, 0);
        }

        FaceLandmark first = leftEye.x() <= rightEye.x() ? leftEye : rightEye;
        FaceLandmark second = first == leftEye ? rightEye : leftEye;
        double degrees = Math.toDegrees(Math.atan2(second.y() - first.y(), second.x() - first.x()));
        double absolute = Math.abs(degrees);
        if (absolute <= policy.noCorrectionDegrees()) return new RollEstimate(RollEstimate.Status.WITHIN_TOLERANCE, degrees);
        if (absolute <= policy.normalCorrectionLimitDegrees()) return new RollEstimate(RollEstimate.Status.CORRECTION_REQUIRED, degrees);
        if (absolute <= policy.correctionEvaluationLimitDegrees()) return new RollEstimate(RollEstimate.Status.FEASIBILITY_EVALUATION_REQUIRED, degrees);
        return new RollEstimate(RollEstimate.Status.EXCESSIVE, degrees);
    }

    private static FaceLandmark findUnique(List<FaceLandmark> landmarks, String name) {
        List<FaceLandmark> matches = landmarks.stream().filter(point -> name.equals(point.name())).toList();
        return matches.size() == 1 ? matches.getFirst() : null;
    }

    private static boolean validEyeGeometry(CropRectangle face, FaceLandmark first, FaceLandmark second) {
        if (face == null || face.width() < 1 || face.height() < 1
                || !Double.isFinite(first.x()) || !Double.isFinite(first.y())
                || !Double.isFinite(second.x()) || !Double.isFinite(second.y())) return false;
        double horizontalDistance = Math.abs(first.x() - second.x());
        double minimumX = face.x() - face.width() * 0.05;
        double maximumX = face.right() + face.width() * 0.05;
        double minimumY = face.y() - face.height() * 0.05;
        double maximumY = face.bottom() + face.height() * 0.05;
        return horizontalDistance >= face.width() * 0.25
                && horizontalDistance <= face.width() * 0.85
                && first.x() >= minimumX && first.x() <= maximumX
                && second.x() >= minimumX && second.x() <= maximumX
                && first.y() >= minimumY && first.y() <= maximumY
                && second.y() >= minimumY && second.y() <= maximumY;
    }
}
