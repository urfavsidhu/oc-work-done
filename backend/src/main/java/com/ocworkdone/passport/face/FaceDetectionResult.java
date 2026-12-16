package com.ocworkdone.passport.face;

import java.util.List;

public record FaceDetectionResult(FaceDetectionStatus status, List<FaceDetection> faces) {
    public FaceDetectionResult { faces = List.copyOf(faces); }
    public static FaceDetectionResult of(List<FaceDetection> faces, double minimumConfidence) {
        if (faces.isEmpty()) return new FaceDetectionResult(FaceDetectionStatus.NO_FACE, faces);
        if (faces.stream().noneMatch(f -> f.confidence() >= minimumConfidence)) return new FaceDetectionResult(FaceDetectionStatus.LOW_CONFIDENCE, faces);
        if (faces.size() > 1) return new FaceDetectionResult(FaceDetectionStatus.MULTIPLE_FACES, faces);
        return new FaceDetectionResult(FaceDetectionStatus.DETECTED, faces);
    }
}
