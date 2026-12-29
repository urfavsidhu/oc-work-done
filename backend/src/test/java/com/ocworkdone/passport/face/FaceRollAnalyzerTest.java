package com.ocworkdone.passport.face;

import com.ocworkdone.passport.domain.CropRectangle;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class FaceRollAnalyzerTest {
    private final FaceRollAnalyzer analyzer = new FaceRollAnalyzer(HeadStraighteningPolicy.defaults());

    @Test void classifiesSmallModerateAndExtremeRollUsingEyeLine() {
        assertEquals(RollEstimate.Status.WITHIN_TOLERANCE, analyzer.analyze(face(2, .98)).status());
        assertEquals(RollEstimate.Status.CORRECTION_REQUIRED, analyzer.analyze(face(-10, .98)).status());
        assertEquals(RollEstimate.Status.FEASIBILITY_EVALUATION_REQUIRED, analyzer.analyze(face(18, .98)).status());
        assertEquals(RollEstimate.Status.EXCESSIVE, analyzer.analyze(face(31, .98)).status());
    }

    @Test void rejectsWeakOrGeometricallyImplausibleEyeCoordinates() {
        assertEquals(RollEstimate.Status.LOW_FACE_CONFIDENCE, analyzer.analyze(face(8, .50)).status());
        FaceDetection invalid = new FaceDetection(new CropRectangle(100, 100, 200, 250), .99,
                List.of(new FaceLandmark("leftEye", 101, 101), new FaceLandmark("rightEye", 102, 102)));
        assertEquals(RollEstimate.Status.LOW_LANDMARK_CONFIDENCE, analyzer.analyze(invalid).status());
    }

    @Test void doesNotTreatMissingOrOtherLandmarksAsAnEyeLine() {
        FaceDetection missing = new FaceDetection(new CropRectangle(100, 100, 200, 250), .99,
                List.of(new FaceLandmark("nose", 200, 200)));
        assertEquals(RollEstimate.Status.NO_LANDMARKS, analyzer.analyze(missing).status());
    }

    private static FaceDetection face(double degrees, double confidence) {
        double eyeY = 170;
        double rightEyeY = eyeY + Math.tan(Math.toRadians(degrees)) * 120;
        return new FaceDetection(new CropRectangle(100, 100, 200, 250), confidence, List.of(
                new FaceLandmark("leftEye", 140, eyeY),
                new FaceLandmark("rightEye", 260, rightEyeY),
                new FaceLandmark("nose", 200, 220)));
    }
}
