package com.ocworkdone.passport.application;

import com.ocworkdone.passport.face.FaceDetection;
import com.ocworkdone.passport.face.FaceDetectionResult;
import com.ocworkdone.passport.face.FaceDetectionStatus;
import com.ocworkdone.passport.face.FaceDetector;
import com.ocworkdone.passport.face.FaceRollAnalyzer;
import com.ocworkdone.passport.face.RollEstimate;
import com.ocworkdone.passport.image.ExpandedImageRotator;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/** Deskews moderate in-plane roll, then verifies the result with a fresh detector pass. */
public final class FaceStraightener {
    private final FaceDetector detector;
    private final FaceRollAnalyzer analyzer;
    private final ExpandedImageRotator rotator;
    public FaceStraightener(FaceDetector detector, FaceRollAnalyzer analyzer,
                            ExpandedImageRotator rotator) {
        this.detector = detector;
        this.analyzer = analyzer;
        this.rotator = rotator;
    }

    public StraighteningResult straighten(BufferedImage source, FaceDetectionResult detections,
                                          Integer selectedFaceIndex) {
        return straighten(source, detections, selectedFaceIndex, ignored -> { });
    }

    public StraighteningResult straighten(BufferedImage source, FaceDetectionResult detections,
                                          Integer selectedFaceIndex, Consumer<StraighteningEvent> progress) {
        if (source == null || detections == null) throw new IllegalArgumentException("Source image and detections are required.");
        if (progress == null) throw new IllegalArgumentException("A progress observer is required.");
        if (detections.faces().isEmpty()) return unchanged(source, detections, null, 0, "NO_FACE_DETECTED");
        if (detections.status() == FaceDetectionStatus.LOW_CONFIDENCE) {
            return unchanged(source, detections, selectedFaceIndex, 0, "LOW_DETECTION_CONFIDENCE");
        }
        if (detections.status() == FaceDetectionStatus.MULTIPLE_FACES && selectedFaceIndex == null) {
            return unchanged(source, detections, null, 0, "MULTIPLE_FACES_DETECTED");
        }
        int selected = selectedFaceIndex == null ? 0 : selectedFaceIndex;
        if (selected < 0 || selected >= detections.faces().size()) {
            return unchanged(source, detections, selected, 0, "INVALID_CROP_REGION");
        }

        FaceDetection originalFace = detections.faces().get(selected);
        RollEstimate estimate = analyzer.analyze(originalFace);
        progress.accept(new StraighteningEvent(StraighteningEvent.Type.ORIENTATION_ANALYZED, estimate));
        if (estimate.status() == RollEstimate.Status.NO_LANDMARKS) {
            return unchanged(source, detections, selected, estimate.degrees(), "LOW_LANDMARK_CONFIDENCE");
        }
        if (estimate.status() == RollEstimate.Status.WITHIN_TOLERANCE) {
            return unchanged(source, detections, selected, estimate.degrees(), null);
        }
        if (estimate.status() == RollEstimate.Status.LOW_FACE_CONFIDENCE) {
            return unchanged(source, detections, selected, estimate.degrees(), "LOW_DETECTION_CONFIDENCE");
        }
        if (estimate.status() == RollEstimate.Status.LOW_LANDMARK_CONFIDENCE) {
            return unchanged(source, detections, selected, estimate.degrees(), "LOW_LANDMARK_CONFIDENCE");
        }
        if (estimate.status() == RollEstimate.Status.EXCESSIVE) {
            progress.accept(new StraighteningEvent(StraighteningEvent.Type.CORRECTION_REQUIRED, estimate));
            return unchanged(source, detections, selected, estimate.degrees(), "EXCESSIVE_HEAD_TILT");
        }

        progress.accept(new StraighteningEvent(StraighteningEvent.Type.CORRECTION_REQUIRED, estimate));
        ExpandedImageRotator.RotationResult rotation = rotator.rotate(source, -estimate.degrees());
        BufferedImage aligned = rotation.image();
        FaceDetectionResult alignedDetections;
        try {
            alignedDetections = detector.detect(aligned);
        } catch (RuntimeException exception) {
            aligned.flush();
            throw exception;
        }
        if (alignedDetections.status() == FaceDetectionStatus.NO_FACE
                || alignedDetections.status() == FaceDetectionStatus.LOW_CONFIDENCE
                || alignedDetections.faces().isEmpty()) {
            aligned.flush();
            return unchanged(source, detections, selected, estimate.degrees(), "EXCESSIVE_HEAD_TILT");
        }

        int alignedIndex = locateSelectedFace(originalFace, alignedDetections.faces(), rotation);
        if (alignedIndex < 0) {
            aligned.flush();
            return unchanged(source, detections, selected, estimate.degrees(), "MULTIPLE_FACES_DETECTED");
        }
        RollEstimate residual = analyzer.analyze(alignedDetections.faces().get(alignedIndex));
        if (residual.status() == RollEstimate.Status.LOW_FACE_CONFIDENCE) {
            aligned.flush();
            return unchanged(source, detections, selected, estimate.degrees(), "LOW_DETECTION_CONFIDENCE");
        }
        if (residual.status() == RollEstimate.Status.LOW_LANDMARK_CONFIDENCE
                || residual.status() == RollEstimate.Status.NO_LANDMARKS) {
            aligned.flush();
            return unchanged(source, detections, selected, estimate.degrees(), "LOW_LANDMARK_CONFIDENCE");
        }
        if (residual.status() != RollEstimate.Status.WITHIN_TOLERANCE) {
            aligned.flush();
            return unchanged(source, detections, selected, estimate.degrees(), "EXCESSIVE_HEAD_TILT");
        }
        return new StraighteningResult(aligned, alignedDetections, alignedIndex, estimate.degrees(), true, null);
    }

    private static int locateSelectedFace(FaceDetection original, List<FaceDetection> aligned,
                                          ExpandedImageRotator.RotationResult rotation) {
        Point2D expected = rotation.transform(new Point2D.Double(
                original.bounds().x() + original.bounds().width() / 2.0,
                original.bounds().y() + original.bounds().height() / 2.0));
        List<Match> matches = java.util.stream.IntStream.range(0, aligned.size())
                .mapToObj(index -> new Match(index, distance(expected, aligned.get(index))))
                .sorted(Comparator.comparingDouble(Match::distance))
                .toList();
        Match best = matches.getFirst();
        double maximumDistance = Math.max(original.bounds().width(), original.bounds().height()) * 0.9;
        if (best.distance() > maximumDistance) return -1;
        if (matches.size() > 1 && matches.get(1).distance() - best.distance()
                < Math.max(12, original.bounds().width() * 0.25)) return -1;
        return best.index();
    }

    private static double distance(Point2D expected, FaceDetection candidate) {
        double x = candidate.bounds().x() + candidate.bounds().width() / 2.0;
        double y = candidate.bounds().y() + candidate.bounds().height() / 2.0;
        return expected.distance(x, y);
    }

    private static StraighteningResult unchanged(BufferedImage source, FaceDetectionResult detections,
                                                  Integer selected, double degrees, String failureCode) {
        return new StraighteningResult(source, detections, selected, degrees, false, failureCode);
    }

    public record StraighteningResult(BufferedImage image, FaceDetectionResult detections,
                                      Integer selectedFaceIndex, double measuredRollDegrees,
                                      boolean rotated, String failureCode) { }

    public record StraighteningEvent(Type type, RollEstimate estimate) {
        public enum Type { ORIENTATION_ANALYZED, CORRECTION_REQUIRED }
    }

    private record Match(int index, double distance) { }
}
